package min.boot.priority.lot;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Lot 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class LotDto {
    private final Long lotId;
    private final Long productId;
    private final String lotNumber;
    private final LocalDate manufacturedOn;
    private final LocalDate expiresOn;
    private final String qualityStatus;
    private final String blockReason;
    private final LocalDateTime qualityStatusChangedAt;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    LotDto(
            Long lotId,
            Long productId,
            String lotNumber,
            LocalDate manufacturedOn,
            LocalDate expiresOn,
            String qualityStatus,
            String blockReason,
            LocalDateTime qualityStatusChangedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.lotId = lotId;
        this.productId = productId;
        this.lotNumber = lotNumber;
        this.manufacturedOn = manufacturedOn;
        this.expiresOn = expiresOn;
        this.qualityStatus = qualityStatus;
        this.blockReason = blockReason;
        this.qualityStatusChangedAt = qualityStatusChangedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    LotResponse toResponse() {
        return new LotResponse(
                lotId,
                productId,
                lotNumber,
                manufacturedOn,
                expiresOn,
                qualityStatus,
                blockReason,
                qualityStatusChangedAt,
                createdAt,
                updatedAt
        );
    }
}
