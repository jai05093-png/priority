package min.boot.priority.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * 저장소 구현 클래스에서 공통으로 사용하는 Criteria API 도구다.
 * T는 이 클래스가 기본으로 조회하거나 삭제할 엔티티 타입이다.
 * 예를 들어 OrderQueriesImpl에서는 T가 Order다.
 */
public abstract class CriteriaQueries<T> {

    // 조립한 쿼리를 실행할 수 있는 JPA 쿼리 객체로 바꾼다.
    protected final EntityManager entityManager;

    // 비교, AND, 정렬, 집계 같은 쿼리 구성 요소를 만든다.
    protected final CriteriaBuilder cb;

    // 기본 조회·삭제 대상이다. 예를 들어 Order.class가 들어온다.
    private final Class<T> entityType;

    protected CriteriaQueries(EntityManager entityManager, Class<T> entityType) {
        this.entityManager = entityManager;
        this.cb = entityManager.getCriteriaBuilder();
        this.entityType = entityType;
    }

    // R 목록·상세 조회 준비. 조건과 정렬을 붙여 실행 가능한 조회 객체를 만든다.
    protected TypedQuery<T> select(BiFunction<CriteriaQuery<T>, Root<T>, Predicate> predicate, Sort... sorts) {
        // query는 조회 전체를, row는 FROM 절의 대상 엔티티를 나타낸다.
        var query = cb.createQuery(entityType);
        var row = query.from(entityType);

        // 호출하는 쪽에서 넘긴 함수에 query와 row를 전달해 WHERE 조건을 만든다.
        query.select(row).where(predicate.apply(query, row));

        // 정렬은 전달된 순서대로 적용한다. true는 오름차순, false는 내림차순이다.
        // sort.field()에는 DB 컬럼명에 대응하는 자바 엔티티 속성명을 전달한다.
        query.orderBy(java.util.Arrays.stream(sorts)
                .map(sort -> sort.ascending() ? cb.asc(row.get(sort.field())) : cb.desc(row.get(sort.field())))
                .toList());

        // 호출하는 쪽에서 getResultList()를 호출하거나 아래 first()에 넘겨 실제 조회를 실행한다.
        return entityManager.createQuery(query);
    }

    // R 상세 조회 · U/D 작업 전 조회. 결과가 있으면 첫 행을 Optional에 담는다.
    protected Optional<T> first(TypedQuery<T> query, boolean lock) {
        if (lock) {
            // U/D 등에서 작업할 대상 행에 비관적 쓰기 잠금을 요청한다.
            // 잠금 조회의 호출부는 ID로 대상을 좁힌다.
            // Oracle의 FOR UPDATE와 행 제한 구문을 함께 사용하는 문제를 피하기 위해
            // 여기서는 setMaxResults(1)을 붙이지 않는다.
            query.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        }

        // getResultList()에서 쿼리가 실행된다. Java 21의 getFirst()로 첫 원소를 꺼낸다.
        List<T> rows = query.getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.getFirst());
    }

    // D 조건부 삭제. WHERE 조건에 맞는 데이터를 삭제하고 영향을 받은 행 수를 반환한다.
    protected int delete(BiFunction<CommonAbstractCriteria, Root<T>, Predicate> predicate) {
        var query = cb.createCriteriaDelete(entityType);
        var row = query.from(entityType);
        query.where(predicate.apply(query, row));

        // 엔티티를 한 건씩 불러오지 않고 DELETE를 실행한다.
        // 호출하는 서비스의 트랜잭션 안에서 수행되며, 일치하는 행이 없으면 0을 반환한다.
        return entityManager.createQuery(query).executeUpdate();
    }

    // R 집계. C 등록 전 조건 확인이나 D 삭제 전 참조 확인에도 쓰인다.
    protected <E> long count(Class<E> type, BiFunction<CriteriaQuery<Long>, Root<E>, Predicate> predicate) {
        // E는 이번에 셀 엔티티의 타입이다. 기본 조회 대상 T와 달라도 된다.
        // 예를 들어 OrderQueriesImpl에서 OrderItem.class를 넘겨 품목 행 수를 셀 수 있다.
        var query = cb.createQuery(Long.class);
        var row = query.from(type);
        query.select(cb.count(row)).where(predicate.apply(query, row));

        // COUNT는 조건에 맞는 행이 없을 때도 결과 한 건을 반환한다. 그 값은 0이다.
        return entityManager.createQuery(query).getSingleResult();
    }

    // 공통 조건. 부모 쿼리 안에서 관련 행이 하나라도 존재하는지 확인한다.
    protected <E> Predicate exists(CommonAbstractCriteria parent, Class<E> type,
                                   BiFunction<CommonAbstractCriteria, Root<E>, Predicate> predicate) {
        // 서브쿼리는 부모 쿼리 안에 들어가는 조회다.
        var query = parent.subquery(Integer.class);
        var row = query.from(type);

        // EXISTS는 조건에 맞는 행이 있는지만 본다. select의 1은 관례적으로 넣는 값이다.
        query.select(cb.literal(1)).where(predicate.apply(query, row));

        // 조회를 바로 실행하지 않고, 부모 쿼리의 WHERE에 넣을 조건을 반환한다.
        return cb.exists(query);
    }

    // 소속 확인. 연결된 농가가 지정한 사업자 소속인지 검사하는 조건을 만든다.
    protected Predicate ownsFarm(CommonAbstractCriteria query, Expression<Long> farmId,
                                 Long businessId, boolean active) {
        // farmId에는 바깥 쿼리의 농가 ID 속성 등 JPA가 해석할 수 있는 식이 들어온다.
        // active가 true면 활성 상태 Y를 요구한다. false면 이 조건을 생략한다.
        // cb.conjunction()은 여기서 항상 참인 조건이다.
        return exists(query, min.boot.priority.farm.Farm.class, (sub, farm) -> cb.and(
                cb.equal(farm.get("farmId"), farmId), cb.equal(farm.get("businessId"), businessId),
                active ? cb.equal(farm.get("isActive"), "Y") : cb.conjunction()));
    }

    // 소속 확인. 연결된 상품의 사업자 소속을 검사하고 축종과 활성 조건을 선택적으로 붙인다.
    protected Predicate ownsProduct(CommonAbstractCriteria query, Expression<Long> productId, Long businessId,
                                    String livestockType, boolean active) {
        // livestockType에 값이 있으면 해당 축종만 허용한다. null이면 축종 조건을 생략한다.
        // active가 true일 때만 상품의 활성 상태 Y를 요구한다.
        return exists(query, min.boot.priority.product.Product.class, (sub, product) -> cb.and(
                cb.equal(product.get("productId"), productId), cb.equal(product.get("businessId"), businessId),
                livestockType == null ? cb.conjunction() : cb.equal(product.get("livestockType"), livestockType),
                active ? cb.equal(product.get("isActive"), "Y") : cb.conjunction()));
    }

    // 정렬할 엔티티 속성명과 방향을 한 쌍으로 전달한다.
    // record가 field()와 ascending() 접근 메서드를 자동으로 제공한다.
    protected record Sort(String field, boolean ascending) {
        // record의 축약 생성자다. 현재는 추가 검증 없이 전달된 값을 저장한다.
        public Sort {
        }
    }
}