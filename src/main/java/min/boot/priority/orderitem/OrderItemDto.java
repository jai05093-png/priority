package min.boot.priority.orderitem;

import java.math.BigDecimal;

/**
 * OrderItem 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class OrderItemDto {
    private final Long orderItemId;
    private final Long orderId;
    private final Long productId;
    private final BigDecimal orderedQtyKg;

    OrderItemDto(
            Long orderItemId,
            Long orderId,
            Long productId,
            BigDecimal orderedQtyKg
    ) {
        this.orderItemId = orderItemId;
        this.orderId = orderId;
        this.productId = productId;
        this.orderedQtyKg = orderedQtyKg;
    }

    OrderItemResponse toResponse() {
        return new OrderItemResponse(
                orderItemId,
                orderId,
                productId,
                orderedQtyKg
        );
    }
}
