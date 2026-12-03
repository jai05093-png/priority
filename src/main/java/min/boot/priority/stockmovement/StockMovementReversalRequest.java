package min.boot.priority.stockmovement;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * D 취소. POST /api/stock-movements/{movement_id}/reversals의 JSON 본문을 담는다.
 * 원본 재고 이동 ID는 컨트롤러가 URL에서 별도로 받는다.
 */
public final class StockMovementReversalRequest {
    // 원본 재고 증감 기록을 취소하는 사유다.
    // 서비스는 아래에 선언한 reason()으로 값을 읽는다.
    private final String reason;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public StockMovementReversalRequest(
            @JsonProperty("reason") String reason
    ) {
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }
}
