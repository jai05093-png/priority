package min.boot.priority.product;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Oracle의 products 테이블에서 상품 한 건을 표현한다.
 * 자바 속성명은 camelCase를 사용하고, @Column으로 실제 DB 컬럼과 연결한다.
 */
@Entity
@Table(name = "products")
public class Product {

    // 유니코드 표기로 작성한 "한우" 문자열이다.
    // 신규 상품의 축종을 설정할 때 쓰며, LOT 조회에서도 축종 조건으로 사용한다.
    public static final String CATTLE_LIVESTOCK_TYPE = "\uD55C\uC6B0";

    // 상품의 기본키다. 저장할 때 DB가 생성하며 주문 품목과 LOT이 이 값을 참조한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Long productId;

    // 상품이 속한 사업자의 ID다. Criteria API에서는 businessId로 조건을 작성한다.
    @Column(name = "business_id")
    private Long businessId;

    // 상품을 구분하기 위해 사용하는 코드다.
    @Column(name = "product_code")
    private String productCode;

    // 화면에 표시할 상품 이름이다. 예를 들어 볏짚, 배합사료, 옥수수 사일리지가 있다.
    @Column(name = "product_name")
    private String productName;

    // 이 상품을 급여할 가축의 종류다. 신규 상품의 초기값은 "한우"다.
    @Column(name = "livestock_type")
    private String livestockType;

    // 사료를 급여하는 성장 또는 사육 단계다.
    @Column(name = "feeding_stage")
    private String feedingStage;

    // 상품 한 포장의 중량(kg)이다. 소수 수량을 정확히 표현하기 위해 BigDecimal을 사용한다.
    @Column(name = "package_weight_kg")
    private BigDecimal packageWeightKg;

    // 상품별로 확보해 두려는 안전재고 기준량(kg)이다.
    @Column(name = "safety_stock_kg")
    private BigDecimal safetyStockKg;

    // 상품의 공급 상태다. 신규 등록 시 AVAILABLE로 시작한다.
    @Column(name = "supply_status")
    private String supplyStatus;

    // 공급이 차단된 사유를 기록하는 항목이다.
    @Column(name = "supply_block_reason")
    private String supplyBlockReason;

    // 공급 상태를 처음 설정하거나 마지막으로 변경한 시각이다.
    @Column(name = "supply_status_changed_at")
    private LocalDateTime supplyStatusChangedAt;

    // 상품의 활성 여부다. Y는 활성, N은 비활성을 뜻한다.
    @Column(name = "is_active")
    private String isActive;

    // 상품이 최초 등록된 시각이다.
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // 상품 정보가 마지막으로 수정되거나 상품이 비활성화된 시각이다.
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // JPA가 DB의 조회 결과로 Product 객체를 만들 때 사용하는 기본 생성자다.
    protected Product() {
    }

    // C 등록. 서비스에서 받은 값으로 새 상품 객체를 만든다.
    Product(Long businessId, String productCode, String productName, String feedingStage,
            BigDecimal packageWeightKg, BigDecimal safetyStockKg) {
        this.businessId = businessId;
        this.productCode = productCode;
        this.productName = productName;
        this.livestockType = CATTLE_LIVESTOCK_TYPE;
        this.feedingStage = feedingStage;

        // 20이나 20.5를 각각 20.00과 20.50으로 맞춘다.
        // 별도의 반올림 규칙이 없으므로 20.125처럼 반올림이 필요한 값은 예외가 발생한다.
        this.packageWeightKg = packageWeightKg.setScale(2);
        this.safetyStockKg = safetyStockKg.setScale(2);

        // 신규 상품을 활성 상태로 등록하고 초기 공급 상태를 설정한다.
        this.supplyStatus = "AVAILABLE";
        this.isActive = "Y";

        // 시각은 마이크로초 단위까지 남긴다. 등록과 초기 공급 상태 설정에 같은 시각을 사용한다.
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        this.supplyStatusChangedAt = createdAt;
    }

    // U 수정. 서비스에서 받은 상품 정보와 공급 상태를 반영한다.
    void update(String productName, String feedingStage, BigDecimal packageWeightKg, BigDecimal safetyStockKg,
                String supplyStatus, String supplyBlockReason) {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);

        // 공급 상태 값 자체가 바뀔 때만 공급 상태 변경 시각을 갱신한다.
        if (!this.supplyStatus.equals(supplyStatus)) {
            this.supplyStatusChangedAt = now;
        }

        this.productName = productName;
        this.feedingStage = feedingStage;
        this.packageWeightKg = packageWeightKg.setScale(2);
        this.safetyStockKg = safetyStockKg.setScale(2);
        this.supplyStatus = supplyStatus;
        this.supplyBlockReason = supplyBlockReason;

        // 상품명이나 안전재고만 바꿔도 수정 시각은 기록한다.
        this.updatedAt = now;
    }

    // D 비활성화. 상품 행을 보존해 기존 주문 품목과 LOT의 참조를 유지한다.
    void deactivate() {
        // 이미 비활성이라면 기존 상태와 수정 시각을 보존한다.
        if ("N".equals(isActive)) {
            return;
        }

        this.isActive = "N";
        this.updatedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    // 상품의 활성 여부가 필요한 다른 기능에서 사용한다. 예를 들어 LOT 등록 전 상품을 확인한다.
    public boolean isActive() {
        return "Y".equals(isActive);
    }

    // C·R·U 공통. 엔티티의 현재 값을 API 응답용 객체에 옮긴다.
    ProductResponse toResponse() {
        return new ProductDto(productId, businessId, productCode, productName, livestockType,
                feedingStage, packageWeightKg, safetyStockKg, supplyStatus, supplyBlockReason,
                supplyStatusChangedAt, isActive, createdAt, updatedAt).toResponse();
    }
}