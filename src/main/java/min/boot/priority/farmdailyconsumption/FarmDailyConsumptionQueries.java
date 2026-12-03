package min.boot.priority.farmdailyconsumption;

import java.util.List;
import java.util.Optional;

// 일별 소비 기록에 필요한 조회·수정용 조회·삭제 메서드를 선언한다.
// 실제 DB 조건은 FarmDailyConsumptionQueriesImpl에서 구성한다.
// Service는 FarmDailyConsumptionRepository를 통해 이 메서드들을 호출한다.
public interface FarmDailyConsumptionQueries {

    // R 목록 조회
    // 소비 기록은 농가와 상품을 각각 참조한다.
    // 두 대상이 모두 businessId에 해당하는 사업자 소속인 기록을 반환한다.
    // 소비일 최신순으로 정렬하고, 같은 날짜는 소비 기록 ID 오름차순으로 정렬한다.
    // 결과가 없으면 빈 리스트를 반환한다.
    List<FarmDailyConsumption> findAllForBusiness(Long businessId);

    // R 상세 조회
    // id는 농가 ID나 상품 ID가 아닌 소비 기록의 기본키다.
    // 기록이 없거나 농가·상품 중 하나라도 다른 사업자 소속이면 Optional.empty()를 반환한다.
    // 이 결과를 받아 HTTP 404로 처리하는 곳은 Service다.
    Optional<FarmDailyConsumption> findByIdForBusiness(Long id, Long businessId);

    // U 수정 대상 조회
    // 사업자 소속을 확인하고, 연결된 농가와 상품이 모두 활성인 경우에만 기록을 찾는다.
    // 수정할 소비 기록 행을 잠가 같은 기록의 동시 수정 요청을 순서대로 처리한다.
    // 실제 필드 변경은 Service에서 엔티티의 update()를 호출할 때 일어난다.
    Optional<FarmDailyConsumption> findActiveByIdForUpdate(Long id, Long businessId);

    // D 삭제
    // 소비 기록 ID와 두 연결의 사업자 소속을 한 번의 DB 삭제 작업에서 검사한다.
    // 반환값은 삭제된 행 수다. 성공하면 1, 조건에 맞는 기록이 없으면 0이다.
    // 소비량 0kg을 저장하는 것과는 다르다. 행을 삭제하면 해당 날짜의 소비량은 미기록 상태가 된다.
    int deleteForBusiness(Long id, Long businessId);
}