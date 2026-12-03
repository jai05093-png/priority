package min.boot.priority.lot;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

// JpaRepository<Lot, Long>에서 Lot은 관리할 엔티티이고,
// Long은 Lot의 기본키인 lotId의 Java 타입이다.
//
// 저장과 삭제는 JpaRepository에서 상속한다.
// 사업자별 조회와 삭제 전 참조 확인은 LotQueriesImpl이 구현한다.
// LotService는 이 기능들을 LotRepository를 통해 호출한다.
public interface LotRepository extends JpaRepository<Lot, Long>, LotQueries {

    // U 수정 · D 삭제 전 잠금 조회
    // Spring Data JPA가 By 뒤의 LotIdAndProductId를 해석해
    // LOT ID와 상품 ID가 모두 일치하는 행을 찾는다.
    //
    // @Lock의 PESSIMISTIC_WRITE는 찾은 행에 쓰기 잠금을 건다.
    // Service가 같은 트랜잭션 안에서 이 LOT를 검사하고 처리하는 동안,
    // 같은 행을 변경하려는 다른 작업은 잠금이 풀릴 때까지 대기할 수 있다.
    // 두 조건에 맞는 행이 없으면 Optional.empty()를 반환한다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Lot> findForUpdateByLotIdAndProductId(Long lotId, Long productId);
}