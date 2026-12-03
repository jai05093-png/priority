package min.boot.priority.stockmovement;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * U 정정. POST /api/stock-movements/{movement_id}/corrections의 본문을 담는다.
 * 각 항목의 이름은 요청 JSON의 키와 일치한다.
 */
public final class StockMovementCorrectionRequest {
    // 정정 요청에 전달하는 재고 증감량(kg)이다.
    // 10.50과 같은 소수 수량을 정확하게 다루기 위해 BigDecimal을 사용한다.
    private final BigDecimal quantity_delta_kg;

    // 같은 정정 요청이 다시 들어왔을 때 기존 처리 결과를 확인하는 데 쓰는 키다.
    private final String idempotency_key;

    // 재고 기록을 정정하는 업무상 사유다.
    private final String reason;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public StockMovementCorrectionRequest(
            @JsonProperty("quantity_delta_kg") BigDecimal quantity_delta_kg,
            @JsonProperty("idempotency_key") String idempotency_key,
            @JsonProperty("reason") String reason
    ) {
        this.quantity_delta_kg = quantity_delta_kg;
        this.idempotency_key = idempotency_key;
        this.reason = reason;
    }

    public BigDecimal quantity_delta_kg() {
        return quantity_delta_kg;
    }

    public String idempotency_key() {
        return idempotency_key;
    }

    public String reason() {
        return reason;
    }
}
