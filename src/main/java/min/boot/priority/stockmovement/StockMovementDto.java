package min.boot.priority.stockmovement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * StockMovement 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class StockMovementDto {
    private final Long movementId;
    private final Long lotId;
    private final BigDecimal quantityDeltaKg;
    private final String idempotencyKey;
    private final String reason;
    private final LocalDateTime occurredAt;

    StockMovementDto(
            Long movementId,
            Long lotId,
            BigDecimal quantityDeltaKg,
            String idempotencyKey,
            String reason,
            LocalDateTime occurredAt
    ) {
        this.movementId = movementId;
        this.lotId = lotId;
        this.quantityDeltaKg = quantityDeltaKg;
        this.idempotencyKey = idempotencyKey;
        this.reason = reason;
        this.occurredAt = occurredAt;
    }

    StockMovementResponse toResponse() {
        return new StockMovementResponse(
                movementId,
                lotId,
                quantityDeltaKg,
                idempotencyKey,
                reason,
                occurredAt
        );
    }
}
