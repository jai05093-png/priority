package min.boot.priority.order;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * C 등록, R 목록·상세 조회, U 수정의 결과로 주문 정보를 전달한다.
 * 각 항목의 이름은 응답 JSON의 키에 맞춰 snake_case로 작성한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class OrderResponse {
    // 주문의 기본키. 상세 조회·수정·삭제 URL에 사용한다.
    // 주문 품목(order_items)을 이 주문에 연결할 때도 사용한다.
    private final Long order_id;

    // 주문한 농가의 기본키. farms 테이블의 farm_id와 연결된다.
    private final Long farm_id;

    // 주문 확정 시각. 새 주문은 초안(DRAFT)으로 생성되므로 처음에는 null이다.
    private final LocalDateTime ordered_at;

    // 납품 예정일. 시각 없이 날짜만 담으며, 납품 우선순위 판단에 쓰인다.
    private final LocalDate expected_delivery_date;

    // 응답 시점의 주문 상태. 신규 등록 응답에서는 DRAFT다.
    private final String order_status;

    // 주문 데이터가 어떤 경로로 들어왔는지를 나타낸다.
    private final String data_source;

    // 주문 초안을 처음 등록한 시각.
    private final LocalDateTime created_at;

    // 주문 정보를 마지막으로 수정한 시각. 최초 등록 응답에서는 null이다.
    private final LocalDateTime updated_at;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public OrderResponse(
            Long order_id,
            Long farm_id,
            LocalDateTime ordered_at,
            LocalDate expected_delivery_date,
            String order_status,
            String data_source,
            LocalDateTime created_at,
            LocalDateTime updated_at
    ) {
        this.order_id = order_id;
        this.farm_id = farm_id;
        this.ordered_at = ordered_at;
        this.expected_delivery_date = expected_delivery_date;
        this.order_status = order_status;
        this.data_source = data_source;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    @JsonProperty("order_id")
    public Long order_id() {
        return order_id;
    }

    @JsonProperty("farm_id")
    public Long farm_id() {
        return farm_id;
    }

    @JsonProperty("ordered_at")
    public LocalDateTime ordered_at() {
        return ordered_at;
    }

    @JsonProperty("expected_delivery_date")
    public LocalDate expected_delivery_date() {
        return expected_delivery_date;
    }

    @JsonProperty("order_status")
    public String order_status() {
        return order_status;
    }

    @JsonProperty("data_source")
    public String data_source() {
        return data_source;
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
