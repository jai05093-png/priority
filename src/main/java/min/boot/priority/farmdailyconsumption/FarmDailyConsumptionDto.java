package min.boot.priority.farmdailyconsumption;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * FarmDailyConsumption 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class FarmDailyConsumptionDto {
    private final Long consumptionId;
    private final Long farmId;
    private final Long productId;
    private final LocalDate usageDate;
    private final BigDecimal consumedKg;
    private final String dataSource;
    private final LocalDateTime createdAt;

    FarmDailyConsumptionDto(
            Long consumptionId,
            Long farmId,
            Long productId,
            LocalDate usageDate,
            BigDecimal consumedKg,
            String dataSource,
            LocalDateTime createdAt
    ) {
        this.consumptionId = consumptionId;
        this.farmId = farmId;
        this.productId = productId;
        this.usageDate = usageDate;
        this.consumedKg = consumedKg;
        this.dataSource = dataSource;
        this.createdAt = createdAt;
    }

    FarmDailyConsumptionResponse toResponse() {
        return new FarmDailyConsumptionResponse(
                consumptionId,
                farmId,
                productId,
                usageDate,
                consumedKg,
                dataSource,
                createdAt
        );
    }
}
