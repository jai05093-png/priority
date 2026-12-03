package min.boot.priority.orderitem;

import java.util.List;
import java.util.Optional;

/**
 * 주문 품목 저장소에 추가할 조회 기능을 정의한다.
 * 주문별 품목 조회, 등록 전 상품 확인, 삭제 전 출고 품목 확인에 사용한다.
 */
public interface OrderItemQueries {

    // R 목록 조회. 지정한 사업자 범위에서 특정 주문에 속한 품목들을 가져온다.
    // orderId는 16번 orders의 기본키다.
    List<OrderItem> findAllForOrder(Long orderId, Long businessId);

    // R 상세 조회 · U/D 대상 확인. 지정한 주문 아래에서 품목 한 건을 찾는다.
    // orderId는 주문의 기본키이고, orderItemId는 그 안에서 찾을 품목 행의 기본키다.
    // 조건을 만족하는 품목이 없으면 Optional.empty()로 표현한다.
    Optional<OrderItem> findByIdForOrder(Long orderId, Long orderItemId, Long businessId);

    // D 사전 확인. 이 주문 품목을 참조하는 19번 shipment_items의 행 수를 센다.
    // 결과는 연결된 출고 품목의 건수다.
    long countShipmentItems(Long orderItemId);

    // C 사전 확인. 주문할 상품이 해당 사업자의 활성 상품인지 확인하는 데 사용한다.
    // 결과가 0이면 조회 조건을 충족하는 상품이 없다는 뜻이다.
    long countActiveProduct(Long productId, Long businessId);
}