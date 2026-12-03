package min.boot.priority.farm;

import java.time.LocalDateTime;

/**
 * Farm 데이터를 API 응답으로 변환하기 전에 담는 DTO다.
 * 자바 필드에는 camelCase를 사용하고, JSON 계약은 응답 클래스에서 정의한다.
 */
public final class FarmDto {
    private final Long farmId;
    private final Long businessId;
    private final String farmName;
    private final String contactNumber;
    private final String address;
    private final int deliveryLeadDays;
    private final String isActive;
    private final LocalDateTime createdAt;

    FarmDto(
            Long farmId,
            Long businessId,
            String farmName,
            String contactNumber,
            String address,
            int deliveryLeadDays,
            String isActive,
            LocalDateTime createdAt
    ) {
        this.farmId = farmId;
        this.businessId = businessId;
        this.farmName = farmName;
        this.contactNumber = contactNumber;
        this.address = address;
        this.deliveryLeadDays = deliveryLeadDays;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    FarmResponse toResponse() {
        return new FarmResponse(
                farmId,
                businessId,
                farmName,
                contactNumber,
                address,
                deliveryLeadDays,
                isActive,
                createdAt
        );
    }
}
