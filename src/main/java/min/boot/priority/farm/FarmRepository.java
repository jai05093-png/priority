package min.boot.priority.farm;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

// Spring Data JPA가 이 인터페이스의 구현 객체를 만들어 FarmService에 제공한다.
// JpaRepository에서는 save() 같은 기본 기능을 물려받고,
// FarmQueries에서는 등록 전 사업자 활성 여부를 확인하는 기능을 물려받는다.
public interface FarmRepository extends JpaRepository<Farm, Long>, FarmQueries {

    // U 수정 · D 비활성화에 사용할 농가 조회
    // farmId와 businessId가 모두 일치하는 농가 한 건을 조회하며,
    // @Lock으로 해당 행에 쓰기 잠금을 건다.
    // 같은 농가에 대한 수정 요청이 동시에 들어오면 다른 수정은 잠금이 풀릴 때까지 기다린다.
    // 이 조회는 FarmService의 트랜잭션 안에서 호출되고, 트랜잭션이 끝나면 잠금이 풀린다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Farm> findForUpdateByFarmIdAndBusinessId(Long farmId, Long businessId);

    // R 목록 조회
    // ByBusinessId는 해당 사업자의 농가만 조회하라는 조건이다.
    // OrderByFarmIdAsc는 농가 ID가 작은 것부터 정렬하라는 의미다.
    // 이 메서드에는 활성 상태 조건이 없으므로 비활성 농가도 목록에 포함된다.
    // 조회 결과가 없으면 빈 리스트를 반환한다.
    List<Farm> findAllByBusinessIdOrderByFarmIdAsc(Long businessId);

    // R 상세 조회
    // 농가 ID뿐 아니라 사업자 ID까지 확인해 다른 사업자의 농가가 조회되지 않게 한다.
    // Optional<Farm>은 결과가 있을 수도, 없을 수도 있다는 뜻이다.
    // 결과가 없으면 FarmService가 HTTP 404로 처리한다.
    Optional<Farm> findByFarmIdAndBusinessId(Long farmId, Long businessId);
}