package min.boot.priority.shipment;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 출고의 상태와 시각을 관리하는 엔티티다.
 * 출고에 속한 품목은 shipment_items에서 shipment_id로 연결한다.
 */
@Entity
@Table(name = "shipments")
public class Shipment {

    // 출고 한 건의 기본키다. 저장할 때 DB가 값을 생성한다.
    // shipment_items에서 이 값을 참조해 출고와 품목을 연결한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shipment_id")
    private Long shipmentId;

    // 현재 출고 상태다. draft()는 DRAFT를, cancel()은 CANCELLED를 설정한다.
    @Column(name = "shipment_status")
    private String shipmentStatus;

    // 출고 시각을 보관한다. draft()로 초안을 만들 때는 값이 비어 있다.
    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    // 출고 초안을 최초로 만든 시각이다.
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // 출고 정보가 마지막으로 수정된 시각이다. cancel()에서 취소 시각을 기록한다.
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // JPA가 조회 결과로 Shipment 객체를 만들 때 사용할 수 있는 기본 생성자다.
    protected Shipment() {
    }

    // C 등록 준비. 서비스가 저장할 새 출고 초안을 만든다.
    static Shipment draft() {
        Shipment shipment = new Shipment();
        shipment.shipmentStatus = "DRAFT";

        // 초 아래 6자리인 마이크로초 단위까지 남긴다.
        shipment.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        return shipment;
    }

    // C·R 보조. 현재 객체에 담긴 출고 ID를 꺼낸다.
    Long shipmentId() {
        return shipmentId;
    }

    // 상태 확인. 현재 출고가 초안이면 true를 반환한다.
    public boolean isDraft() {
        return "DRAFT".equals(shipmentStatus);
    }

    // U 상태 변경. 출고 상태를 CANCELLED로 바꾸고 수정 시각을 기록한다.
    ShipmentReadResponse cancel(Long order_id) {
        this.shipmentStatus = "CANCELLED";
        this.updatedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);

        // Shipment에 주문 ID 필드가 없으므로 호출부에서 받은 order_id를 응답에 함께 담는다.
        return new ShipmentDto(shipmentId, order_id, shipmentStatus, shippedAt, createdAt, updatedAt).toResponse();
    }

    // C 응답 변환. 출고 ID, 호출부에서 받은 출고 품목 ID, 출고 상태를 담는다.
    ShipmentResponse toResponse(Long shipment_item_id) {
        return new ShipmentResponse(shipmentId, shipment_item_id, shipmentStatus);
    }
}