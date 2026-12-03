package min.boot.priority.orderitem;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 주문 품목의 저장·조회·삭제에 사용하는 저장소다.
 *
 * JpaRepository<OrderItem, Long>의 첫 번째 타입은 관리할 엔티티이고,
 * 두 번째 타입은 그 엔티티의 기본키인 orderItemId의 타입이다.
 *
 * C 등록과 D 삭제에서 사용하는 save(), delete()는 JpaRepository에서 제공한다.
 *
 * R 주문별 목록·상세 조회, U·D 작업 대상 조회,
 * C 등록 전 활성 상품 확인, D 삭제 전 출고 품목 확인은 OrderItemQueries에 선언되어 있다.
 * 해당 조회 조건은 OrderItemQueriesImpl에서 구현한다.
 */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long>, OrderItemQueries {
}