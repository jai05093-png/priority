package min.boot.priority.shipment;

import java.time.LocalDateTime;

/**
 * Shipment 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class ShipmentDto {
    private final Long shipmentId;
    private final Long orderId;
    private final String shipmentStatus;
    private final LocalDateTime shippedAt;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    ShipmentDto(
            Long shipmentId,
            Long orderId,
            String shipmentStatus,
            LocalDateTime shippedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.shipmentId = shipmentId;
        this.orderId = orderId;
        this.shipmentStatus = shipmentStatus;
        this.shippedAt = shippedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    ShipmentReadResponse toResponse() {
        return new ShipmentReadResponse(
                shipmentId,
                orderId,
                shipmentStatus,
                shippedAt,
                createdAt,
                updatedAt
        );
    }
}
