package min.boot.priority.farmfeedprofile;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

// FarmFeedProfile은 이 Repository가 관리하는 엔티티다.
// Long은 엔티티의 기본키 profileId의 Java 타입이다.
//
// JpaRepository는 saveAndFlush() 같은 기본 저장 기능을 제공한다.
// FarmFeedProfileQueries는 사업자별 조회와 조건부 삭제 등 별도 기능을 선언한다.
// Spring Data JPA가 두 기능을 하나의 Repository 객체로 연결해 Service에 제공한다.
public interface FarmFeedProfileRepository
        extends JpaRepository<FarmFeedProfile, Long>, FarmFeedProfileQueries {

    // C 등록: countActivePair()로 등록 조건을 확인하고 saveAndFlush()로 저장한다.
    // R 조회: 목록과 상세 조회에서 농가와 상품의 사업자 소속을 확인한다.
    // U 수정: 수정 대상 행을 잠가 읽고, Service가 엔티티의 update()를 호출한다.
    // D 삭제: deleteForBusiness()가 기록 ID와 사업자 조건을 함께 적용해 삭제한다.
}