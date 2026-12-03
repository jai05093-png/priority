package min.boot.priority.order;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * C 등록. 새 주문 초안을 만들 때 클라이언트에서 받는 입력값이다.
 * 각 항목의 이름은 요청 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class OrderRequest {
    // 주문을 연결할 농가의 기본키. farms 테이블의 farm_id에 해당한다.
    // 서비스는 해당 농가가 현재 사업자 소속이며 활성 상태인지 확인한다.
    private final Long farm_id;

    // 납품 예정일. JSON에서 문자열로 받아 서비스에서 검증하고 LocalDate로 변환한다.
    private final String expected_delivery_date;

    // 주문 데이터가 어떤 경로로 들어왔는지를 나타내는 값이다.
    private final String data_source;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public OrderRequest(
            @JsonProperty("farm_id") Long farm_id,
            @JsonProperty("expected_delivery_date") String expected_delivery_date,
            @JsonProperty("data_source") String data_source
    ) {
        this.farm_id = farm_id;
        this.expected_delivery_date = expected_delivery_date;
        this.data_source = data_source;
    }

    public Long farm_id() {
        return farm_id;
    }

    public String expected_delivery_date() {
        return expected_delivery_date;
    }

    public String data_source() {
        return data_source;
    }
}
