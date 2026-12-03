package min.boot.priority.farmfeedprofile;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * FarmFeedProfile 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class FarmFeedProfileDto {
    private final Long profileId;
    private final Long farmId;
    private final Long productId;
    private final BigDecimal reportedStockKg;
    private final LocalDateTime reportedAt;
    private final String dataSource;

    FarmFeedProfileDto(
            Long profileId,
            Long farmId,
            Long productId,
            BigDecimal reportedStockKg,
            LocalDateTime reportedAt,
            String dataSource
    ) {
        this.profileId = profileId;
        this.farmId = farmId;
        this.productId = productId;
        this.reportedStockKg = reportedStockKg;
        this.reportedAt = reportedAt;
        this.dataSource = dataSource;
    }

    FarmFeedProfileResponse toResponse() {
        return new FarmFeedProfileResponse(
                profileId,
                farmId,
                productId,
                reportedStockKg,
                reportedAt,
                dataSource
        );
    }
}
