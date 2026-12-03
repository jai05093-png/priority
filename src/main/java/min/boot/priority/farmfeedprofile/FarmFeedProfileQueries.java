package min.boot.priority.farmfeedprofile;

import java.util.List;
import java.util.Optional;

// 보유량 관리에 필요한 데이터 접근 메서드를 선언한다.
// FarmFeedProfileRepository가 이 인터페이스를 상속한다.
// 실제 Oracle 조회·잠금·삭제 조건은 FarmFeedProfileQueriesImpl에서 구현한다.
public interface FarmFeedProfileQueries {

    // R 목록 조회
    // 연결된 농가와 상품이 모두 businessId에 해당하는 사업자 소속인 기록을 조회한다.
    // profileId 오름차순으로 반환하고, 해당하는 기록이 없으면 빈 리스트를 반환한다.
    // 농가나 상품이 비활성이어도 기존 보유량은 조회할 수 있다.
    List<FarmFeedProfile> findAllForBusiness(Long businessId);

    // R 상세 조회
    // id는 농가 ID나 상품 ID와 구분되는 보유량 기록의 기본키(profileId)다.
    // 기록이 없거나 두 연결 중 하나라도 다른 사업자 소속이면 Optional.empty()를 반환한다.
    // 빈 결과를 HTTP 404로 바꾸는 곳은 Service다.
    Optional<FarmFeedProfile> findByIdForBusiness(Long id, Long businessId);

    // U 수정 대상 조회
    // 현재 사업자 소속이면서 농가와 상품이 모두 활성인 경우에만 기록을 찾는다.
    // 조회한 보유량 행을 잠가 동시 수정 요청이 같은 행의 값을 동시에 바꾸지 않게 한다.
    // Service는 잠금을 얻은 뒤 기존 값을 읽어, PATCH에서 생략된 필드를 유지한다.
    Optional<FarmFeedProfile> findActiveByIdForUpdate(Long id, Long businessId);

    // D 삭제
    // 보유량 기록 ID와 농가·상품의 사업자 소속을 한 번의 DB 삭제 작업에서 검사한다.
    // 반환값은 실제 삭제된 행의 수다. 한 건을 삭제하면 1, 대상이 없으면 0이다.
    // 보유량 기록을 지우면 해당 농가·상품은 잔량 미보고 상태가 된다.
    int deleteForBusiness(Long id, Long businessId);

    // C 등록 전 확인
    // 지정한 사업자가 활성 상태이며, 지정한 농가와 상품도 그 사업자 소속이고 활성인지 확인한다.
    // 모든 조건을 만족하면 1, 하나라도 만족하지 않으면 0을 반환한다.
    // 이미 저장된 보유량 행의 수를 세는 메서드가 아니다.
    long countActivePair(Long farmId, Long productId, Long businessId);
}