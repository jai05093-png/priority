package min.boot.priority.order;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 주문 정보에 접근하는 저장소다.
 *
 * JpaRepository<Order, Long>에서 Order는 관리할 JPA 엔티티이고,
 * Long은 Order의 @Id 필드인 orderId의 타입이다.
 *
 * C 등록과 D 삭제에 쓰는 save(), delete() 같은 기본 메서드는
 * JpaRepository에서 상속받는다.
 *
 * R 사업자별 목록·상세 조회, U·D 작업 전 잠금 조회,
 * C 등록 전 활성 농가 확인, D 삭제 전 품목 수 확인은 OrderQueries에서 상속받는다.
 * 이 메서드들의 조회 조건은 OrderQueriesImpl에 구현되어 있다.
 */
public interface OrderRepository extends JpaRepository<Order, Long>, OrderQueries {
    // 상속받은 메서드를 사용할 수 있으므로 여기서 다시 선언할 필요가 없다.
}