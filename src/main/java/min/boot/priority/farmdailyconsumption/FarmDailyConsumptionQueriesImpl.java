package min.boot.priority.farmdailyconsumption;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.Predicate;
import min.boot.priority.persistence.CriteriaQueries;
import java.util.List;
import java.util.Optional;

// FarmDailyConsumptionQueries에 선언된 메서드를 실제로 구현한다.
// CriteriaQueries에서 조회·잠금·삭제에 필요한 공통 메서드를 물려받는다.
class FarmDailyConsumptionQueriesImpl extends CriteriaQueries<FarmDailyConsumption>
        implements FarmDailyConsumptionQueries {

    FarmDailyConsumptionQueriesImpl(EntityManager entityManager) {
        // EntityManager로 JPA 조회를 실행한다.
        // FarmDailyConsumption.class는 이 구현이 기본으로 다룰 엔티티 타입이다.
        super(entityManager, FarmDailyConsumption.class);
    }

    // R 목록 조회
    @Override
    public List<FarmDailyConsumption> findAllForBusiness(Long businessId) {
        // select()는 조회할 엔티티, 조건, 정렬을 지정한다.
        // 람다의 q는 조건을 붙일 조회 객체이며, row는 조회 기준인 소비 기록 엔티티를 가리킨다.
        // ownsPair()의 false는 활성 상태를 검사하지 않는다는 뜻이다. 사업자 소속은 항상 검사한다.
        // 소비일은 최신순(false), 같은 날짜의 기록 ID는 오름차순(true)으로 정렬한다.
        return select((q, row) -> ownsPair(q, row, businessId, false),
                new Sort("usageDate", false),
                new Sort("consumptionId", true))
                .getResultList();
    }

    // R 상세 조회
    @Override
    public Optional<FarmDailyConsumption> findByIdForBusiness(Long id, Long businessId) {
        // cb.and()는 소비 기록 ID 일치와 농가·상품의 사업자 소속 조건을 모두 만족해야 한다는 뜻이다.
        // first()의 마지막 false는 쓰기 잠금을 걸지 않고 조회한다는 의미다.
        // 해당 범위에서 기록을 찾지 못하면 Optional.empty()를 반환한다.
        return first(select((q, row) -> cb.and(
                cb.equal(row.get("consumptionId"), id),
                ownsPair(q, row, businessId, false))), false);
    }

    // U 수정 대상 조회
    @Override
    public Optional<FarmDailyConsumption> findActiveByIdForUpdate(Long id, Long businessId) {
        // ownsPair()의 true는 소속뿐 아니라 농가와 상품이 모두 활성인지도 확인한다.
        // first()의 마지막 true는 수정 대상인 소비 기록 행에 쓰기 잠금을 건다는 뜻이다.
        // Service는 잠금을 얻은 뒤 읽은 값으로 요청에서 생략한 필드를 유지한다.
        return first(select((q, row) -> cb.and(
                cb.equal(row.get("consumptionId"), id),
                ownsPair(q, row, businessId, true))), true);
    }

    // D 삭제
    @Override
    public int deleteForBusiness(Long id, Long businessId) {
        // 소비 기록 ID와 사업자 소속을 삭제 조건에 함께 넣는다.
        // 결과는 삭제된 행 수다. 조건에 맞는 기록이 없으면 0이다.
        // 연결된 농가나 상품이 비활성이어도 같은 사업자 소속이면 삭제 대상이 될 수 있다.
        return delete((q, row) -> cb.and(
                cb.equal(row.get("consumptionId"), id),
                ownsPair(q, row, businessId, false)));
    }

    // 네 메서드가 공통으로 사용하는 사업자 소속 조건을 만든다.
    // Predicate는 여기서 DB 쿼리에 붙일 조건을 나타낸다.
    private Predicate ownsPair(CommonAbstractCriteria query,
                               jakarta.persistence.criteria.Root<FarmDailyConsumption> row,
                               Long businessId, boolean active) {
        // farmId와 productId는 엔티티의 Java 필드명이다.
        // Oracle의 farm_id와 product_id는 엔티티의 @Column으로 연결된다.
        // ownsProduct()의 null은 이 조회에서 축종 조건을 적용하지 않는다는 의미다.
        return cb.and(
                ownsFarm(query, row.get("farmId"), businessId, active),
                ownsProduct(query, row.get("productId"), businessId, null, active));
    }
}