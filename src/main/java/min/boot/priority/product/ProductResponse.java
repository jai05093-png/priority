package min.boot.priority.product;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * C 등록, R 목록·상세 조회, U 부분 수정의 결과로 상품 한 건의 정보를 전달한다.
 * 항목 이름은 응답 JSON의 키에 맞춰 snake_case로 작성한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class ProductResponse {
    // 상품의 기본키다. 상품 상세 조회·수정·비활성화 URL에 사용한다.
    // 주문 품목(order_items)과 LOT(lots)도 이 ID로 상품에 연결된다.
    private final Long product_id;

    // 이 상품이 속한 사업자의 ID다.
    private final Long business_id;

    // 업무에서 상품을 식별하는 코드다. API 경로에는 위의 product_id를 사용한다.
    private final String product_code;

    // 화면에 표시할 상품 이름이다. 예를 들어 볏짚, 배합사료가 있다.
    private final String product_name;

    // 이 상품을 급여할 가축의 종류다. 신규 상품 등록 시 "한우"로 설정된다.
    private final String livestock_type;

    // 사료를 급여하는 성장 또는 사육 단계다.
    private final String feeding_stage;

    // 한 포장의 중량(kg)이다. BigDecimal로 소수 단위까지 표현한다.
    private final BigDecimal package_weight_kg;

    // 상품별로 확보해 두려는 안전재고 기준량(kg)이다.
    // 현재 재고량은 재고 이동 기록을 바탕으로 별도로 계산한다.
    private final BigDecimal safety_stock_kg;

    // 상품 단위의 공급 상태다. 새 상품은 AVAILABLE로 시작한다.
    private final String supply_status;

    // 공급을 차단한 사유다. 저장된 사유가 없으면 null일 수 있다.
    private final String supply_block_reason;

    // 공급 상태를 처음 설정하거나 마지막으로 변경한 시각이다.
    private final LocalDateTime supply_status_changed_at;

    // 상품 자체의 활성 여부다. Y는 활성, N은 비활성을 뜻한다.
    private final String is_active;

    // 상품을 최초로 등록한 시각이다.
    private final LocalDateTime created_at;

    // 상품 정보를 마지막으로 수정하거나 비활성화한 시각이다.
    // 최초 등록 직후에는 null이다.
    private final LocalDateTime updated_at;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public ProductResponse(
            Long product_id,
            Long business_id,
            String product_code,
            String product_name,
            String livestock_type,
            String feeding_stage,
            BigDecimal package_weight_kg,
            BigDecimal safety_stock_kg,
            String supply_status,
            String supply_block_reason,
            LocalDateTime supply_status_changed_at,
            String is_active,
            LocalDateTime created_at,
            LocalDateTime updated_at
    ) {
        this.product_id = product_id;
        this.business_id = business_id;
        this.product_code = product_code;
        this.product_name = product_name;
        this.livestock_type = livestock_type;
        this.feeding_stage = feeding_stage;
        this.package_weight_kg = package_weight_kg;
        this.safety_stock_kg = safety_stock_kg;
        this.supply_status = supply_status;
        this.supply_block_reason = supply_block_reason;
        this.supply_status_changed_at = supply_status_changed_at;
        this.is_active = is_active;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    @JsonProperty("product_id")
    public Long product_id() {
        return product_id;
    }

    @JsonProperty("business_id")
    public Long business_id() {
        return business_id;
    }

    @JsonProperty("product_code")
    public String product_code() {
        return product_code;
    }

    @JsonProperty("product_name")
    public String product_name() {
        return product_name;
    }

    @JsonProperty("livestock_type")
    public String livestock_type() {
        return livestock_type;
    }

    @JsonProperty("feeding_stage")
    public String feeding_stage() {
        return feeding_stage;
    }

    @JsonProperty("package_weight_kg")
    public BigDecimal package_weight_kg() {
        return package_weight_kg;
    }

    @JsonProperty("safety_stock_kg")
    public BigDecimal safety_stock_kg() {
        return safety_stock_kg;
    }

    @JsonProperty("supply_status")
    public String supply_status() {
        return supply_status;
    }

    @JsonProperty("supply_block_reason")
    public String supply_block_reason() {
        return supply_block_reason;
    }

    @JsonProperty("supply_status_changed_at")
    public LocalDateTime supply_status_changed_at() {
        return supply_status_changed_at;
    }

    @JsonProperty("is_active")
    public String is_active() {
        return is_active;
    }

    @JsonProperty("created_at")
    public LocalDateTime created_at() {
        return created_at;
    }

    @JsonProperty("updated_at")
    public LocalDateTime updated_at() {
        return updated_at;
    }
}
