package min.boot.priority.stockmovement;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * C 등록. 새 재고 증감 기록을 만들 때 필요한 요청값을 담는다.
 * 각 항목의 이름은 요청 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class StockMovementRequest {
    // 재고가 변한 14번 lots의 기본키다.
    // LOT 조회에서 확인한 실제 lot_id를 전달한다.
    private final Long lot_id;

    // 재고 증감량(kg)이다. 양수는 증가, 음수는 감소를 뜻한다.
    // 예를 들어 -20.50은 해당 LOT의 재고를 20.50kg 줄인다는 뜻이다.
    private final BigDecimal quantity_delta_kg;

    // 같은 등록 요청을 재시도할 때 기존 처리 기록을 찾는 데 사용하는 키다.
    private final String idempotency_key;

    // 재고를 늘리거나 줄이는 업무상 사유다.
    private final String reason;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public StockMovementRequest(
            @JsonProperty("lot_id") Long lot_id,
            @JsonProperty("quantity_delta_kg") BigDecimal quantity_delta_kg,
            @JsonProperty("idempotency_key") String idempotency_key,
            @JsonProperty("reason") String reason
    ) {
        this.lot_id = lot_id;
        this.quantity_delta_kg = quantity_delta_kg;
        this.idempotency_key = idempotency_key;
        this.reason = reason;
    }

    public Long lot_id() {
        return lot_id;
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
