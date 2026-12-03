package min.boot.priority.shipment;

import java.util.List;
import java.util.Optional;

/**
 * 출고 조회와 작업 전 확인에 필요한 메서드를 정의한다.
 * 실제 조회 조건과 관련 테이블을 연결하는 방식은 구현 클래스에서 확인한다.
 */
public interface ShipmentQueries {

    // U 취소 · D 삭제 전 조회. 사업자 범위 안에서 작업 대상 출고를 잠금 조회한다.
    // 상태를 변경하거나 삭제할 대상이므로 Shipment 엔티티를 반환한다.
    Optional<Shipment> findByIdForUpdate(Long shipmentId, Long businessId);

    // R 목록 조회. 지정한 사업자 범위의 출고 정보를 조회 결과 목록으로 가져온다.
    List<ShipmentRow> findAllForBusiness(Long businessId);

    // R 상세 조회. 출고 ID와 사업자 범위를 확인해 조회 결과 한 건을 가져온다.
    // 조건에 맞는 출고가 없으면 Optional.empty()로 표현한다.
    Optional<ShipmentRow> findByIdForBusiness(Long shipmentId, Long businessId);

    // C 등록 전 확인. 사업자 범위 안에서 출고할 주문 품목의 정보를 가져온다.
    // 주문 ID와 주문 상태는 주문을 확인할 때, 상품 ID는 LOT의 상품과 비교할 때 쓸 수 있다.
    Optional<ShipmentOrderItemRow> findOwnedOrderItem(Long orderItemId, Long businessId);

    // C 등록 전 확인. 사업자 범위에 속하는 LOT을 찾아 그 LOT의 상품 ID를 가져온다.
    // Optional<Long>에 담기는 값은 productId다.
    Optional<Long> findOwnedLotProduct(Long lotId, Long businessId);

    /**
     * R 목록·상세 조회에 필요한 값을 묶은 조회 결과다.
     * 출고 상태와 시각에 더해 관련 주문 ID를 담을 수 있다.
     */
    record ShipmentRow(
            Long shipmentId,                     // 출고 기본키
            Long orderId,                        // 관련 주문의 기본키
            String shipmentStatus,               // 현재 출고 상태
            java.time.LocalDateTime shippedAt,    // 출고 시각
            java.time.LocalDateTime createdAt,    // 출고 등록 시각
            java.time.LocalDateTime updatedAt     // 마지막 수정 시각
    ) {
    }

    /**
     * C 등록 전 확인에 필요한 주문 품목 조회 결과다.
     * 16번 orders의 주문 정보와 17번 order_items의 상품 정보를 함께 담는다.
     */
    record ShipmentOrderItemRow(
            Long orderId,
            String orderStatus,
            Long productId
    ) {
    }
}