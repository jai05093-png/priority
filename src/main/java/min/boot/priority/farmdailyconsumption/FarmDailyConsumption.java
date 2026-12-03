package min.boot.priority.farmdailyconsumption;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

// Oracle의 farm_daily_consumptions 테이블에 매핑한다.
// 객체 한 개는 농가·상품·날짜별 소비 기록 한 건에 대응한다.
@Entity
@Table(name = "farm_daily_consumptions")
public class FarmDailyConsumption {

    // 소비 기록 한 건을 식별하는 기본키다.
    // 새 기록을 INSERT할 때 Oracle이 consumption_id를 발급한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "consumption_id")
    private Long consumptionId;

    // 어느 농가가 소비했는지 나타낸다. farms 테이블의 farm_id를 참조한다.
    // 이 클래스에서는 Farm 객체 전체 대신 농가의 ID를 필드에 저장한다.
    @Column(name = "farm_id", nullable = false)
    private Long farmId;

    // 어떤 사료를 소비했는지 나타낸다. products 테이블의 product_id를 참조한다.
    // 한 농가가 여러 품목을 쓰더라도 상품별로 소비량을 따로 기록한다.
    @Column(name = "product_id", nullable = false)
    private Long productId;

    // 실제 소비가 발생한 날짜다. 시각이 필요 없으므로 LocalDate를 쓴다.
    // 농가·상품·날짜 조합의 중복은 DB의 유일 제약조건이 막는다.
    @Column(name = "usage_date", nullable = false)
    private LocalDate usageDate;

    // kg 단위의 소비량이다. BigDecimal로 소수 수량을 정확히 다룬다.
    // precision=12는 전체 숫자 자릿수, scale=2는 그중 소수 자릿수다.
    // 0kg 행은 그날 소비가 없었다는 기록이고, 행이 없으면 미기록이다.
    @Column(name = "consumed_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal consumedKg;

    // 기록의 출처다. REPORTED는 보고된 데이터, SIMULATED는 시뮬레이션 데이터다.
    // 허용된 값인지 확인하는 곳은 Service다.
    @Column(name = "data_source", nullable = false, length = 20)
    private String dataSource;

    // 이 행을 처음 등록한 시각이다. 실제 소비일인 usageDate와 따로 관리한다.
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // JPA가 DB에서 읽은 행으로 엔티티 객체를 만들 때 사용하는 기본 생성자다.
    protected FarmDailyConsumption() {
    }

    // C 등록
    // Service가 검증한 요청값과 LocalDate로 변환한 소비일로 엔티티를 만든다.
    // 실제 DB 저장은 Service가 이 객체를 Repository에 전달할 때 수행된다.
    FarmDailyConsumption(FarmDailyConsumptionRequest request, LocalDate usageDate) {
        // 요청 DTO는 API 이름인 snake_case를 사용한다.
        // 엔티티는 Java에서 camelCase로 다루고 @Column으로 DB 이름에 연결한다.
        this.farmId = request.farm_id();
        this.productId = request.product_id();
        this.usageDate = usageDate;

        // 소수 자릿수를 두 자리로 맞춘다. 예를 들어 100은 100.00이 된다.
        // setScale(2)는 반올림 정책을 지정하지 않았으므로,
        // 반올림이 필요한 값은 앞 단계인 Service에서 거부한다.
        this.consumedKg = request.consumed_kg().setScale(2);
        this.dataSource = request.data_source();

        // 서버의 현재 시각을 생성 시각으로 기록한다.
        // Oracle TIMESTAMP(6)에 맞춰 마이크로초보다 작은 단위는 잘라낸다.
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    // U 수정
    // Service가 기존 값과 요청값을 합친 결과를 엔티티에 반영한다.
    // 농가 ID·상품 ID·최초 등록 시각은 유지한다.
    void update(LocalDate usageDate, BigDecimal consumedKg, String dataSource) {
        this.usageDate = usageDate;
        this.consumedKg = consumedKg.setScale(2);
        this.dataSource = dataSource;
    }

    // R 조회 및 공통 응답 변환
    // Repository가 읽어 온 엔티티를 API 응답 DTO로 바꾼다.
    // 등록과 수정 결과를 돌려줄 때도 이 메서드를 사용한다.
    FarmDailyConsumptionResponse toResponse() {
        return new FarmDailyConsumptionDto(consumptionId, farmId, productId, usageDate,
                consumedKg, dataSource, createdAt).toResponse();
    }
}