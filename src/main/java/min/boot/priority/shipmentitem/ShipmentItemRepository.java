package min.boot.priority.shipmentitem;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/**
 * 출고 품목을 조회하고 저장하는 저장소다.
 * JpaRepository<ShipmentItem, Long>의 Long은 기본키인 shipmentItemId의 타입이다.
 * C 등록과 D 개별 삭제에는 JpaRepository의 save(), delete()를 사용한다.
 * D 일괄 삭제에는 ShipmentItemQueries의 deleteAllForShipment()를 사용한다.
 */
public interface ShipmentItemRepository extends JpaRepository<ShipmentItem, Long>, ShipmentItemQueries {

    // R 목록 조회. 지정한 출고에 속한 품목만 가져온다.
    // OrderByShipmentItemIdAsc는 품목 ID가 작은 순서부터 반환한다는 뜻이다.
    List<ShipmentItem> findAllByShipmentIdOrderByShipmentItemIdAsc(Long shipmentId);

    // R 상세 조회 · U 수정 및 D 개별 삭제 전 대상 확인.
    // 부모 출고 ID와 출고 품목 ID가 모두 일치하는 행을 찾는다.
    // 일치하는 행이 없으면 Optional.empty()를 반환한다.
    Optional<ShipmentItem> findByShipmentIdAndShipmentItemId(Long shipmentId, Long shipmentItemId);

    // D 출고 전체 삭제 전 확인. 지정한 출고에서 movement_id가 있는 품목 행을 센다.
    // 결과가 1 이상이면 재고 이동 기록에 연결된 품목이 있다는 뜻이다.
    long countByShipmentIdAndMovementIdIsNotNull(Long shipmentId);

    // R 집계. 지정한 출고에 속한 전체 품목 행을 센다.
    // movement_id가 비어 있는 행도 포함하며, 수량(kg)을 더하는 메서드는 아니다.
    long countByShipmentId(Long shipmentId);
}