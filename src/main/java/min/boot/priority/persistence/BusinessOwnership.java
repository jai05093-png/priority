package min.boot.priority.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * 사업자 확인에 필요한 두 컬럼을 매핑한다.
 * CriteriaQueries를 사용하는 클래스에서 사업자 ID와 활성 상태를 조건으로 조회할 수 있다.
 */
@Entity
@Immutable // Hibernate는 이 엔티티의 필드 변경을 감지해 UPDATE를 생성하는 작업을 생략한다.
@Table(name = "businesses")
public class BusinessOwnership {

    // businesses 테이블의 기본키다.
    // Criteria API에서는 row.get("businessId")로 이 자바 필드를 가리킨다.
    @Id
    @Column(name = "business_id")
    private Long businessId;

    // 사업자의 활성 상태다. 활성 사업자 확인 쿼리에서 "Y"인 행을 찾는다.
    @Column(name = "is_active")
    private String isActive;

    // JPA가 조회 결과를 엔티티 객체로 만들 때 사용할 수 있는 기본 생성자다.
    protected BusinessOwnership() {
    }
}