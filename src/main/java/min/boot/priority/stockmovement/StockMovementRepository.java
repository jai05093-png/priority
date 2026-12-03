package min.boot.priority.stockmovement;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * 재고 증감 기록을 저장하고 조회하는 저장소다.
 * JpaRepository<StockMovement, Long>의 Long은 기본키 movementId의 타입이다.
 *
 * C 등록, U 정정, D 취소에서 새 원장 행을 추가할 때는 기본 저장 기능을 사용한다.
 * R 사업자별 조회, 입출고 참조 확인, LOT별 증감량 합계는 StockMovementQueries에서 가져온다.
 */
public interface StockMovementRepository
        extends JpaRepository<StockMovement, Long>, StockMovementQueries {

    // C·U·D 재시도 확인. 요청의 중복 처리 방지 키로 기존 원장 기록을 조회한다.
    // Spring Data JPA는 By 뒤의 IdempotencyKey를 엔티티 속성 idempotencyKey로 해석한다.
    // 이 속성은 Oracle의 idempotency_key 컬럼과 연결된다.
    // 일치하는 기록이 없으면 Optional.empty()를 반환한다.
    Optional<StockMovement> findByIdempotencyKey(String idempotencyKey);
}