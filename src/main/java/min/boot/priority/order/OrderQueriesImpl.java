package min.boot.priority.order;

import jakarta.persistence.EntityManager;
import min.boot.priority.persistence.CriteriaQueries;
import min.boot.priority.farm.Farm;
import min.boot.priority.orderitem.OrderItem;
import java.util.List;
import java.util.Optional;

/**
 * OrderQueries에 선언된 조회 기능을 JPA Criteria API로 구현한다.
 * 목록·상세 조회와 등록·수정·삭제에 필요한 사전 확인을 담당한다.
 */
class OrderQueriesImpl extends CriteriaQueries<Order> implements OrderQueries {

    OrderQueriesImpl(EntityManager entityManager) {
        // 공통 조회 클래스에 EntityManager와 기본 조회 대상인 Order를 전달한다.
        super(entityManager, Order.class);
    }

    // R 목록 조회. 현재 사업자 소속 농가들의 주문을 가져온다.
    @Override
    public List<Order> findAllForBusiness(Long businessId) {
        // q는 조회 조건을 구성하는 쿼리이고, row는 조회 대상 주문을 가리킨다.
        // ownsFarm의 false는 농가의 소속을 확인할 때 활성 상태까지 요구하지 않는다는 뜻이다.
        // 등록 시각이 최신인 주문부터 정렬하고, 시각이 같으면 주문 ID가 큰 것을 먼저 보여준다.
        return select(
                (q, row) -> ownsFarm(q, row.get("farmId"), businessId, false),
                new Sort("createdAt", false),
                new Sort("orderId", false)
        ).getResultList();
    }

    // R 상세 조회. 주문 ID와 농가 소속이 모두 일치하는 주문 한 건을 찾는다.
    @Override
    public Optional<Order> findByIdForBusiness(Long id, Long businessId) {
        // cb.and는 두 조건을 모두 만족해야 한다는 뜻이다.
        // first의 두 번째 인자인 false는 주문 행을 잠그지 않고 조회한다는 뜻이다.
        return first(
                select((q, row) -> cb.and(
                        cb.equal(row.get("orderId"), id),
                        ownsFarm(q, row.get("farmId"), businessId, false)
                )),
                false
        );
    }

    // U·D 사전 조회. 수정하거나 삭제할 주문을 조회하면서 해당 주문 행을 잠근다.
    @Override
    public Optional<Order> findByIdForUpdate(Long orderId, Long businessId) {
        // 상세 조회와 소속 조건은 같다. first의 마지막 인자 true가 행 잠금을 요청한다.
        // 서비스 트랜잭션이 진행되는 동안 같은 주문을 동시에 변경하는 작업을 조정한다.
        return first(
                select((q, row) -> cb.and(
                        cb.equal(row.get("orderId"), orderId),
                        ownsFarm(q, row.get("farmId"), businessId, false)
                )),
                true
        );
    }

    // D 사전 확인. 해당 주문을 참조하는 order_items의 행 수를 센다.
    @Override
    public long countItems(Long orderId) {
        // 이 조건에서 row는 OrderItem이다. orderId가 일치하는 품목 행마다 한 건으로 센다.
        return count(OrderItem.class, (q, row) -> cb.equal(row.get("orderId"), orderId));
    }

    // C 사전 확인. 주문을 연결할 농가가 현재 사업자 소속이고 활성 상태인지 확인한다.
    @Override
    public long countActiveFarm(Long farmId, Long businessId) {
        // 이 조건에서 row는 Farm이다. 농가 ID, 사업자 ID, 활성 상태 Y를 모두 확인한다.
        // 결과가 0이면 세 조건을 모두 충족하는 농가가 없다는 뜻이다.
        return count(Farm.class, (q, row) -> cb.and(
                cb.equal(row.get("farmId"), farmId),
                cb.equal(row.get("businessId"), businessId),
                cb.equal(row.get("isActive"), "Y")
        ));
    }
}