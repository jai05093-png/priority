package min.boot.priority.order;

import java.util.List;
import java.util.Optional;

/**
 * 주문 저장소에 추가할 조회 기능의 이름, 입력값, 반환값을 정의한다.
 * 어떤 조건으로 DB를 조회하는지는 OrderQueriesImpl에서 확인할 수 있다.
 */
public interface OrderQueries {

    // R 목록 조회. 지정한 사업자 범위에서 주문 목록을 가져온다.
    // 주문 한 건은 Order 엔티티로 반환되며, 서비스에서 OrderResponse로 변환할 수 있다.
    List<Order> findAllForBusiness(Long businessId);

    // R 상세 조회. 주문 기본키와 사업자 범위를 함께 확인해 주문 한 건을 찾는다.
    // 주문이 없거나 해당 사업자의 조회 범위 밖이면 Optional.empty()로 표현한다.
    Optional<Order> findByIdForBusiness(Long id, Long businessId);

    // U·D 사전 조회. 수정하거나 삭제할 주문을 사업자 범위 안에서 잠금 조회하기 위한 메서드다.
    // 잠금은 트랜잭션에서 같은 주문을 동시에 변경하는 작업을 조정하는 데 쓰인다.
    Optional<Order> findByIdForUpdate(Long orderId, Long businessId);

    // D 사전 확인. 해당 주문에 연결된 주문 품목(order_items)의 행 수를 센다.
    // 반환값은 품목 행의 개수이며, 주문한 사료의 kg 합계와는 별개의 값이다.
    long countItems(Long orderId);

    // C 사전 확인. 주문을 등록할 농가가 해당 사업자 소속이며 활성 상태인지 확인한다.
    // 0이면 두 조건을 모두 만족하는 농가가 없다는 뜻이다.
    long countActiveFarm(Long farmId, Long businessId);
}