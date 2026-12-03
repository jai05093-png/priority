package min.boot.priority.order;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Order 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class OrderDto {
    private final Long orderId;
    private final Long farmId;
    private final LocalDateTime orderedAt;
    private final LocalDate expectedDeliveryDate;
    private final String orderStatus;
    private final String dataSource;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    OrderDto(
            Long orderId,
            Long farmId,
            LocalDateTime orderedAt,
            LocalDate expectedDeliveryDate,
            String orderStatus,
            String dataSource,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.orderId = orderId;
        this.farmId = farmId;
        this.orderedAt = orderedAt;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.orderStatus = orderStatus;
        this.dataSource = dataSource;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    OrderResponse toResponse() {
        return new OrderResponse(
                orderId,
                farmId,
                orderedAt,
                expectedDeliveryDate,
                orderStatus,
                dataSource,
                createdAt,
                updatedAt
        );
    }
}
