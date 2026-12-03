package min.boot.priority.shipment;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * C 등록. 출고 초안을 만들 때 필요한 요청값을 담는다.
 * 항목 이름은 요청 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class ShipmentRequest {
    // 출고 대상인 17번 order_items의 품목 기본키다.
    // 서비스는 이 ID로 관련 주문의 상태와 주문 품목의 상품 ID를 확인할 수 있다.
    private final Long order_item_id;

    // 출고에 사용할 14번 lots의 기본키다.
    // LOT에 연결된 상품 ID를 조회해 주문 품목의 상품 ID와 비교하는 데 사용한다.
    private final Long lot_id;

    // 이 출고 품목에 기록할 수량(kg)이다.
    // 200.50처럼 소수 수량을 정확히 표현하기 위해 BigDecimal을 사용한다.
    private final BigDecimal shipped_qty_kg;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public ShipmentRequest(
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
