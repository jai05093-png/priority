package min.boot.priority.shipmentitem;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * C 등록. POST /api/shipments/{shipment_id}/items의 JSON 본문을 담는다.
 * 필드 이름은 요청 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class ShipmentItemRequest {
    // 출고 대상인 17번 order_items의 기본키다.
    // 이 값으로 어느 주문 품목의 출고인지 연결한다.
    private final Long order_item_id;

    // 출고에 사용할 14번 lots의 기본키다.
    // LOT에 연결된 상품이 주문 품목의 상품과 일치하는지 확인하는 데 쓰인다.
    private final Long lot_id;

    // 이 출고 품목에 기록할 수량(kg)이다.
    // 200.50 같은 소수 수량을 정확하게 다루기 위해 BigDecimal을 사용한다.
    private final BigDecimal shipped_qty_kg;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public ShipmentItemRequest(
            @JsonProperty("order_item_id") Long order_item_id,
            @JsonProperty("lot_id") Long lot_id,
            @JsonProperty("shipped_qty_kg") BigDecimal shipped_qty_kg
    ) {
        this.order_item_id = order_item_id;
        this.lot_id = lot_id;
        this.shipped_qty_kg = shipped_qty_kg;
    }

    public Long order_item_id() {
        return order_item_id;
    }

    public Long lot_id() {
        return lot_id;
    }

    public BigDecimal shipped_qty_kg() {
        return shipped_qty_kg;
    }
}
