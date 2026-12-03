package min.boot.priority.stockmovement;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * C 등록, R 조회, U 정정, D 취소 결과로 재고 원장 기록 한 건을 전달한다.
 * 각 항목의 이름은 응답 JSON의 키와 일치한다.
 * 생성자와 접근 메서드를 직접 선언한다.
 */
public final class StockMovementResponse {
    // 15번 stock_movements의 기본키다. 상세 조회 URL에 사용한다.
    // 이 기록을 정정하거나 취소할 때는 원본을 지정하는 URL에 사용한다.
    private final Long movement_id;

    // 재고가 변한 14번 lots의 기본키다. 이 값으로 LOT별 증감량을 모아 계산한다.
    private final Long lot_id;

    // 이 원장 행에 기록된 재고 증감량(kg)이다. 양수는 증가, 음수는 감소를 뜻한다.
    // BigDecimal로 20.50kg 같은 소수 수량을 정확히 표현한다.
    private final BigDecimal quantity_delta_kg;

    // 해당 기록을 만든 요청의 중복 처리 방지 키다.
    // 같은 키로 재시도하면 서비스가 기존 처리 기록을 찾는 데 사용한다.
    private final String idempotency_key;

    // 이 행에 저장된 재고 변동 사유다.
    private final String reason;

    // 이 원장 행의 변동 시각이다. 새 행을 만들 때 StockMovement 생성자가 설정한다.
    private final LocalDateTime occurred_at;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public StockMovementResponse(
            Long movement_id,
            Long lot_id,
            BigDecimal quantity_delta_kg,
            String idempotency_key,
            String reason,
            LocalDateTime occurred_at
    ) {
        this.movement_id = movement_id;
        this.lot_id = lot_id;
        this.quantity_delta_kg = quantity_delta_kg;
        this.idempotency_key = idempotency_key;
        this.reason = reason;
        this.occurred_at = occurred_at;
    }

    @JsonProperty("movement_id")
    public Long movement_id() {
        return movement_id;
    }

    @JsonProperty("lot_id")
    public Long lot_id() {
        return lot_id;
    }

    @JsonProperty("quantity_delta_kg")
    public BigDecimal quantity_delta_kg() {
        return quantity_delta_kg;
    }

    @JsonProperty("idempotency_key")
    public String idempotency_key() {
        return idempotency_key;
    }

    @JsonProperty("reason")
    public String reason() {
        return reason;
    }

    @JsonProperty("occurred_at")
    public LocalDateTime occurred_at() {
        return occurred_at;
    }
}
