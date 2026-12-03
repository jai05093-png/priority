package min.boot.priority.farmfeedprofile;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.Predicate;
import min.boot.priority.persistence.CriteriaQueries;
import min.boot.priority.persistence.BusinessOwnership;
import java.util.List;
import java.util.Optional;

// FarmFeedProfileQueries에 선언된 기능을 구현한다.
// 부모 클래스 CriteriaQueries의 조회·건수 확인·삭제 메서드에
// 보유량 기능에서 필요한 조건을 전달한다.
class FarmFeedProfileQueriesImpl extends CriteriaQueries<FarmFeedProfile>
        implements FarmFeedProfileQueries {

    FarmFeedProfileQueriesImpl(EntityManager entityManager) {
        // EntityManager는 JPA 조회와 삭제를 실행하는 객체다.
        // FarmFeedProfile.class는 select()와 delete()가 기본으로 다룰 엔티티 타입이다.
        super(entityManager, FarmFeedProfile.class);
    }

    // R 목록 조회
    @Override
    public List<FarmFeedProfile> findAllForBusiness(Long businessId) {
        // q는 조회 조건을 붙일 쿼리 객체다. row는 조회 기준인 보유량 엔티티를 가리킨다.
        // ownsPair()는 연결된 농가와 상품의 사업자 소속을 모두 확인한다.
        // ownsPair()의 false는 활성 여부를 검사하지 않는다는 뜻이다.
        // Sort()의 true는 profileId 오름차순으로 정렬한다는 뜻이다.
        return select((q, row) -> ownsPair(q, row, businessId, false),
                new Sort("profileId", true)).getResultList();
    }

    // R 상세 조회
    @Override
    public Optional<FarmFeedProfile> findByIdForBusiness(Long id, Long businessId) {
        // 보유량 기록 ID가 일치하고, 연결된 농가와 상품이 모두 현재 사업자 소속이어야 한다.
        // first()의 마지막 false는 쓰기 잠금을 걸지 않는 일반 조회라는 뜻이다.
        // 조건에 맞는 기록이 없으면 Optional.empty()를 반환한다.
        return first(select((q, row) -> cb.and(
                cb.equal(row.get("profileId"), id),
                ownsPair(q, row, businessId, false))), false);
    }

    // U 수정 대상 조회
    @Override
    public Optional<FarmFeedProfile> findActiveByIdForUpdate(Long id, Long businessId) {
        // ownsPair()의 true는 사업자 소속에 더해 농가·상품의 활성 여부도 확인한다는 뜻이다.
        // first()의 마지막 true는 조회한 보유량 행에 쓰기 잠금을 건다는 뜻이다.
        // Service는 잠금을 얻은 뒤 읽은 값으로 수정 요청에서 생략된 필드를 유지한다.
        return first(select((q, row) -> cb.and(cb.equal(row.get("profileId"), id),
                ownsPair(q, row, businessId, true))), true);
    }

    // D 삭제
    @Override
    public int deleteForBusiness(Long id, Long businessId) {
        // Criteria Delete에서 보유량 ID와 사업자 소속을 같은 삭제 문의 조건으로 적용한다.
        // 비활성 농가나 상품에 연결된 기록도 소속이 일치하면 삭제할 수 있다.
        // 반환값은 삭제한 행의 수다. 조건에 맞는 행이 없으면 0이다.
        return delete((q, row) -> cb.and(
                cb.equal(row.get("profileId"), id),
                ownsPair(q, row, businessId, false)));
    }

    // C 등록 전 확인
    // 보유량 등록과 일별 소비량 등록에서 공통으로 사용한다.
    @Override
    public long countActivePair(Long farmId, Long productId, Long businessId) {
        // count()의 대상은 보유량 테이블이 아닌 BusinessOwnership 엔티티다.
        // 사업자 ID가 일치하고 활성인 사업자 중, 요청한 농가와 상품도
        // 해당 사업자 소속이며 활성인 경우에만 그 사업자 행을 센다.
        // cb.literal()은 요청에서 받은 ID를 Criteria 조건에서 비교할 값으로 만든다.
        // ownsProduct()에 전달하는 null은 축종 조건을 추가하지 않는다는 뜻이다.
        return count(BusinessOwnership.class, (q, row) -> cb.and(
                cb.equal(row.get("businessId"), businessId),
                cb.equal(row.get("isActive"), "Y"),
                ownsFarm(q, cb.literal(farmId), businessId, true),
                ownsProduct(q, cb.literal(productId), businessId, null, true)));
    }

    // 조회·수정용 조회·삭제에 공통으로 적용할 농가와 상품의 소속 조건을 만든다.
    // Predicate는 DB에 전달할 조건이다. 여기서는 두 조건을 AND로 묶는다.
    private Predicate ownsPair(CommonAbstractCriteria query, jakarta.persistence.criteria.Root<FarmFeedProfile> row,
                               Long businessId, boolean active) {
        // row.get()에는 Oracle 컬럼명 대신 엔티티의 Java 필드명인 farmId와 productId를 넣는다.
        // active가 false여도 사업자 소속은 확인한다. true일 때는 활성 상태도 확인한다.
        return cb.and(ownsFarm(query, row.get("farmId"), businessId, active),
                ownsProduct(query, row.get("productId"), businessId, null, active));
    }
}