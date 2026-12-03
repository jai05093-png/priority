package min.boot.priority.shipmentitem;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * C 등록, R 목록·상세 조회, U 수정의 결과로 출고 품목 한 건을 전달한다.
 * 각 항목의 이름은 응답 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class ShipmentItemResponse {
    // 19번 shipment_items의 기본키다. 품목 상세 조회·수정·삭제 시 사용한다.
    private final Long shipment_item_id;

    // 이 품목이 속한 출고 헤더의 ID다. 18번 shipments의 shipment_id와 연결된다.
    private final Long shipment_id;

    // 이 출고가 처리하는 주문 품목의 ID다. 17번 order_items의 기본키를 가리킨다.
    private final Long order_item_id;

    // 출고에 사용하는 LOT의 ID다. 14번 lots의 lot_id와 연결된다.
    private final Long lot_id;

    // 이 출고 품목에 기록된 수량(kg)이다. 초안 상태에서도 값이 들어간다.
    // 200.50 같은 소수 수량을 정확히 표현하기 위해 BigDecimal을 사용한다.
    private final BigDecimal shipped_qty_kg;

    // 연결된 재고 이동 기록의 ID다. 15번 stock_movements의 기본키를 가리킨다.
    // ShipmentItem 생성자는 이 값을 설정하지 않으므로 새 품목에서는 null이다.
    private final Long movement_id;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public ShipmentItemResponse(
            Long shipment_item_id,
            Long shipment_id,
            Long order_item_id,
            Long lot_id,
            BigDecimal shipped_qty_kg,
            Long movement_id
    ) {
        this.shipment_item_id = shipment_item_id;
        this.shipment_id = shipment_id;
        this.order_item_id = order_item_id;
        this.lot_id = lot_id;
        this.shipped_qty_kg = shipped_qty_kg;
        this.movement_id = movement_id;
    }

    @JsonProperty("shipment_item_id")
    public Long shipment_item_id() {
        return shipment_item_id;
    }

    @JsonProperty("shipment_id")
    public Long shipment_id() {
        return shipment_id;
    }

    @JsonProperty("order_item_id")
    public Long order_item_id() {
        return order_item_id;
    }

    @JsonProperty("lot_id")
    public Long lot_id() {
        return lot_id;
    }

    @JsonProperty("shipped_qty_kg")
    public BigDecimal shipped_qty_kg() {
        return shipped_qty_kg;
    }

    @JsonProperty("movement_id")
    public Long movement_id() {
        return movement_id;
    }
}
