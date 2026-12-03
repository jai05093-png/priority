package min.boot.priority.farmfeedprofile;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// Oracle의 farm_feed_profiles 테이블에 매핑되는 JPA 엔티티다.
// 객체 하나는 특정 농가가 특정 사료에 대해 보고한 보유량 기록 한 건을 나타낸다.
@Entity
@Table(name = "farm_feed_profiles")
public class FarmFeedProfile {

    // 보유량 기록 한 건을 식별하는 기본키다.
    // 새 행을 INSERT할 때 Oracle이 profile_id를 발급한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "profile_id")
    private Long profileId;

    // 보유량을 보고한 농가의 ID다. farms 테이블의 farm_id를 참조한다.
    // 이 엔티티에서는 Farm 객체 전체 대신 농가 ID를 저장한다.
    @Column(name = "farm_id", nullable = false)
    private Long farmId;

    // 어느 사료의 보유량인지 나타내는 상품 ID다.
    // 같은 농가라도 볏짚과 옥수수 사일리지의 보유량은 각각 기록한다.
    // 같은 농가·상품 조합의 중복은 Oracle의 유일 제약조건이 막는다.
    @Column(name = "product_id", nullable = false)
    private Long productId;

    // 농가가 보고한 보유량이다. 단위는 kg이다.
    // BigDecimal로 소수 수량을 다루며, precision=12는 전체 자릿수,
    // scale=2는 그중 소수 자릿수를 뜻한다.
    // 0kg은 잔량이 없다고 보고한 값이다. 행이 없으면 보유량이 미보고된 상태다.
    @Column(name = "reported_stock_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal reportedStockKg;

    // 이 보유량이 보고된 날짜와 시각이다.
    // 추천 화면에서는 이 시각을 기준으로 보고값이 얼마나 오래됐는지 확인한다.
    @Column(name = "reported_at", nullable = false)
    private LocalDateTime reportedAt;

    // 보유량 데이터의 출처다.
    // REPORTED는 보고된 값, SIMULATED는 시연이나 모의 계산용 값이다.
    // 허용된 출처인지 검사하는 곳은 Service다.
    @Column(name = "data_source", nullable = false, length = 20)
    private String dataSource;

    // JPA가 DB에서 읽은 행으로 객체를 만들 때 사용하는 기본 생성자다.
    protected FarmFeedProfile() {
    }

    // C 등록
    // Service에서 검증한 등록 요청으로 새 엔티티를 만든다.
    // 요청 DTO의 snake_case 값을 읽어 엔티티의 camelCase 필드에 넣는다.
    FarmFeedProfile(FarmFeedProfileRequest request) {
        this.farmId = request.farm_id();
        this.productId = request.product_id();

        // 등록과 수정에 같은 수량·시각 처리 규칙을 적용하기 위해 update()를 재사용한다.
        // 실제 INSERT는 Service가 이 객체를 Repository에 전달할 때 수행된다.
        update(request.reported_stock_kg(), request.reported_at(), request.data_source());
    }

    // U 수정
    // Service가 검증하고 기존 값과 합친 잔량·보고 시각·출처를 전달한다.
    // 농가와 상품 ID는 이 메서드에서 바꾸지 않는다.
    void update(BigDecimal reportedStockKg, LocalDateTime reportedAt, String dataSource) {
        // 예를 들어 300을 300.00으로 맞춘다.
        // 반올림이 필요한 입력은 Service가 앞에서 검증한다.
        this.reportedStockKg = reportedStockKg.setScale(2);

        // Oracle TIMESTAMP(6)에 맞춰 마이크로초보다 작은 부분을 잘라낸다.
        // 현재 서버 시각을 새로 찍는 대신, 전달받은 보고 시각을 사용한다.
        this.reportedAt = reportedAt.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        this.dataSource = dataSource;
    }

    // R 조회 결과 및 등록·수정 결과를 응답 DTO로 변환한다.
    // 조회는 Repository가 수행하고, 이 메서드는 이미 확보한 값을 화면에 보낼 형태로 묶는다.
    FarmFeedProfileResponse toResponse() {
        return new FarmFeedProfileDto(profileId, farmId, productId, reportedStockKg, reportedAt, dataSource).toResponse();
    }
}