package min.boot.priority.shipment;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * C 등록. POST /api/shipments로 생성한 출고 초안의 결과를 담는다.
 * 각 항목의 이름은 응답 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class ShipmentResponse {
    // 18번 shipments의 기본키다. 출고 상세 조회·취소·삭제 URL에 사용한다.
    private final Long shipment_id;

    // 함께 등록한 19번 shipment_items 행의 기본키다.
    // 등록 요청에서 받은 order_item_id는 17번 order_items의 기본키다.
    private final Long shipment_item_id;

    // 등록 직후의 출고 상태다. Shipment.draft()에서 DRAFT로 설정한다.
    private final String shipment_status;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public ShipmentResponse(
            Long shipment_id,
            Long shipment_item_id,
            String shipment_status
    ) {
        this.shipment_id = shipment_id;
        this.shipment_item_id = shipment_item_id;
        this.shipment_status = shipment_status;
    }

    @JsonProperty("shipment_id")
    public Long shipment_id() {
        return shipment_id;
    }

    @JsonProperty("shipment_item_id")
    public Long shipment_item_id() {
        return shipment_item_id;
    }

    @JsonProperty("shipment_status")
    public String shipment_status() {
        return shipment_status;
    }
}
