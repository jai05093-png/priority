package min.boot.priority.lot;

import jakarta.persistence.EntityManager;
import min.boot.priority.persistence.CriteriaQueries;
import min.boot.priority.persistence.ReceiptReference;
import min.boot.priority.shipmentitem.ShipmentItem;
import min.boot.priority.stockmovement.StockMovement;
import java.util.List;
import java.util.Optional;

// LotQueries에 선언된 메서드를 실제로 구현한다.
// 부모 클래스 CriteriaQueries에서 목록 조회, 건수 계산, 존재 확인 기능을 물려받는다.
class LotQueriesImpl extends CriteriaQueries<Lot> implements LotQueries {

    LotQueriesImpl(EntityManager entityManager) {
        // EntityManager는 Criteria로 구성한 조회를 실행한다.
        // Lot.class는 부모 클래스의 기본 조회 대상이 Lot 엔티티임을 지정한다.
        super(entityManager, Lot.class);
    }

    // U 수정 · D 삭제 전 소속 확인
    @Override
    public Optional<Long> findOwnedProductId(Long lotId, Long businessId, String livestockType) {
        // 조회 결과가 Lot 객체가 아닌 상품 ID 하나이므로 결과 타입을 Long으로 지정한다.
        var query = cb.createQuery(Long.class);

        // from(Lot.class)는 조회의 출발점이 Lot 엔티티임을 나타낸다.
        // Lot의 @Table 매핑을 통해 Oracle의 lots 테이블을 사용한다.
        var lot = query.from(Lot.class);

        // 상품 ID만 선택한다. 아래 두 조건을 모두 만족해야 결과가 나온다.
        // 1. LOT의 기본키가 요청받은 lotId와 일치한다.
        // 2. 연결 상품이 현재 사업자 소속이고 요청한 축종에 해당한다.
        // ownsProduct()의 false는 상품의 활성 상태를 추가 검사하지 않는다는 뜻이다.
        query.select(lot.get("productId")).where(
                cb.equal(lot.get("lotId"), lotId),
                ownsProduct(query, lot.get("productId"), businessId, livestockType, false));

        // 기본키 조건으로 조회하므로 결과는 최대 한 건이다.
        // 상품 ID가 있으면 Optional에 담고, 없으면 Optional.empty()를 반환한다.
        // 이 조회에서는 잠금을 걸지 않는다. Service가 받은 상품 ID로 다음 잠금 조회를 수행한다.
        return entityManager.createQuery(query).getResultList().stream().findFirst();
    }

    // D 삭제 전 참조 확인
    @Override
    public long countReferencedLot(Long lotId) {
        // count()가 세는 대상은 참조 행들이 아니라 Lot 행이다.
        // 지정한 LOT이면서 입고·출고·원장 중 하나라도 참조하는 경우에만 센다.
        // 따라서 참조 기록이 여러 건이어도 이 메서드의 결과는 최대 1이다.
        return count(Lot.class, (q, lot) -> cb.and(
                cb.equal(lot.get("lotId"), lotId),
                cb.or(
                        // 입고 상세에 이 LOT를 사용한 기록이 있는가?
                        exists(q, ReceiptReference.class,
                                (sub, row) -> cb.equal(row.get("lotId"), lot.get("lotId"))),

                        // 출고 상세에 이 LOT를 사용한 기록이 있는가?
                        exists(q, ShipmentItem.class,
                                (sub, row) -> cb.equal(row.get("lotId"), lot.get("lotId"))),

                        // 재고 원장에 이 LOT의 재고 증감 기록이 있는가?
                        exists(q, StockMovement.class,
                                (sub, row) -> cb.equal(row.get("lotId"), lot.get("lotId")))
                )));
    }

    // R 목록 조회
    @Override
    public List<Lot> findAllForBusiness(Long businessId, String livestockType) {
        // 연결된 상품의 사업자와 축종을 기준으로 LOT 목록을 조회한다.
        // 품질 상태나 유통기한으로 걸러내지 않아 차단·만료 LOT도 관리 화면에서 볼 수 있다.
        // Sort의 true는 오름차순이므로 LOT ID가 작은 것부터 반환한다.
        return select((q, row) -> ownsProduct(
                        q, row.get("productId"), businessId, livestockType, false),
                new Sort("lotId", true)).getResultList();
    }

    // R 상세 조회
    @Override
    public Optional<Lot> findByIdForBusiness(Long lotId, Long businessId, String livestockType) {
        // LOT ID와 연결 상품의 사업자·축종 조건을 모두 적용한다.
        // first()의 마지막 false는 결과를 읽을 때 쓰기 잠금을 걸지 않는다는 뜻이다.
        // 결과가 비어 있으면 Service가 HTTP 404로 처리한다.
        return first(select((q, row) -> cb.and(
                cb.equal(row.get("lotId"), lotId),
                ownsProduct(q, row.get("productId"), businessId, livestockType, false))), false);
    }
}