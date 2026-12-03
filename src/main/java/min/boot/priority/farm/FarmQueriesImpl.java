package min.boot.priority.farm;

import jakarta.persistence.EntityManager;
import min.boot.priority.persistence.CriteriaQueries;
import min.boot.priority.persistence.BusinessOwnership;

// FarmQueries를 실제로 구현하는 클래스다.
// Spring Data JPA는 FarmRepository에 선언된 FarmQueries를 기준으로
// 같은 패키지의 FarmQueriesImpl을 찾아 Repository에 연결한다.
class FarmQueriesImpl extends CriteriaQueries<Farm> implements FarmQueries {

    // EntityManager는 JPA에서 엔티티를 관리하고 조회를 실행할 때 사용하는 객체다.
    // super(...)는 부모 클래스 CriteriaQueries의 생성자를 호출한다.
    // Farm.class는 이 구현의 기본 대상이 Farm 엔티티임을 부모 클래스에 알려준다.
    FarmQueriesImpl(EntityManager entityManager) {
        super(entityManager, Farm.class);
    }

    // C 등록 전 확인
    // 농가를 등록하기 전에, 입력받은 사업자 ID가 활성 상태인지 확인한다.
    // @Override는 FarmQueries에 선언된 메서드를 여기서 구현한다는 것을 알려준다.
    @Override
    public long countActiveBusiness(Long businessId) {
        // 이번에 셀 대상은 Farm이 아니라 businesses 테이블에 매핑된 BusinessOwnership이다.
        // 부모 클래스의 count()에 엔티티 타입과 조회 조건을 전달하면
        // JPA가 조건에 맞는 행의 수를 Oracle에서 계산한다.
        return count(BusinessOwnership.class, (q, row) -> cb.and(
                // q는 조회 조건을 만드는 데 사용할 수 있는 쿼리 객체다.
                // row는 이번 조회의 기준인 BusinessOwnership을 가리킨다.
                // cb는 부모 클래스에서 제공하는 CriteriaBuilder다.
                // cb.and()는 아래 두 조건을 모두 만족해야 한다는 뜻이다.
                cb.equal(row.get("businessId"), businessId),
                cb.equal(row.get("isActive"), "Y")));
    }
}