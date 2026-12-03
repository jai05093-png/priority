package min.boot.priority.product;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * C 등록. POST /api/products의 JSON 본문을 담는다.
 * 각 항목의 이름은 요청 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class ProductRequest {
    // 상품을 식별하는 코드다. Product의 productCode를 거쳐 product_code 컬럼에 저장된다.
    private final String product_code;

    // 화면에 표시할 상품 이름이다. 예를 들어 볏짚이나 옥수수 사일리지가 있다.
    private final String product_name;

    // 이 사료를 급여하는 사육 단계다.
    private final String feeding_stage;

    // 상품 한 포장의 중량(kg)이다. 예를 들어 한 포대가 20.50kg이면 20.50을 전달한다.
    // 소수 중량을 정확하게 다루기 위해 BigDecimal을 사용한다.
    private final BigDecimal package_weight_kg;

    // 상품별로 확보해 두려는 안전재고 기준량(kg)이다.
    // 실제 재고량은 stock_movements의 재고 증감 기록을 바탕으로 계산한다.
    private final BigDecimal safety_stock_kg;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public ProductRequest(
            @JsonProperty("product_code") String product_code,
            @JsonProperty("product_name") String product_name,
            @JsonProperty("feeding_stage") String feeding_stage,
            @JsonProperty("package_weight_kg") BigDecimal package_weight_kg,
            @JsonProperty("safety_stock_kg") BigDecimal safety_stock_kg
    ) {
        this.product_code = product_code;
        this.product_name = product_name;
        this.feeding_stage = feeding_stage;
        this.package_weight_kg = package_weight_kg;
        this.safety_stock_kg = safety_stock_kg;
    }

    public String product_code() {
        return product_code;
    }

    public String product_name() {
        return product_name;
    }

    public String feeding_stage() {
        return feeding_stage;
    }

    public BigDecimal package_weight_kg() {
        return package_weight_kg;
    }

    public BigDecimal safety_stock_kg() {
        return safety_stock_kg;
    }
}
