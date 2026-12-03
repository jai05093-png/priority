package min.boot.priority.farmdailyconsumption;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

// FarmDailyConsumption 엔티티를 관리하는 Repository다.
// JpaRepository<FarmDailyConsumption, Long>에서 FarmDailyConsumption은 관리할 엔티티,
// Long은 그 엔티티의 기본키인 consumptionId의 Java 타입이다.
//
// 기본 저장 기능은 JpaRepository에서 상속한다.
// 사업자별 조회, 수정용 잠금 조회, 조건부 삭제는 FarmDailyConsumptionQueries에서 상속한다.
// Spring Data JPA가 두 기능을 하나의 Repository 객체로 연결해 Service에 제공한다.
public interface FarmDailyConsumptionRepository
        extends JpaRepository<FarmDailyConsumption, Long>, FarmDailyConsumptionQueries {

    // C 등록: Service가 JpaRepository의 saveAndFlush()로 새 기록을 저장한다.
    // R 조회: 사업자별 목록과 상세 조회는 FarmDailyConsumptionQueriesImpl이 처리한다.
    // U 수정: QueriesImpl이 대상 행을 잠그고, Service가 엔티티의 update()를 호출한다.
    // D 삭제: QueriesImpl이 소비 기록 ID와 사업자 소속을 조건으로 해당 행을 삭제한다.
}