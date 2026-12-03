package min.boot.priority.lot;

import min.boot.priority.product.Product;
import min.boot.priority.product.ProductRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * LOT의 CRUD 업무 규칙을 처리한다.
 * 컨트롤러에서 받은 입력을 검증하고, 저장소를 통해 LOT과 연결 상품을 확인한다.
 * 등록·조회·수정 결과는 LotResponse로 만들어 컨트롤러에 돌려준다.
 */
@Service
public class LotService {

    // PATCH로 변경할 수 있는 JSON 필드 이름이다. 상품 ID와 LOT 번호는 수정 대상에서 제외된다.
    private static final Set<String> EDITABLE_FIELDS =
            Set.of("manufactured_on", "expires_on", "quality_status", "block_reason");

    private final LotRepository repository;
    private final ProductRepository productRepository;

    // LOT 작업의 조회 범위를 정하는 사업자 ID다. 애플리케이션 설정에서 읽는다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public LotService(LotRepository repository, ProductRepository productRepository,
                      @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.productRepository = productRepository;
        this.business_id = business_id;
    }

    // C 등록. POST /api/lots로 들어온 LotRequest를 검증하고 새 LOT을 저장한다.
    @Transactional
    public LotResponse create(LotRequest request) {
        // LOT이 어느 상품에 속하는지 알아야 하므로 상품 ID가 필요하다.
        if (request.product_id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "product_id is required.");
        }

        // 번호의 앞뒤 공백을 제거하고, 입력이 비었거나 50자를 넘으면 400을 반환한다.
        String lot_number = request.lot_number() == null ? "" : request.lot_number().strip();
        if (lot_number.isBlank() || lot_number.codePointCount(0, lot_number.length()) > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "lot_number must contain 1 to 50 characters.");
        }

        // 유통기한은 필수이고 제조일은 생략할 수 있다.
        // 두 날짜가 있으면 제조일이 유통기한보다 뒤인지 확인한다.
        LocalDate expires_on = parseDate(request.expires_on(), "expires_on");
        LocalDate manufactured_on = request.manufactured_on() == null
                ? null : parseDate(request.manufactured_on(), "manufactured_on");
        validateDates(manufactured_on, expires_on);

        // 현재 사업자 소속의 소 관련 상품을 잠근다.
        // 같은 상품 행을 수정하는 요청은 이 트랜잭션이 끝날 때까지 기다린다.
        // 상품을 찾지 못했거나 비활성이면 LOT을 등록할 수 없으므로 404를 반환한다.
        productRepository.findForUpdateByProductIdAndBusinessIdAndLivestockType(request.product_id(), business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active product not found."));

        try {
            // Lot 생성자가 초기 품질 상태와 등록 시각을 설정한다.
            // saveAndFlush로 INSERT를 반영해 이 메서드 안에서 DB 제약조건 오류를 처리한다.
            return repository.saveAndFlush(new Lot(request.product_id(), lot_number, manufactured_on, expires_on))
                    .toResponse();
        } catch (DataIntegrityViolationException exception) {
            // Spring 예외에 감싸진 원인을 따라가며 Hibernate의 제약조건 예외를 찾는다.
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    String identifier = name == null ? violation.getSQLException().getMessage() : name;

                    // 상품과 LOT 번호 조합이 중복된 경우를 409 충돌로 변환한다.
                    if (identifier != null && identifier.toUpperCase(Locale.ROOT).contains("UK_LOTS_PRODUCT_NUMBER")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "LOT number already exists for this product.",
                                exception);
                    }
                }
            }

            // 위 중복 제약조건으로 식별되지 않은 오류는 원래 예외를 전달한다.
            throw exception;
        }
    }

    // R 목록 조회. GET /api/lots로 요청한 범위의 LOT들을 반환한다.
    @Transactional(readOnly = true)
    public List<LotResponse> findAll() {
        // 저장소가 연결 상품의 사업자와 축종을 확인하고, 서비스가 각 LOT을 응답 객체로 변환한다.
        return repository.findAllForBusiness(business_id, Product.CATTLE_LIVESTOCK_TYPE).stream()
                .map(Lot::toResponse)
                .toList();
    }

    // R 상세 조회. GET /api/lots/{lot_id}로 지정한 LOT 한 건을 반환한다.
    @Transactional(readOnly = true)
    public LotResponse findById(Long lot_id) {
        // LOT 번호 문자열이 아닌 기본키 lot_id로 조회한다.
        // 해당 ID가 없거나 조회 범위 밖이면 404를 반환한다.
        return repository.findByIdForBusiness(lot_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .map(Lot::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));
    }

    // U 수정. PATCH /api/lots/{lot_id}로 전달된 필드를 기존 값에 반영한다.
    @Transactional
    public LotResponse update(Long lot_id, JsonNode request) {
        // 최소 한 필드가 있는 JSON 객체만 받는다. 수정 허용 목록 밖의 키가 있으면 400이다.
        if (request == null || !request.isObject() || request.isEmpty()
                || !EDITABLE_FIELDS.containsAll(request.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send one or more editable LOT fields.");
        }

        // get()이 Java null이면 필드가 없고, isNull()이 true이면 JSON에 null을 명시한 것이다.
        // 제조일은 나중에 이 차이를 사용해 기존 값 유지와 값 지우기를 구분한다.
        JsonNode manufacture = request.get("manufactured_on");
        LocalDate manufactured_on = manufacture == null || manufacture.isNull()
                ? null : parseDate(patchText(manufacture, "manufactured_on"), "manufactured_on");

        // 유통기한을 생략하면 기존 값을 사용한다. 명시적 null은 문자열 검증에서 거부된다.
        JsonNode expiration = request.get("expires_on");
        LocalDate expires_on = expiration == null ? null : parseDate(patchText(expiration, "expires_on"), "expires_on");

        // 품질 상태를 전달했다면 허용된 두 문자열 중 하나여야 한다.
        JsonNode status = request.get("quality_status");
        String requestedStatus = status == null ? null : patchText(status, "quality_status");
        if (requestedStatus != null && !"AVAILABLE".equals(requestedStatus) && !"BLOCKED".equals(requestedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "quality_status must be AVAILABLE or BLOCKED.");
        }

        // 차단 사유에 문자열을 전달했다면 공백을 정리한 뒤 길이를 확인한다.
        JsonNode reason = request.get("block_reason");
        String suppliedReason = reason == null || reason.isNull() ? null : patchText(reason, "block_reason").strip();
        if (suppliedReason != null && (suppliedReason.isBlank()
                || suppliedReason.codePointCount(0, suppliedReason.length()) > 255)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "block_reason must contain 1 to 255 characters.");
        }

        // 현재 사업자와 축종 범위의 LOT인지 확인하고 잠글 상품 ID를 얻는다.
        Long product_id = repository.findOwnedProductId(lot_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));

        // 수정과 삭제 모두 상품 → LOT 순서로 행을 잠근다.
        // 상품 활성 여부와 LOT의 기존 값을 잠금 안에서 확인하고 수정한다.
        Product product = productRepository.findForUpdateByProductIdAndBusinessIdAndLivestockType(product_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));
        Lot lot = repository.findForUpdateByLotIdAndProductId(lot_id, product_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));
        if (!product.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LOTs for inactive products cannot be updated.");
        }

        // 날짜 필드를 생략했다면 기존 값을 가져온다.
        // 제조일에 null을 명시한 경우에는 기존 값을 가져오지 않으므로 제조일이 지워진다.
        LotResponse current = lot.toResponse();
        if (manufacture == null) {
            manufactured_on = current.manufactured_on();
        }
        if (expires_on == null) {
            expires_on = current.expires_on();
        }

        // 한쪽 날짜만 수정해도 기존 값과 합친 최종 날짜 조합을 검증한다.
        validateDates(manufactured_on, expires_on);

        // 품질 상태를 생략하면 현재 상태를 사용한다.
        String quality_status = requestedStatus == null ? current.quality_status() : requestedStatus;
        String block_reason = null;
        if ("BLOCKED".equals(quality_status)) {
            // 이미 차단된 LOT에서 사유를 생략하면 기존 사유를 유지한다.
            // 새로 차단하거나 사유를 명시했다면 요청에서 받은 사유를 검사한다.
            block_reason = reason == null && "BLOCKED".equals(current.quality_status())
                    ? current.block_reason() : suppliedReason;
            if (block_reason == null || block_reason.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "block_reason is required for a blocked LOT.");
            }
        } else if (suppliedReason != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only blocked LOTs can have a block reason.");
        }

        // 차단 해제 시 block_reason은 null로 저장된다.
        // JPA가 관리 중인 lot의 필드 변경을 감지해 트랜잭션 반영 시 UPDATE를 실행한다.
        lot.update(manufactured_on, expires_on, quality_status, block_reason);
        return lot.toResponse();
    }

    // D 삭제. DELETE /api/lots/{lot_id}로 지정된 LOT을 실제로 삭제한다.
    @Transactional
    public void delete(Long lot_id) {
        // 삭제 범위를 확인한 뒤, 수정과 같은 순서로 상품과 LOT을 잠근다.
        Long product_id = repository.findOwnedProductId(lot_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));
        productRepository.findForUpdateByProductIdAndBusinessIdAndLivestockType(product_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));
        Lot lot = repository.findForUpdateByLotIdAndProductId(lot_id, product_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));

        // 입고·출고·재고 원장에서 이 LOT을 참조하면 이력 보존을 위해 409를 반환한다.
        if (repository.countReferencedLot(lot_id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LOT has receipt, shipment, or stock history.");
        }

        try {
            // 참조 검사 후 제약조건 오류가 발생해도 이 메서드 안에서 처리할 수 있도록
            // 삭제를 예약한 뒤 flush로 DB에 반영한다.
            repository.delete(lot);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    String identifier = name == null ? violation.getSQLException().getMessage() : name;
                    if (identifier != null) {
                        String upper = identifier.toUpperCase(Locale.ROOT);

                        // 검사 이후 생긴 참조를 DB 외래키가 막은 경우에도 같은 삭제 충돌을 반환한다.
                        if (upper.contains("FK_RECEIPT_ITEMS_LOT") || upper.contains("FK_SHIPMENT_ITEMS_LOT")
                                || upper.contains("FK_STOCK_MOVEMENTS_LOT")) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT,
                                    "LOT has receipt, shipment, or stock history.", exception);
                        }
                    }
                }
            }
            throw exception;
        }
    }

    // U 보조. JSON 숫자, 불린, null이 문자열 입력으로 처리되지 않도록 타입을 먼저 확인한다.
    private String patchText(JsonNode value, String field) {
        if (!value.isString()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a string.");
        }
        return value.asString();
    }

    // C·U 공통. 제조일이 있을 때 유통기한보다 늦으면 400을 반환한다. 같은 날짜는 허용한다.
    private void validateDates(LocalDate manufactured_on, LocalDate expires_on) {
        if (manufactured_on != null && manufactured_on.isAfter(expires_on)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "manufactured_on cannot be after expires_on.");
        }
    }

    // C·U 공통. 날짜 문자열의 모양을 검사한 뒤 실제 달력 날짜로 변환한다.
    private LocalDate parseDate(String value, String field) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must use YYYY-MM-DD.");
        }
        try {
            // LocalDate가 2월 30일 같은 날짜를 거른다. 연도 0000은 별도로 거른다.
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() > 0) {
                return date;
            }
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a valid date.", exception);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a valid date.");
    }
}