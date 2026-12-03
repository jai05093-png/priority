package min.boot.priority.stockmovement;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 특정 LOT의 재고가 얼마나 변했는지 기록한다.
 * 자바 필드명은 camelCase를 사용하고, @Column으로 Oracle 컬럼과 연결한다.
 */
@Entity
@Table(name = "stock_movements")
public class StockMovement {

    // 재고 이동 기록 한 행의 기본키다. 저장할 때 DB가 값을 생성한다.
    // 앞서 본 ShipmentItem의 movementId는 재고 이동 기록을 연결할 때 이 값을 가리킨다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "movement_id")
    private Long movementId;

    // 재고가 변한 LOT의 기본키다. 14번 lots의 lot_id와 연결된다.
    @Column(name = "lot_id", nullable = false)
    private Long lotId;

    // 재고 증감량(kg)이다. 양수는 증가, 음수는 감소를 뜻한다.
    // precision = 12, scale = 2는 전체 12자리 중 소수부가 2자리라는 뜻이다.
    @Column(name = "quantity_delta_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantityDeltaKg;

    // 같은 등록 요청이 다시 들어왔을 때 기존 기록을 찾는 데 사용하는 키다.
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    // 재고 변동 사유다. @Column에 이름을 생략해 필드명인 reason을 사용한다.
    @Column(length = 255)
    private String reason;

    // 이 생성자로 새 기록을 만들 때 설정하는 재고 변동 시각이다.
    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    // JPA가 DB 조회 결과로 엔티티를 만들 때 사용하는 기본 생성자다.
    protected StockMovement() {
    }

    // C 등록 준비. LOT, 증감량, 중복 요청 확인용 키, 사유로 새 기록을 만든다.
    StockMovement(Long lotId, BigDecimal quantityDeltaKg, String idempotencyKey, String reason) {
        this.lotId = lotId;

        // 100과 -20.5를 각각 100.00과 -20.50으로 맞춘다.
        // 반올림 규칙을 지정하지 않아 -20.125처럼 반올림이 필요한 값은 예외가 발생한다.
        this.quantityDeltaKg = quantityDeltaKg.setScale(2);
        this.idempotencyKey = idempotencyKey;
        this.reason = reason;

        // 현재 시각을 마이크로초 단위인 초 아래 6자리까지 남긴다.
        this.occurredAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    // C 재시도 확인 보조. 키로 찾은 기존 기록과 요청 내용이 같은지 비교한다.
    boolean matches(Long lotId, BigDecimal quantityDeltaKg, String reason) {
        // compareTo()는 소수점 표기가 달라도 수치가 같으면 0을 반환한다.
        // 예를 들어 DB 값이 -20.50이고 요청 값이 -20.5이면 같은 증감량으로 본다.
        return this.lotId.equals(lotId)
                && this.quantityDeltaKg.compareTo(quantityDeltaKg) == 0
                && reason.equals(this.reason);
    }

    // C·R 응답 변환. 재고 이동 기록의 값을 API 응답 DTO에 담는다.
    StockMovementResponse toResponse() {
        return new StockMovementDto(movementId, lotId, quantityDeltaKg, idempotencyKey, reason, occurredAt).toResponse();
    }
}