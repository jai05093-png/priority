package min.boot.priority.stockmovement;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * 재고 이동 저장소에서 사용하는 조회·집계 기능을 정의한다.
 * 실제 소속 조건과 집계 방식은 StockMovementQueriesImpl에서 구현한다.
 */
public interface StockMovementQueries {

    // R 목록 조회. 지정한 사업자와 축종에 해당하는 재고 이동 기록을 가져온다.
    // 재고 이동은 lotId로 LOT과 연결되고, LOT은 productId로 상품과 연결된다.
    List<StockMovement> findAllForBusiness(Long businessId, String livestockType);

    // R 상세 조회. 이동 기록 ID, 사업자, 축종 조건을 만족하는 한 건을 찾는다.
    // 일치하는 기록이 없으면 Optional.empty()를 반환한다.
    Optional<StockMovement> findByIdForBusiness(Long movementId, Long businessId, String livestockType);

    // U 정정·D 취소 전 확인에 쓰이는 조회다.
    // 해당 movementId가 입고 또는 출고 품목에 연결돼 있는지 집계한다.
    // 반환값은 참조 여부를 판단하는 데 사용한다. 재고 수량의 단위인 kg과는 별개다.
    long countLinkedMovement(Long movementId);

    // R 집계. 지정한 LOT에 기록된 양수·음수 증감량을 더한다.
    // Optional이 비어 있을 때 어떤 값을 사용할지는 호출부에서 결정한다.
    Optional<BigDecimal> sumForLot(Long lotId);
}