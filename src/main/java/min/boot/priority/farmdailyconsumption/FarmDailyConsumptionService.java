package min.boot.priority.farmdailyconsumption;

import min.boot.priority.farmfeedprofile.FarmFeedProfileRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;

// Spring이 이 클래스를 서비스 객체로 등록한다.
@Service
public class FarmDailyConsumptionService {

    // DB 수량 컬럼은 전체 12자리 중 소수 2자리를 사용한다.
    // 정수 부분에 10자리를 쓸 수 있으므로 최대값은 9,999,999,999.99kg이다.
    private static final BigDecimal MAX_CONSUMED_KG = new BigDecimal("9999999999.99");

    // PATCH에서 바꿀 수 있는 JSON 필드다.
    // farm_id와 product_id를 제외해 기존 기록이 다른 농가나 상품으로 옮겨지지 않게 한다.
    private static final Set<String> EDITABLE_FIELDS = Set.of("usage_date", "consumed_kg", "data_source");

    private final FarmDailyConsumptionRepository repository;

    // 보유량 기능에서 사용하는 농가·상품 소속 확인 메서드를 재사용한다.
    // 이 Repository를 사용하더라도 보유량 기록이 있어야 소비량을 등록할 수 있다는 뜻은 아니다.
    private final FarmFeedProfileRepository farmFeedProfileRepository;

    // 현재는 로그인 정보 대신 서버 설정에서 사업자 범위를 읽는다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public FarmDailyConsumptionService(FarmDailyConsumptionRepository repository, FarmFeedProfileRepository farmFeedProfileRepository,
                                       @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.farmFeedProfileRepository = farmFeedProfileRepository;
        this.business_id = business_id;
    }

    // C 등록
    // 입력 검증 → 농가·상품 소속 확인 → 엔티티 생성 및 저장 → 응답 변환 순서다.
    @Transactional
    public FarmDailyConsumptionResponse create(FarmDailyConsumptionRequest request) {
        // 날짜 문자열은 검증을 거쳐 LocalDate로 변환한 값을 사용한다.
        LocalDate usage_date = validate(request);

        // 두 대상이 모두 현재 사업자 소속이며 활성 상태인지 확인한다.
        // 조건을 만족하지 않으면 저장을 중단하고 404를 반환한다.
        if (farmFeedProfileRepository.countActivePair(request.farm_id(), request.product_id(), business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active farm or product not found.");
        }
        try {
            // saveAndFlush()는 INSERT를 DB에 보내 유일 제약 위반을 이 자리에서 확인하게 해 준다.
            // flush는 SQL을 DB에 보내는 단계다. 트랜잭션의 최종 커밋은 별도로 이루어진다.
            return repository.saveAndFlush(new FarmDailyConsumption(request, usage_date)).toResponse();
        } catch (DataIntegrityViolationException exception) {
            // 같은 농가·상품·날짜의 중복만 409로 변환한다.
            throw translateDuplicateDay(exception);
        }
    }

    // R 목록 조회
    // readOnly는 이 트랜잭션이 조회 용도임을 나타낸다.
    @Transactional(readOnly = true)
    public List<FarmDailyConsumptionResponse> findAll() {
        // QueriesImpl이 사업자 범위를 확인하고 소비일 최신순으로 읽는다.
        // 같은 날짜는 소비 기록 ID 오름차순이다.
        // map()으로 엔티티마다 toResponse()를 호출하고, 변환 결과를 리스트로 모은다.
        return repository.findAllForBusiness(business_id).stream()
                .map(FarmDailyConsumption::toResponse)
                .toList();
    }

    // R 상세 조회
    @Transactional(readOnly = true)
    public FarmDailyConsumptionResponse findById(Long consumption_id) {
        // 소비 기록 ID와 사업자 조건을 함께 적용한다.
        // Optional에 값이 있으면 응답으로 변환하고, 비어 있으면 404를 반환한다.
        return repository.findByIdForBusiness(consumption_id, business_id)
                .map(FarmDailyConsumption::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consumption record not found."));
    }

    // U 수정
    // 전달된 필드만 바꾸고, 생략한 필드는 기존 값으로 유지한다.
    @Transactional
    public FarmDailyConsumptionResponse update(Long consumption_id, JsonNode request) {
        // 본문이 비어 있거나 JSON 객체가 아니면 거부한다.
        // 허용 목록에 없는 필드가 하나라도 섞여 있어도 요청 전체를 거부한다.
        if (request == null || !request.isObject() || request.isEmpty()
                || !EDITABLE_FIELDS.containsAll(request.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send one or more editable consumption fields.");
        }

        // 필드가 생략되면 이 메서드 안에서 null을 '기존 값 유지' 표시로 사용한다.
        // 날짜가 들어온 경우에만 등록 때와 같은 날짜 검증을 수행한다.
        String dateText = readPatchText(request, "usage_date");
        LocalDate usage_date = dateText == null ? null : validateDate(dateText);

        JsonNode amount = request.get("consumed_kg");
        BigDecimal consumed_kg = null;
        if (amount != null) {
            // 필드가 존재하면 JSON 숫자여야 한다. 문자열 "87.25"와 JSON null은 거부한다.
            // Controller의 PATCH 전용 reader가 소수값을 BigDecimal 정밀도로 읽는다.
            if (!amount.isNumber()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "consumed_kg must be a number.");
            }
            consumed_kg = amount.decimalValue();
            validateAmount(consumed_kg);
        }

        String data_source = readPatchText(request, "data_source");
        if (data_source != null) {
            validateSource(data_source);
        }

        // 같은 사업자의 활성 농가·상품에 연결된 기록을 찾아 잠근다.
        // 잠금을 얻은 뒤 기존 값을 읽어야, 동시 수정에서 생략된 필드를 오래된 값으로 덮어쓰지 않는다.
        FarmDailyConsumption record = repository.findActiveByIdForUpdate(consumption_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consumption record not found."));

        // 현재 값과 변경값을 합쳐 엔티티에 전달한다.
        // 조건 ? 기존값 : 새값 형식으로, 생략된 항목은 기존값을 선택한다.
        FarmDailyConsumptionResponse current = record.toResponse();
        record.update(usage_date == null ? current.usage_date() : usage_date,
                consumed_kg == null ? current.consumed_kg() : consumed_kg,
                data_source == null ? current.data_source() : data_source);
        try {
            // 조회한 엔티티는 JPA가 관리 중이므로 save()를 다시 호출할 필요가 없다.
            // flush()로 변경을 DB에 보내면 날짜 변경으로 생긴 유일키 충돌도 여기서 처리할 수 있다.
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw translateDuplicateDay(exception);
        }
        return record.toResponse();
    }

    // D 삭제
    // Repository가 소비 기록 ID와 사업자 소속 조건을 한 삭제 작업에 적용한다.
    @Transactional
    public void delete(Long consumption_id) {
        // 삭제된 행이 0개라면 현재 사업자의 범위에서 지울 기록이 없었다는 뜻이다.
        // 행을 지우면 그 날짜는 미기록 상태가 된다. 0kg을 입력하면 기록은 남는다.
        if (repository.deleteForBusiness(consumption_id, business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Consumption record not found.");
        }
    }

    // PATCH의 날짜나 출처처럼 문자열이어야 하는 항목을 읽는다.
    private String readPatchText(JsonNode request, String field) {
        JsonNode node = request.get(field);

        // 키가 없으면 get()이 Java null을 반환한다.
        if (node == null) {
            return null;
        }

        // 키가 있고 값이 JSON null이면 노드 자체는 있다.
        // 문자열 노드가 아니므로 숫자나 객체와 마찬가지로 400을 반환한다.
        if (!node.isString()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a string.");
        }
        return node.asString();
    }

    // 등록 요청에 필요한 ID·수량·출처·날짜를 검증한다.
    // 검증이 끝나면 엔티티에서 쓸 LocalDate를 반환한다.
    private LocalDate validate(FarmDailyConsumptionRequest request) {
        if (request.farm_id() == null || request.product_id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "farm_id and product_id are required.");
        }
        validateAmount(request.consumed_kg());
        validateSource(request.data_source());
        return validateDate(request.usage_date());
    }

    // 등록과 수정에 같은 수량 기준을 적용한다.
    private void validateAmount(BigDecimal consumed_kg) {
        // signum()이 0보다 작으면 음수다. 0kg은 허용한다.
        // 끝의 불필요한 0을 제거한 뒤 소수 자릿수를 센다.
        // 예를 들어 87.250은 허용하고, 87.253은 거부한다.
        if (consumed_kg == null || consumed_kg.signum() < 0 || consumed_kg.compareTo(MAX_CONSUMED_KG) > 0
                || consumed_kg.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "consumed_kg must be between 0 and 9999999999.99 with at most two decimal places.");
        }
    }

    // 보고값과 시연용 모의값을 구분하기 위해 정해진 출처만 허용한다.
    private void validateSource(String data_source) {
        // 문자열 상수 쪽에서 equals()를 호출하므로 입력이 null이어도 안전하게 비교한다.
        if (!"REPORTED".equals(data_source) && !"SIMULATED".equals(data_source)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "data_source must be REPORTED or SIMULATED.");
        }
    }

    // 날짜의 글자 형식과 실제 달력에서 존재하는 날짜인지를 차례로 확인한다.
    private LocalDate validateDate(String usage_date) {
        // 정규식은 숫자 4자리-2자리-2자리 형식만 확인한다.
        if (usage_date == null || !usage_date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "usage_date must use YYYY-MM-DD.");
        }
        try {
            // 예를 들어 2026-02-30은 글자 형식은 맞지만 실제 날짜가 아니어서 파싱에 실패한다.
            LocalDate date = LocalDate.parse(usage_date);
            if (date.getYear() > 0) {
                return date;
            }
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "usage_date must be a valid calendar date.");
        }

        // 파싱됐더라도 연도가 0이면 허용하지 않는다.
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "usage_date must be a valid calendar date.");
    }

    // Spring의 저장 예외가 여러 겹으로 감싸질 수 있으므로 원인을 하나씩 따라간다.
    private RuntimeException translateDuplicateDay(DataIntegrityViolationException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            // instanceof ... violation은 타입 확인과 변수 선언을 한 번에 수행한다.
            if (cause instanceof ConstraintViolationException violation && isDuplicateDay(violation)) {
                return new ResponseStatusException(HttpStatus.CONFLICT,
                        "Consumption already exists for this farm, product and date.", exception);
            }
        }

        // 소비일 중복으로 확인되지 않은 오류는 원래 예외를 유지한다.
        return exception;
    }

    private boolean isDuplicateDay(ConstraintViolationException violation) {
        // 1은 Oracle의 ORA-00001에 해당한다. 23505는 이전 H2 환경에서 쓰던 중복 코드다.
        int code = violation.getErrorCode();
        if (code != 23505 && code != 1) {
            return false;
        }

        // 중복 오류라도 소비일 유일키에서 발생한 것인지 확인한다.
        // Hibernate가 제약 이름을 제공하지 않으면 DB 오류 메시지에서 찾는다.
        String name = violation.getConstraintName();
        String identifier = name == null ? violation.getSQLException().getMessage() : name;
        return identifier != null && identifier.toUpperCase(Locale.ROOT).contains("UK_DAILY_CONSUMPTIONS_DAY");
    }
}