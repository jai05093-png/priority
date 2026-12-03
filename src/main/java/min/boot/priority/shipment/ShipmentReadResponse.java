package min.boot.priority.shipment;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * R 목록·상세 조회와 U 취소의 결과로 출고 한 건의 정보를 전달한다.
 * 각 항목의 이름은 응답 JSON의 키에 맞춰 snake_case로 작성한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class ShipmentReadResponse {
    // 18번 shipments의 기본키다. 출고 상세 조회·취소·삭제 URL에 사용한다.
    private final Long shipment_id;

    // 이 출고와 연결된 16번 orders의 기본키다.
    // 조회에서는 출고 품목 → 주문 품목 → 주문 순서로 연결해 얻는다.
    private final Long order_id;

    // 현재 출고 상태다. 초안은 DRAFT이고, 취소에 성공하면 CANCELLED다.
    private final String shipment_status;

    // 출고가 이루어진 시각이다. 출고 초안을 만들 때는 null이다.
    private final LocalDateTime shipped_at;

    // 출고 기록을 처음 만든 시각이다.
    private final LocalDateTime created_at;

    // 출고 정보를 마지막으로 수정한 시각이다.
    // 앞에서 본 Shipment.cancel()은 여기에 취소 시각을 기록한다.
    private final LocalDateTime updated_at;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public ShipmentReadResponse(
            Long shipment_id,
            Long order_id,
            String shipment_status,
            LocalDateTime shipped_at,
            LocalDateTime created_at,
            LocalDateTime updated_at
    ) {
        this.shipment_id = shipment_id;
        this.order_id = order_id;
        this.shipment_status = shipment_status;
        this.shipped_at = shipped_at;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    @JsonProperty("shipment_id")
    public Long shipment_id() {
        return shipment_id;
    }

    @JsonProperty("order_id")
    public Long order_id() {
        return order_id;
    }

    @JsonProperty("shipment_status")
    public String shipment_status() {
        return shipment_status;
    }

    @JsonProperty("shipped_at")
    public LocalDateTime shipped_at() {
        return shipped_at;
    }

    @JsonProperty("created_at")
    public LocalDateTime created_at() {
        return created_at;
    }

    @JsonProperty("updated_at")
    public LocalDateTime updated_at() {
        return updated_at;
    }
}
