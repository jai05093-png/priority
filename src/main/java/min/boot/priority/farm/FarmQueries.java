package min.boot.priority.farm;

// 농가 등록 전에 필요한 사업자 확인 메서드를 선언한다.
// FarmRepository가 이 인터페이스를 상속하므로 FarmService는
// FarmRepository를 통해 countActiveBusiness()를 호출할 수 있다.
public interface FarmQueries {

    // C 등록 전 확인
    // businessId는 등록할 농가가 소속될 사업자의 ID다. 농가 ID와 구분한다.
    // FarmQueriesImpl이 Oracle의 businesses 테이블에서
    // 이 ID와 일치하고 활성 상태(is_active = 'Y')인 행의 수를 반환한다.
    // business_id는 기본키이므로 결과는 1(활성 사업자 있음) 또는 0(없거나 비활성)이다.
    long countActiveBusiness(Long businessId);
}