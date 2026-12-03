package min.boot.priority.lot;

import java.util.List;
import java.util.Optional;

// LOT 조회와 수정·삭제 전 확인에 필요한 메서드를 선언한다.
// LotRepository가 이 인터페이스를 상속하고,
// LotQueriesImpl이 실제 Oracle 조회 조건을 구성한다.
public interface LotQueries {

    // U 수정 · D 삭제 전 소속 확인
    // LOT ID로 연결된 상품을 찾고, 그 상품의 사업자와 축종이 조건에 맞는지 확인한다.
    // 성공하면 LOT 전체 대신 연결된 상품 ID를 반환한다.
    // Service는 이 상품 ID를 이용해 상품을 먼저 잠그고, 이어 LOT를 잠근다.
    Optional<Long> findOwnedProductId(Long lotId, Long businessId, String livestockType);

    // D 삭제 전 참조 확인
    // 입고 상세, 출고 상세, 재고 원장 중 하나라도 이 LOT를 참조하는지 검사한다.
    // 조건에 맞는 LOT 행을 세므로, 참조 기록이 여러 건이어도 결과는 0 또는 1이다.
    // Service는 1이면 삭제를 거부한다. 0이면 앞서 잠근 LOT에 참조가 없다는 뜻이다.
    long countReferencedLot(Long lotId);

    // R 목록 조회
    // 연결된 상품의 사업자와 축종을 기준으로 LOT를 조회한다.
    // LOT ID 오름차순으로 반환하며, 해당하는 LOT가 없으면 빈 리스트를 반환한다.
    // 차단 여부나 유통기한으로 제외하지 않으므로 기존 LOT도 확인할 수 있다.
    List<Lot> findAllForBusiness(Long businessId, String livestockType);

    // R 상세 조회
    // LOT ID가 일치하고, 연결된 상품의 사업자와 축종도 조건에 맞아야 한다.
    // 찾을 수 없으면 Optional.empty()를 반환하고, Service가 이를 HTTP 404로 처리한다.
    Optional<Lot> findByIdForBusiness(Long lotId, Long businessId, String livestockType);
}