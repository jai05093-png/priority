package min.boot.priority.orderitem;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.Predicate;
import min.boot.priority.persistence.CriteriaQueries;
import min.boot.priority.order.Order;
import min.boot.priority.product.Product;
import min.boot.priority.shipmentitem.ShipmentItem;
import java.util.List;
import java.util.Optional;

/**
 * OrderItemQueries에 선언된 메서드를 JPA Criteria API로 구현한다.
 * 품목 조회, 등록 전 상품 확인, 삭제 전 출고 이력 확인에 쓰인다.
 */
class OrderItemQueriesImpl extends CriteriaQueries<OrderItem> implements OrderItemQueries {

    OrderItemQueriesImpl(EntityManager entityManager) {
        // 공통 조회 클래스에 DB 접근을 담당하는 EntityManager와 기본 조회 대상인 OrderItem을 전달한다.
        super(entityManager, OrderItem.class);
    }

    // R 목록 조회. 특정 주문에 속하고 사업자 범위가 맞는 품목들을 가져온다.
    @Override
    public List<OrderItem> findAllForOrder(Long orderId, Long businessId) {
        // row는 조회 대상인 OrderItem을 가리킨다.
        // Sort의 true는 오름차순을 뜻하므로 품목 ID가 작은 행부터 반환한다.
        return select(
                (q, row) -> ownedItem(q, row, orderId, businessId),
                new Sort("orderItemId", true)
        ).getResultList();
    }

    // R 상세 조회 · U/D 대상 확인. 지정한 주문 아래에서 품목 한 건을 찾는다.
    @Override
    public Optional<OrderItem> findByIdForOrder(Long orderId, Long orderItemId, Long businessId) {
        // 품목 기본키가 같아도, 주문 ID 또는 사업자 소속이 맞지 않으면 결과에서 제외된다.
        // first의 마지막 인자 false는 이 조회에서 품목 행 잠금을 요청하지 않는다는 뜻이다.
        return first(
                select((q, row) -> cb.and(
                        cb.equal(row.get("orderItemId"), orderItemId),
                        ownedItem(q, row, orderId, businessId)
                )),
                false
        );
    }

    // D 사전 확인. 이 주문 품목을 참조하는 19번 shipment_items의 행 수를 센다.
    @Override
    public long countShipmentItems(Long orderItemId) {
        // 이 메서드는 출고 확정 상태를 검사하지 않는다. 연결된 출고 품목 행을 각각 한 건으로 센다.
        return count(ShipmentItem.class, (q, row) -> cb.equal(row.get("orderItemId"), orderItemId));
    }

    // C 사전 확인. 03번 products에서 등록할 상품의 소속과 활성 상태를 확인한다.
    @Override
    public long countActiveProduct(Long productId, Long businessId) {
        // 상품 ID, 사업자 ID, 활성 상태 Y가 모두 일치해야 한다.
        // 결과가 0이면 이 세 조건을 만족하는 상품이 없다는 뜻이다.
        return count(Product.class, (q, row) -> cb.and(
                cb.equal(row.get("productId"), productId),
                cb.equal(row.get("businessId"), businessId),
                cb.equal(row.get("isActive"), "Y")
        ));
    }

    // R·U·D 대상 조회 공통. 주문 ID와 농가·상품의 소속을 함께 확인하는 조건을 만든다.
    private Predicate ownedItem(CommonAbstractCriteria query, jakarta.persistence.criteria.Root<OrderItem> item,
                                Long orderId, Long businessId) {
        return cb.and(
                // 1. 품목의 주문 ID가 URL로 전달된 주문 ID와 일치해야 한다.
                cb.equal(item.get("orderId"), orderId),

                // 2. 이 품목이 참조하는 주문이 존재하고, 그 주문의 농가가 현재 사업자 소속이어야 한다.
                // ownsFarm의 false는 농가의 활성 상태까지 요구하지 않는다는 뜻이다.
                exists(query, Order.class, (sub, order) -> cb.and(
                        cb.equal(order.get("orderId"), item.get("orderId")),
                        ownsFarm(sub, order.get("farmId"), businessId, false)
                )),

                // 3. 품목에 연결된 상품도 현재 사업자 소속이어야 한다.
                // null은 축종 조건을 생략하고, false는 상품의 활성 상태를 요구하지 않는다.
                ownsProduct(query, item.get("productId"), businessId, null, false)
        );
    }
}