package min.boot.priority.farmfeedprofile;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import tools.jackson.databind.JsonNode;

// Spring이 이 클래스를 서비스 객체로 등록한다.
@Service
public class FarmFeedProfileService {

    // Oracle 수량 컬럼은 전체 12자리 중 소수 2자리를 사용한다.
    // 정수 부분에 최대 10자리를 쓸 수 있으므로 이 값이 보유량의 상한이다.
    private static final BigDecimal MAX_STOCK = new BigDecimal("9999999999.99");

    // PATCH 요청에서 허용하는 JSON 필드명이다.
    // farm_id와 product_id는 여기 없으므로 기존 기록의 농가와 상품을 바꿀 수 없다.
    private static final Set<String> EDITABLE_FIELDS = Set.of("reported_stock_kg", "reported_at", "data_source");

    // JPA 기본 저장 기능과 FarmFeedProfileQueries의 사업자별 조회 기능을 함께 제공한다.
    private final FarmFeedProfileRepository repository;

    // 현재 서버가 사용할 사업자 ID다. 사용자가 보낸 요청 본문에서 가져오지 않는다.
    private final Long business_id;
    // 이 값을 등록·조회·수정·삭제의 사업자 범위를 정하는 데 사용한다.
    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public FarmFeedProfileService(FarmFeedProfileRepository repository, @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.business_id = business_id;
    }

    // C 등록
    // 입력 검증 → 사업자·농가·상품 확인 → 엔티티 생성 및 저장 → 응답 변환 순서다.
    @Transactional
    public FarmFeedProfileResponse create(FarmFeedProfileRequest request) {
        validate(request);

        // countActivePair()는 기존 보유량 건수를 세는 메서드가 아니다.
        // 활성 사업자 소속의 활성 농가와 상품인지 확인한다. 조건에 맞지 않으면 404로 처리한다.
        if (repository.countActivePair(request.farm_id(), request.product_id(), business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active farm or product not found.");
        }

        try {
            // 같은 농가·상품 조합에 대한 동시 등록도 Oracle의 유일 제약조건이 막는다.
            // saveAndFlush()로 DB에 저장 작업을 보내 이 요청 안에서 중복 오류를 확인한다.
            // flush는 DB에 변경을 보내는 단계다. 최종 커밋은 트랜잭션이 정상 종료될 때 이루어진다.
            return repository.saveAndFlush(new FarmFeedProfile(request)).toResponse();
        } catch (DataIntegrityViolationException exception) {
            // 보유량 조합 중복으로 판별되면 HTTP 409로 변환한다.
            // 다른 데이터 무결성 오류는 원래 예외를 전달한다.
            if (isDuplicatePair(exception)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A feed profile already exists for this farm and product.", exception);
            }
            throw exception;
        }
    }

    // R 목록 조회
    // readOnly는 이 트랜잭션이 조회용임을 나타낸다.
    @Transactional(readOnly = true)
    public List<FarmFeedProfileResponse> findAll() {
        // QueriesImpl이 농가와 상품의 사업자 소속을 확인하고 profileId 오름차순으로 읽는다.
        // 각 엔티티의 toResponse()를 호출한 뒤 결과를 응답 DTO 목록으로 모은다.
        return repository.findAllForBusiness(business_id).stream()
                .map(FarmFeedProfile::toResponse)
                .toList();
    }

    // R 상세 조회
    @Transactional(readOnly = true)
    public FarmFeedProfileResponse findById(Long profile_id) {
        // profile_id는 보유량 행의 기본키다.
        // 기록이 없거나 사업자 범위 밖이면 Repository가 빈 Optional을 반환하고, 여기서 404로 처리한다.
        return repository.findByIdForBusiness(profile_id, business_id)
                .map(FarmFeedProfile::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feed profile not found."));
    }

    // U 수정
    // 들어온 필드만 바꾸고, 생략한 필드는 DB에서 읽은 기존 값으로 유지한다.
    @Transactional
    public FarmFeedProfileResponse update(Long profile_id, JsonNode request) {
        // JSON 객체가 아니거나, 비어 있거나, 허용되지 않은 키가 있으면 요청을 거부한다.
        if (request == null || !request.isObject() || request.isEmpty()
                || !EDITABLE_FIELDS.containsAll(request.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send one or more editable profile fields.");
        }

        // 필드를 생략하면 get()이 Java null을 반환한다.
        // 이 경우 stock을 null로 두어 나중에 기존 보유량을 선택한다.
        JsonNode stockNode = request.get("reported_stock_kg");
        BigDecimal stock = null;
        if (stockNode != null) {
            // 필드가 있다면 JSON 숫자여야 한다. 문자열 "280.50"이나 명시적 JSON null은 거부한다.
            // Controller의 PATCH 전용 reader가 소수 숫자의 십진수 정밀도를 유지한다.
            if (!stockNode.isNumber()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reported_stock_kg must be a number.");
            }
            stock = stockNode.decimalValue();
            validateStock(stock);
        }

        // 보고 시각을 보냈다면 시간대 없는 날짜·시각으로 변환한다.
        // 예를 들어 "2026-12-01T09:30:00"은 LocalDateTime으로 읽을 수 있다.
        String reported_at_text = readPatchText(request, "reported_at");
        LocalDateTime reported_at = null;
        if (reported_at_text != null) {
            try {
                reported_at = LocalDateTime.parse(reported_at_text);
            } catch (DateTimeParseException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reported_at must be a local date and time.");
            }
        }

        // 출처가 생략됐다면 기존 값을 유지한다. 들어왔다면 허용된 출처인지 검사한다.
        String data_source = readPatchText(request, "data_source");
        if (data_source != null) {
            validateSource(data_source);
        }

        // 현재 사업자 소속이고 연결된 농가·상품이 모두 활성인 보유량 행을 찾아 잠근다.
        // 잠금을 얻은 뒤 읽은 값으로 생략된 항목을 채우면 동시 수정 시 오래된 값으로 덮어쓰는 일을 막을 수 있다.
        FarmFeedProfile profile = repository.findActiveByIdForUpdate(profile_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feed profile not found."));

        // 각 항목의 새 값이 없다면 현재 값을 선택해 엔티티에 전달한다.
        FarmFeedProfileResponse current = profile.toResponse();
        profile.update(stock == null ? current.reported_stock_kg() : stock,
                reported_at == null ? current.reported_at() : reported_at,
                data_source == null ? current.data_source() : data_source);

        // 조회한 엔티티는 현재 트랜잭션에서 JPA가 관리한다.
        // JPA가 엔티티의 변경을 감지해 DB에 반영하므로 save()를 다시 호출하지 않는다.
        return profile.toResponse();
    }

    // D 삭제
    // 보유량 기록 ID와 농가·상품의 사업자 소속을 한 번의 삭제 작업에서 검사한다.
    @Transactional
    public void delete(Long profile_id) {
        // 삭제된 행이 0개라면 현재 사업자 범위에서 삭제할 기록이 없었다는 뜻이다.
        // 행을 지우면 해당 농가·상품은 미보고 상태가 된다. 0kg을 보고한 기록은 행이 남는다.
        if (repository.deleteForBusiness(profile_id, business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Feed profile not found.");
        }
    }

    // PATCH에서 문자열이어야 하는 필드를 읽는다.
    private String readPatchText(JsonNode request, String field) {
        JsonNode value = request.get(field);

        // 키 자체가 없으면 기존 값을 유지하도록 Java null을 반환한다.
        if (value == null) {
            return null;
        }

        // 명시적 JSON null은 노드가 존재하지만 문자열이 아니므로 400으로 처리한다.
        // 숫자나 객체를 보내도 같은 조건에 걸린다.
        if (!value.isString()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a string.");
        }
        return value.asString();
    }

    // 등록 요청에는 농가·상품 ID, 보유량, 보고 시각, 출처가 모두 필요하다.
    private void validate(FarmFeedProfileRequest request) {
        if (request.farm_id() == null || request.product_id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "farm_id and product_id are required.");
        }
        validateStock(request.reported_stock_kg());

        // 등록 DTO에서 보고 시각을 LocalDateTime으로 받으므로 여기서는 누락 여부를 확인한다.
        if (request.reported_at() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reported_at is required.");
        }
        validateSource(request.data_source());
    }

    // 등록과 수정에 같은 수량 기준을 적용한다.
    private void validateStock(BigDecimal stock) {
        // signum()이 0보다 작으면 음수다. 0kg은 유효한 보고값이다.
        // 끝의 불필요한 0을 제거한 뒤 소수 자릿수를 검사하므로 280.500은 허용하고 280.501은 거부한다.
        if (stock == null || stock.signum() < 0 || stock.compareTo(MAX_STOCK) > 0
                || stock.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "reported_stock_kg must be between 0 and 9999999999.99 with at most two decimal places.");
        }
    }

    // 보고값과 시연용 모의값을 구분할 수 있도록 두 출처만 허용한다.
    private void validateSource(String data_source) {
        // 문자열 상수에서 equals()를 호출하므로 입력이 null이어도 안전하게 비교한다.
        if (!"REPORTED".equals(data_source) && !"SIMULATED".equals(data_source)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "data_source must be REPORTED or SIMULATED.");
        }
    }

    // Spring의 데이터 접근 예외 안에 감싸진 Hibernate 제약 위반 예외를 찾는다.
    private boolean isDuplicatePair(DataIntegrityViolationException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                String name = violation.getConstraintName();

                // Oracle 유일 제약 위반 코드가 1이고 제약 이름을 읽을 수 없으면
                // 이 등록에서 기대되는 농가·상품 조합 중복이라고 간주한다.
                // 이 판단은 기본키가 Oracle에서 자동 발급된다는 전제에 의존한다.
                if (name == null && violation.getErrorCode() == 1) {
                    return true;
                }

                if (name != null) {
                    // 따옴표를 제거하고 대문자로 통일한다.
                    // 제약 이름 앞에 스키마가 붙는 경우도 처리한다.
                    String normalized = name.replace("\"", "").toUpperCase(Locale.ROOT);
                    return normalized.equals("UK_FARM_FEED_PROFILES_PAIR")
                            || normalized.endsWith(".UK_FARM_FEED_PROFILES_PAIR");
                }
            }
        }
        return false;
    }
}