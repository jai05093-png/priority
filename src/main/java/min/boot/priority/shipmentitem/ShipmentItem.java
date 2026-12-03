package min.boot.priority.shipmentitem;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * 출고에 속한 품목 한 행을 표현한다.
 * 출고 헤더, 주문 품목, LOT, 재고 이동 기록을 각각의 ID로 연결한다.
 * 자바 필드명은 camelCase를 사용하고, @Column으로 Oracle 컬럼명에 매핑한다.
 */
@Entity
@Table(name = "shipment_items")
public class ShipmentItem {

    // 출고 품목 한 행의 기본키다. 저장할 때 DB가 값을 생성한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shipment_item_id")
    private Long shipmentItemId;

    // 이 품목이 속한 출고의 ID다. 18번 shipments의 shipment_id와 연결된다.
    @Column(name = "shipment_id")
    private Long shipmentId;

    // 출고 대상인 주문 품목의 ID다. 17번 order_items의 order_item_id와 연결된다.
    // 이 값으로 어느 주문 품목의 미출고량에 반영할 수량인지 확인한다.
    @Column(name = "order_item_id")
    private Long orderItemId;

    // 출고에 사용할 LOT의 ID다. 14번 lots의 lot_id와 연결된다.
    @Column(name = "lot_id")
    private Long lotId;

    // 이 행에 기록된 출고 수량(kg)이다. 초안 상태에서도 수량을 기록할 수 있다.
    // precision = 12, scale = 2는 전체 12자리 중 소수부가 2자리라는 뜻이다.
    @Column(name = "shipped_qty_kg", precision = 12, scale = 2)
    private BigDecimal shippedQtyKg;

    // 연결된 재고 이동 기록의 ID다. 15번 stock_movements의 movement_id를 가리킨다.
    // 새 출고 품목의 생성자에서는 이 값을 설정하지 않으므로 처음에는 null이다.
    @Column(name = "movement_id")
    private Long movementId;

    // JPA가 DB에서 조회한 값으로 엔티티를 만들 때 사용하는 기본 생성자다.
    protected ShipmentItem() {
    }

    // C 등록 준비. ShipmentService에서 출고 초안의 첫 품목을 만들 때도 호출한다.
    public ShipmentItem(Long shipmentId, Long orderItemId, Long lotId, BigDecimal shippedQtyKg) {
        this.shipmentId = shipmentId;
        this.orderItemId = orderItemId;
        this.lotId = lotId;

        // 200이나 200.5를 각각 200.00, 200.50으로 맞춘다.
        // 반올림 규칙이 없으므로 200.125처럼 반올림이 필요한 값은 예외가 발생한다.
        this.shippedQtyKg = shippedQtyKg.setScale(2);
    }

    // U 수정. 출고와 주문 품목의 연결을 유지하면서 LOT과 수량을 바꾼다.
    void update(Long lotId, BigDecimal shippedQtyKg) {
        this.lotId = lotId;
        this.shippedQtyKg = shippedQtyKg.setScale(2);
    }

    // C·R·U 공통. 엔티티의 현재 값을 품목 API 응답용 객체에 옮긴다.
    ShipmentItemResponse toResponse() {
        return new ShipmentItemDto(shipmentItemId, shipmentId, orderItemId, lotId,
                shippedQtyKg, movementId).toResponse();
    }

    // C 보조. 저장 후 생성된 출고 품목 ID를 꺼내 출고 등록 응답에 담을 때 사용한다.
    public Long shipmentItemId() {
        return shipmentItemId;
    }
}