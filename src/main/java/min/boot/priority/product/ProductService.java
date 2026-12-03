package min.boot.priority.product;

import min.boot.priority.farm.FarmRepository;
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
import tools.jackson.databind.JsonNode;

/**
 * 상품 CRUD의 업무 규칙을 처리한다.
 * ProductRepository는 상품을 다루고,
 * FarmRepository에서 제공하는 countActiveBusiness()는 등록 전 사업자 확인에 사용한다.
 */
@Service
public class ProductService {

    // 포장 중량은 최소 0.01kg이고, 안전재고는 0kg부터 입력할 수 있다.
    private static final BigDecimal MIN_PACKAGE_WEIGHT = new BigDecimal("0.01");
    private static final BigDecimal MAX_PACKAGE_WEIGHT = new BigDecimal("99999999.99");
    private static final BigDecimal MAX_SAFETY_STOCK = new BigDecimal("9999999999.99");

    // PATCH에서 허용하는 JSON 키다. 상품 코드와 축종은 수정 허용 목록에 없다.
    private static final Set<String> EDITABLE_FIELDS = Set.of("product_name", "feeding_stage", "package_weight_kg",
            "safety_stock_kg", "supply_status", "supply_block_reason");

    private final ProductRepository repository;
    private final FarmRepository farmRepository;

    // 상품을 등록하거나 조회할 때 적용하는 사업자 ID다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public ProductService(ProductRepository repository, FarmRepository farmRepository,
                          @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.farmRepository = farmRepository;
        this.business_id = business_id;
    }

    // C 등록. 입력과 사업자 상태를 확인한 뒤 새 상품을 저장한다.
    @Transactional
    public ProductResponse create(ProductRequest request) {
        // 필수 문자열을 검사하고 앞뒤 공백을 제거한 값을 사용한다.
        String product_code = requiredText(request.product_code(), "product_code", 30);
        String product_name = requiredText(request.product_name(), "product_name", 100);
        String feeding_stage = requiredText(request.feeding_stage(), "feeding_stage", 30);

        // 안전재고가 null이면 0kg을 사용한다. 포장 중량은 반드시 입력해야 한다.
        BigDecimal package_weight_kg = request.package_weight_kg();
        BigDecimal safety_stock_kg = request.safety_stock_kg() == null ? BigDecimal.ZERO : request.safety_stock_kg();
        validateWeight(package_weight_kg, "package_weight_kg", MIN_PACKAGE_WEIGHT, MAX_PACKAGE_WEIGHT);
        validateWeight(safety_stock_kg, "safety_stock_kg", BigDecimal.ZERO, MAX_SAFETY_STOCK);

        // FarmRepository의 이 메서드는 businesses 테이블에서 설정된 사업자가 활성인지 확인한다.
        // 등록에 사용할 활성 사업자가 없으면 503을 반환한다.
        if (farmRepository.countActiveBusiness(business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Development business is unavailable.");
        }

        // Product 생성자가 축종을 한우, 공급 상태를 AVAILABLE, 활성 여부를 Y로 설정한다.
        Product product = new Product(business_id, product_code, product_name, feeding_stage,
                package_weight_kg, safety_stock_kg);
        try {
            // saveAndFlush()로 저장 SQL을 DB에 보내 이 메서드 안에서 유일키 위반을 확인한다.
            // 같은 사업자에 같은 상품 코드를 동시에 등록하는 경우도 DB 유일키가 검사한다.
            return repository.saveAndFlush(product).toResponse();
        } catch (DataIntegrityViolationException exception) {
            // Spring 예외에 감싸진 원인을 따라가며 Hibernate의 제약조건 예외를 찾는다.
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    String identifier = name == null ? violation.getSQLException().getMessage() : name;

                    // 사업자와 상품 코드 조합의 중복으로 확인되면 409를 반환한다.
                    if (identifier != null && identifier.toUpperCase(Locale.ROOT).contains("UK_PRODUCTS_BUSINESS_CODE")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Product code already exists.", exception);
                    }
                }
            }
            throw exception;
        }
    }

    // R 목록 조회. 지정 사업자의 한우 상품을 상품 ID 오름차순으로 반환한다.
    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        // 조회 조건에 활성 여부가 없으므로 is_active가 N인 상품도 포함될 수 있다.
        return repository.findAllByBusinessIdAndLivestockTypeOrderByProductIdAsc(business_id, Product.CATTLE_LIVESTOCK_TYPE).stream()
                .map(Product::toResponse)
                .toList();
    }

    // R 상세 조회. 상품 ID, 사업자 ID, 축종이 일치하는 상품 한 건을 찾는다.
    @Transactional(readOnly = true)
    public ProductResponse findById(Long product_id) {
        // 조건에 맞는 상품이 없으면 404를 반환한다.
        return repository.findByProductIdAndBusinessIdAndLivestockType(product_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .map(Product::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
    }

    // U 부분 수정. 활성 상품의 정보와 공급 상태를 변경한다.
    @Transactional
    public ProductResponse update(Long product_id, JsonNode request) {
        // 수정할 필드가 하나 이상 있는 JSON 객체를 받는다.
        // 허용 목록 밖의 키가 하나라도 들어오면 400을 반환한다.
        if (request == null || !request.isObject() || request.isEmpty()
                || !EDITABLE_FIELDS.containsAll(request.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send one or more editable product fields.");
        }

        // 생략된 필드는 각 보조 메서드에서 Java null로 반환한다.
        // 전달된 값은 문자열이나 숫자 타입을 확인한 뒤 길이 또는 범위를 검사한다.
        String product_name = patchText(request, "product_name", 100);
        String feeding_stage = patchText(request, "feeding_stage", 30);
        BigDecimal package_weight_kg = patchWeight(request, "package_weight_kg", MIN_PACKAGE_WEIGHT, MAX_PACKAGE_WEIGHT);
        BigDecimal safety_stock_kg = patchWeight(request, "safety_stock_kg", BigDecimal.ZERO, MAX_SAFETY_STOCK);
        String requestedStatus = patchText(request, "supply_status", 20);
        if (requestedStatus != null && !"AVAILABLE".equals(requestedStatus) && !"BLOCKED".equals(requestedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "supply_status must be AVAILABLE or BLOCKED.");
        }

        // 차단 사유는 키를 생략한 경우와 JSON null을 명시한 경우를 구분한다.
        // reason에 원래 JSON 노드를 남겨 두고, 문자열을 보낸 경우에는 검증한 값을 따로 보관한다.
        JsonNode reason = request.get("supply_block_reason");
        String suppliedReason = reason == null || reason.isNull() ? null : patchText(request, "supply_block_reason", 255);

        // 상품 행을 잠근 상태에서 현재 활성 여부와 기존 값을 읽는다.
        // 같은 행을 변경하는 작업과 겹쳐도 기존 값 확인과 수정을 한 트랜잭션에서 처리한다.
        Product product = repository.findForUpdateByProductIdAndBusinessIdAndLivestockType(product_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
        ProductResponse current = product.toResponse();
        if (!"Y".equals(current.is_active())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Inactive products cannot be updated.");
        }

        // 공급 상태가 생략되면 기존 상태를 사용하고, 최종 상태를 기준으로 차단 사유를 검증한다.
        String supply_status = requestedStatus == null ? current.supply_status() : requestedStatus;
        String supply_block_reason = null;
        if ("BLOCKED".equals(supply_status)) {
            // 이미 차단된 상품에서 사유 키를 생략하면 기존 사유를 유지한다.
            // 새로 차단하거나 사유를 바꿀 때는 유효한 문자열이 필요하다.
            // 차단 상태에서 사유를 null로 명시하면 아래 requiredText() 검사에서 400을 반환한다.
            supply_block_reason = reason == null && "BLOCKED".equals(current.supply_status())
                    ? current.supply_block_reason() : suppliedReason;
            supply_block_reason = requiredText(supply_block_reason, "supply_block_reason", 255);
        } else if (suppliedReason != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only blocked products can have a block reason.");
        }

        // 요청에 포함된 값과 기존 값을 합쳐 Product.update()에 전달한다.
        // 공급 차단을 해제하면 차단 사유는 null로 정리된다.
        // JPA는 조회한 엔티티의 변경을 감지해 트랜잭션 종료 과정에서 DB에 반영한다.
        product.update(product_name == null ? current.product_name() : product_name,
                feeding_stage == null ? current.feeding_stage() : feeding_stage,
                package_weight_kg == null ? current.package_weight_kg() : package_weight_kg,
                safety_stock_kg == null ? current.safety_stock_kg() : safety_stock_kg,
                supply_status, supply_block_reason);
        return product.toResponse();
    }

    // D 비활성화. 상품 행을 보존하면서 is_active를 N으로 바꾼다.
    @Transactional
    public void deactivate(Long product_id) {
        // 수정과 같은 방식으로 사업자·축종 범위 안에서 상품을 잠근다.
        Product product = repository.findForUpdateByProductIdAndBusinessIdAndLivestockType(product_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));

        // 이미 비활성인 상품의 수정 시각을 보존하는 처리는 Product.deactivate()에 있다.
        product.deactivate();
    }

    // U 보조. 전달된 JSON 필드가 문자열인지 확인하고 공백과 길이를 검사한다.
    private String patchText(JsonNode request, String field, int maxLength) {
        JsonNode value = request.get(field);
        if (value == null) {
            return null;
        }
        if (!value.isString()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a string.");
        }
        return requiredText(value.asString(), field, maxLength);
    }

    // U 보조. 전달된 JSON 숫자를 BigDecimal로 읽고 범위와 소수 자릿수를 검사한다.
    private BigDecimal patchWeight(JsonNode request, String field, BigDecimal min, BigDecimal max) {
        JsonNode value = request.get(field);
        if (value == null) {
            return null;
        }
        if (!value.isNumber()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a number.");
        }
        BigDecimal amount = value.decimalValue();
        validateWeight(amount, field, min, max);
        return amount;
    }

    // C·U 공통. 값이 비어 있는지 확인하고, 앞뒤 공백을 제거한 뒤 글자 수를 검사한다.
    private String requiredText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required.");
        }
        String normalized = value.strip();
        if (normalized.codePointCount(0, normalized.length()) > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is too long.");
        }
        return normalized;
    }

    // C·U 공통. 필드별 최소·최대 범위와 유효한 소수 자릿수를 확인한다.
    private void validateWeight(BigDecimal value, String field, BigDecimal min, BigDecimal max) {
        // 소수부 끝의 0을 제외하고 검사한다. 예를 들어 20.500은 허용되고 20.501은 거부된다.
        if (value == null || value.compareTo(min) < 0 || value.compareTo(max) > 0
                || value.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    field + " must be between " + min + " and " + max + " with at most two decimal places.");
        }
    }
}