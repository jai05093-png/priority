package min.boot.priority.shipmentitem;

import jakarta.persistence.EntityManager;
import min.boot.priority.persistence.CriteriaQueries;

/**
 * ShipmentItemQueries에 선언된 출고 품목 일괄 삭제를 구현한다.
 * 삭제 조건은 이 클래스에서 정하고, 쿼리 생성과 실행은 CriteriaQueries에 맡긴다.
 */
class ShipmentItemQueriesImpl extends CriteriaQueries<ShipmentItem> implements ShipmentItemQueries {

    ShipmentItemQueriesImpl(EntityManager entityManager) {
        // 공통 삭제 기능에 사용할 EntityManager와 대상 엔티티 ShipmentItem을 전달한다.
        super(entityManager, ShipmentItem.class);
    }

    // D 일괄 삭제. 지정한 출고 ID에 연결된 모든 품목 행을 삭제한다.
    @Override
    public void deleteAllForShipment(Long shipmentId) {
        // row.get("shipmentId")는 엔티티의 자바 필드명이다.
        // ShipmentItem의 @Column 매핑을 통해 Oracle의 shipment_id 컬럼과 연결된다.
        // cb.equal()로 품목의 shipment_id가 전달받은 출고 ID와 같은 행을 지정한다.
        // 부모 클래스의 delete()가 조건에 맞는 행을 한 번에 삭제한다.
        delete((q, row) -> cb.equal(row.get("shipmentId"), shipmentId));
    }
}