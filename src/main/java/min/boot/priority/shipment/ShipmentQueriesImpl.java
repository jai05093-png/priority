package min.boot.priority.shipment;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import min.boot.priority.persistence.CriteriaQueries;
import min.boot.priority.farm.Farm;
import min.boot.priority.lot.Lot;
import min.boot.priority.order.Order;
import min.boot.priority.orderitem.OrderItem;
import min.boot.priority.shipmentitem.ShipmentItem;
import java.util.List;
import java.util.Optional;

/**
 * ShipmentQueries에 선언된 기능을 JPA Criteria API로 구현한다.
 * 출고의 주문·사업자 소속을 확인하고, 등록에 필요한 주문 품목과 LOT 정보를 조회한다.
 */
class ShipmentQueriesImpl extends CriteriaQueries<Shipment> implements ShipmentQueries {

    ShipmentQueriesImpl(EntityManager entityManager) {
        // 공통 조회 클래스에 기본 조회 대상인 Shipment를 전달한다.
        super(entityManager, Shipment.class);
    }

    // U 취소 · D 삭제 전 조회. 출고의 소속을 확인하고 출고 헤더 행을 잠근다.
    @Override
    public Optional<Shipment> findByIdForUpdate(Long shipmentId, Long businessId) {
        return first(select((q, shipment) -> {
            // 바깥 쿼리의 출고 헤더에 연결된 상세를 검사할 서브쿼리다.
            var owned = q.subquery(Long.class);
            var detail = owned.from(ShipmentItem.class);
            var item = owned.from(OrderItem.class);
            var order = owned.from(Order.class);
            var farm = owned.from(Farm.class);

            // 출고 품목 → 주문 품목 → 주문 → 농가 순서로 ID를 맞춰 연결한다.
            owned.select(detail.get("shipmentId")).where(
                            cb.equal(detail.get("shipmentId"), shipment.get("shipmentId")),
                            cb.equal(detail.get("orderItemId"), item.get("orderItemId")),
                            cb.equal(item.get("orderId"), order.get("orderId")),
                            cb.equal(order.get("farmId"), farm.get("farmId")))
                    .groupBy(detail.get("shipmentId"))
                    // 출고의 상세들을 묶은 뒤, 한 주문과 지정 사업자에 속하는지 검사한다.
                    .having(singleOwnedOrder(order.get("orderId"), farm.get("businessId"), businessId));

            // URL의 출고 ID가 일치하고 소속 검사도 통과한 헤더를 조회한다.
            // first()의 true는 바깥 쿼리의 대상인 Shipment 행에 잠금을 요청한다.
            return cb.and(cb.equal(shipment.get("shipmentId"), shipmentId), cb.exists(owned));
        }), true);
    }

    // R 목록 조회. 출고 ID를 null로 전달해 특정 출고로 범위를 좁히지 않는다.
    @Override
    public List<ShipmentRow> findAllForBusiness(Long businessId) {
        return readHeaders(businessId, null);
    }

    // R 상세 조회. 같은 조회 규칙에 출고 ID 조건을 추가한다.
    @Override
    public Optional<ShipmentRow> findByIdForBusiness(Long shipmentId, Long businessId) {
        return readHeaders(businessId, shipmentId).stream().findFirst();
    }

    // C 등록 전 확인. 출고할 주문 품목에서 주문 ID, 주문 상태, 상품 ID를 읽는다.
    @Override
    public Optional<ShipmentOrderItemRow> findOwnedOrderItem(Long orderItemId, Long businessId) {
        var query = cb.createQuery(ShipmentOrderItemRow.class);
        var item = query.from(OrderItem.class);
        var order = query.from(Order.class);

        // cb.construct()는 조회한 세 값을 ShipmentOrderItemRow 생성자에 전달한다.
        // 주문 농가와 품목 상품은 둘 다 지정 사업자 소속이어야 한다.
        // ownsFarm과 ownsProduct의 false는 활성 상태 조건을 생략한다는 뜻이다.
        query.select(cb.construct(ShipmentOrderItemRow.class, order.get("orderId"), order.get("orderStatus"),
                item.get("productId"))).where(cb.equal(item.get("orderItemId"), orderItemId),
                cb.equal(item.get("orderId"), order.get("orderId")),
                ownsFarm(query, order.get("farmId"), businessId, false),
                ownsProduct(query, item.get("productId"), businessId, null, false));
        return entityManager.createQuery(query).getResultList().stream().findFirst();
    }

    // C 등록 전 확인. LOT의 연결 상품이 지정 사업자 소속이면 그 상품 ID를 반환한다.
    @Override
    public Optional<Long> findOwnedLotProduct(Long lotId, Long businessId) {
        var query = cb.createQuery(Long.class);
        var lot = query.from(Lot.class);

        // 조건에는 LOT ID를 사용하고, 조회 결과에는 상품 ID를 담는다.
        // 서비스가 이 상품 ID를 주문 품목의 상품 ID와 비교할 수 있다.
        query.select(lot.get("productId")).where(cb.equal(lot.get("lotId"), lotId),
                ownsProduct(query, lot.get("productId"), businessId, null, false));
        return entityManager.createQuery(query).getResultList().stream().findFirst();
    }

    // R 조회 및 U·D 잠금 조회 공통. 출고별로 묶인 주문과 사업자를 검사한다.
    private Predicate singleOwnedOrder(Expression<Long> orderId, Expression<Long> owner, Long businessId) {
        // 주문 ID의 최솟값과 최댓값이 같으면 그룹에 연결된 주문 ID가 모두 같다.
        // 사업자 ID의 최솟값과 최댓값도 둘 다 지정 사업자 ID와 같아야 한다.
        return cb.and(cb.equal(cb.min(orderId), cb.max(orderId)),
                cb.equal(cb.min(owner), businessId), cb.equal(cb.max(owner), businessId));
    }

    // R 공통 조회. 출고별로 상세를 묶어 출고 헤더와 관련 주문 ID를 한 행으로 반환한다.
    private List<ShipmentRow> readHeaders(Long businessId, Long shipmentId) {
        var query = cb.createQuery(ShipmentRow.class);
        var shipment = query.from(Shipment.class);
        var detail = query.from(ShipmentItem.class);
        var item = query.from(OrderItem.class);
        var order = query.from(Order.class);
        var farm = query.from(Farm.class);

        // get()에 쓰는 이름은 Oracle 컬럼명이 아니라 JPA 엔티티의 자바 속성명이다.
        var id = shipment.<Long>get("shipmentId");
        var status = shipment.<String>get("shipmentStatus");
        var shippedAt = shipment.<java.time.LocalDateTime>get("shippedAt");
        var createdAt = shipment.<java.time.LocalDateTime>get("createdAt");
        var updatedAt = shipment.<java.time.LocalDateTime>get("updatedAt");
        var orderId = order.<Long>get("orderId");

        // 같은 주문에 속한다는 검사를 통과한 그룹에서 min(orderId)를 관련 주문 ID로 사용한다.
        query.select(cb.construct(ShipmentRow.class, id, cb.min(orderId), status, shippedAt, createdAt, updatedAt))
                // 연결되는 상세가 있는 출고만 조회에 포함된다.
                // 목록 조회에서는 shipmentId가 null이므로 출고 ID 조건을 생략한다.
                .where(cb.equal(detail.get("shipmentId"), id),
                        cb.equal(detail.get("orderItemId"), item.get("orderItemId")),
                        cb.equal(item.get("orderId"), orderId),
                        cb.equal(order.get("farmId"), farm.get("farmId")),
                        shipmentId == null ? cb.conjunction() : cb.equal(id, shipmentId))
                .groupBy(id, status, shippedAt, createdAt, updatedAt)
                .having(singleOwnedOrder(orderId, farm.get("businessId"), businessId))
                // 최근 등록 순으로 조회한다. 등록 시각이 같으면 출고 ID가 큰 행이 먼저다.
                .orderBy(cb.desc(createdAt), cb.desc(id));
        return entityManager.createQuery(query).getResultList();
    }
}