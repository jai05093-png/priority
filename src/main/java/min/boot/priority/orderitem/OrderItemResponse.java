package min.boot.priority.orderitem;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * C 등록, R 목록·상세 조회, U 수량 수정의 결과로 주문 품목 한 건을 전달한다.
 * 각 항목의 이름은 응답 JSON의 키에 맞춰 snake_case로 작성한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class OrderItemResponse {
    // 17번 order_items의 기본키. 품목 상세 조회·수정·삭제 URL에 사용한다.
    private final Long order_item_id;

    // 이 품목이 속한 주문의 기본키. 16번 orders의 order_id와 연결된다.
    private final Long order_id;

    // 주문한 상품의 기본키. 03번 products의 product_id와 연결된다.
    private final Long product_id;

    // 이 품목에 기록된 주문 수량(kg). 소수 수량을 정확히 표현하도록 BigDecimal을 사용한다.
    private final BigDecimal ordered_qty_kg;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public OrderItemResponse(
            Long order_item_id,
            Long order_id,
            Long product_id,
            BigDecimal ordered_qty_kg
    ) {
        this.order_item_id = order_item_id;
        this.order_id = order_id;
        this.product_id = product_id;
        this.ordered_qty_kg = ordered_qty_kg;
    }

    @JsonProperty("order_item_id")
    public Long order_item_id() {
        return order_item_id;
    }

    @JsonProperty("order_id")
    public Long order_id() {
        return order_id;
    }

    @JsonProperty("product_id")
    public Long product_id() {
        return product_id;
    }

    @JsonProperty("ordered_qty_kg")
    public BigDecimal ordered_qty_kg() {
        return ordered_qty_kg;
    }
}
