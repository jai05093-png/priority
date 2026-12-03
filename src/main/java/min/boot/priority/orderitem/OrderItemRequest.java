package min.boot.priority.orderitem;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * C 등록. POST /api/orders/{order_id}/items의 JSON 본문을 담는다.
 * 항목 이름은 요청 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class OrderItemRequest {
    // 주문에 추가할 상품의 기본키다. 03번 products의 product_id와 연결된다.
    private final Long product_id;

    // 이 상품의 주문 수량이다. 단위는 kg이며, 소수 수량을 정확히 다루기 위해 BigDecimal을 사용한다.
    private final BigDecimal ordered_qty_kg;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public OrderItemRequest(
            @JsonProperty("product_id") Long product_id,
            @JsonProperty("ordered_qty_kg") BigDecimal ordered_qty_kg
    ) {
        this.product_id = product_id;
        this.ordered_qty_kg = ordered_qty_kg;
    }

    public Long product_id() {
        return product_id;
    }

    public BigDecimal ordered_qty_kg() {
        return ordered_qty_kg;
    }
}
