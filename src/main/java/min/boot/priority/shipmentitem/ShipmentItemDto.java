package min.boot.priority.shipmentitem;

import java.math.BigDecimal;

/**
 * ShipmentItem 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class ShipmentItemDto {
    private final Long shipmentItemId;
    private final Long shipmentId;
    private final Long orderItemId;
    private final Long lotId;
    private final BigDecimal shippedQtyKg;
    private final Long movementId;

    ShipmentItemDto(
            Long shipmentItemId,
            Long shipmentId,
            Long orderItemId,
            Long lotId,
            BigDecimal shippedQtyKg,
            Long movementId
    ) {
        this.shipmentItemId = shipmentItemId;
        this.shipmentId = shipmentId;
        this.orderItemId = orderItemId;
        this.lotId = lotId;
        this.shippedQtyKg = shippedQtyKg;
        this.movementId = movementId;
    }

    ShipmentItemResponse toResponse() {
        return new ShipmentItemResponse(
                shipmentItemId,
                shipmentId,
                orderItemId,
                lotId,
                shippedQtyKg,
                movementId
        );
    }
}
