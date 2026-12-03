package min.boot.priority.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Product 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class ProductDto {
    private final Long productId;
    private final Long businessId;
    private final String productCode;
    private final String productName;
    private final String livestockType;
    private final String feedingStage;
    private final BigDecimal packageWeightKg;
    private final BigDecimal safetyStockKg;
    private final String supplyStatus;
    private final String supplyBlockReason;
    private final LocalDateTime supplyStatusChangedAt;
    private final String isActive;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    ProductDto(
            Long productId,
            Long businessId,
            String productCode,
            String productName,
            String livestockType,
            String feedingStage,
            BigDecimal packageWeightKg,
            BigDecimal safetyStockKg,
            String supplyStatus,
            String supplyBlockReason,
            LocalDateTime supplyStatusChangedAt,
            String isActive,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.productId = productId;
        this.businessId = businessId;
        this.productCode = productCode;
        this.productName = productName;
        this.livestockType = livestockType;
        this.feedingStage = feedingStage;
        this.packageWeightKg = packageWeightKg;
        this.safetyStockKg = safetyStockKg;
        this.supplyStatus = supplyStatus;
        this.supplyBlockReason = supplyBlockReason;
        this.supplyStatusChangedAt = supplyStatusChangedAt;
        this.isActive = isActive;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    ProductResponse toResponse() {
        return new ProductResponse(
                productId,
                businessId,
                productCode,
                productName,
                livestockType,
                feedingStage,
                packageWeightKg,
                safetyStockKg,
                supplyStatus,
                supplyBlockReason,
                supplyStatusChangedAt,
                isActive,
                createdAt,
                updatedAt
        );
    }
}
