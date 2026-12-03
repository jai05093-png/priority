package min.boot.priority.stockmovement;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import min.boot.priority.persistence.CriteriaQueries;
import min.boot.priority.lot.Lot;
import min.boot.priority.persistence.ReceiptReference;
import min.boot.priority.shipmentitem.ShipmentItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * StockMovementQueries에 선언된 조회와 집계를 JPA Criteria API로 구현한다.
 * 재고 이동의 조회 범위를 확인하고, 입출고 참조 여부와 LOT별 재고 합계를 조회한다.
 */
class StockMovementQueriesImpl extends CriteriaQueries<StockMovement> implements StockMovementQueries {

    StockMovementQueriesImpl(EntityManager entityManager) {
        // 공통 조회 클래스에 기본 조회 대상인 StockMovement를 전달한다.
        super(entityManager, StockMovement.class);
    }

    // R 목록 조회. 지정한 사업자와 축종에 해당하는 재고 이동 기록을 가져온다.
    @Override
    public List<StockMovement> findAllForBusiness(Long businessId, String livestockType) {
        // 발생 시각이 최신인 기록부터 반환한다.
        // 발생 시각이 같으면 이동 기록 ID가 큰 행을 먼저 반환한다.
        return select(
                (q, row) -> ownsLot(q, row.get("lotId"), businessId, livestockType),
                new Sort("occurredAt", false),
                new Sort("movementId", false)
        ).getResultList();
    }

    // R 상세 조회. 이동 기록 ID와 연결 LOT의 상품 소속 조건을 함께 확인한다.
    @Override
    public Optional<StockMovement> findByIdForBusiness(Long movementId, Long businessId, String livestockType) {
        // first()의 마지막 인자인 false는 행 잠금 없이 조회한다는 뜻이다.
        // 조회 조건을 만족하는 행이 없으면 Optional.empty()를 반환한다.
        return first(
                select((q, row) -> cb.and(
                        cb.equal(row.get("movementId"), movementId),
                        ownsLot(q, row.get("lotId"), businessId, livestockType)
                )),
                false
        );
    }

    // U 정정 · D 취소 전 확인. 해당 원장 행을 입고 또는 출고 품목이 참조하는지 검사한다.
    @Override
    public long countLinkedMovement(Long movementId) {
        // 두 exists() 중 하나만 참이어도 해당 StockMovement 행을 센다.
        // 기본키로 원장 한 행을 지정하므로, 참조 품목이 여러 개여도 결과는 0 또는 1이다.
        return count(StockMovement.class, (q, movement) -> cb.and(
                cb.equal(movement.get("movementId"), movementId),
                cb.or(
                        exists(q, ReceiptReference.class, (sub, row) ->
                                cb.equal(row.get("movementId"), movement.get("movementId"))),
                        exists(q, ShipmentItem.class, (sub, row) ->
                                cb.equal(row.get("movementId"), movement.get("movementId")))
                )
        ));
    }

    // R 집계. 지정한 LOT에 기록된 재고 증가량과 감소량을 DB에서 합산한다.
    @Override
    public Optional<BigDecimal> sumForLot(Long lotId) {
        var query = cb.createQuery(BigDecimal.class);
        var row = query.from(StockMovement.class);

        // quantityDeltaKg는 자바 엔티티 속성명이며, Oracle의 quantity_delta_kg 컬럼과 연결된다.
        query.select(cb.sum(row.<BigDecimal>get("quantityDeltaKg")))
                .where(cb.equal(row.get("lotId"), lotId));

        // 대상 원장 행이 없으면 SUM 결과가 null이다.
        // Optional.empty()로 반환하고, 서비스에서 이 경우를 잔량 0으로 처리한다.
        return Optional.ofNullable(entityManager.createQuery(query).getSingleResult());
    }

    // R 공통 조건. 이동 기록이 참조하는 LOT을 찾고, LOT에 연결된 상품의 소속을 확인한다.
    private Predicate ownsLot(CommonAbstractCriteria query, Expression<Long> lotId,
                              Long businessId, String livestockType) {
        // ownsProduct()에 축종을 전달하고, 마지막 인자 false로 상품 활성 조건을 생략한다.
        return exists(query, Lot.class, (sub, lot) -> cb.and(
                cb.equal(lot.get("lotId"), lotId),
                ownsProduct(sub, lot.get("productId"), businessId, livestockType, false)
        ));
    }
}