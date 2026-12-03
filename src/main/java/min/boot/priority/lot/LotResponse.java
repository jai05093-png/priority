package min.boot.priority.lot;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * LOT 등록(C), 목록·상세 조회(R), 수정(U) 결과를 전달하는 응답 객체.
 * 생성자와 접근 메서드를 직접 선언한다.
 * 필드 이름은 API에서 사용하는 JSON 키에 맞춰 snake_case로 작성한다.
 */
public final class LotResponse {
    // Oracle에서 생성한 LOT 기본키. 상세 조회·수정·삭제 URL의 {lot_id}에 사용한다.
    private final Long lot_id;

    // 이 LOT이 어떤 상품에 속하는지 나타내는 상품 ID.
    private final Long product_id;

    // 화면에서 생산 또는 입고 단위를 식별할 때 사용하는 LOT 번호.
    private final String lot_number;

    // 제조일. 시각이 필요 없는 날짜 정보이며, 제조일을 입력하지 않았다면 null일 수 있다.
    private final LocalDate manufactured_on;

    // 유통기한. 납품 우선순위 계산에서 해당 LOT의 출고 가능 여부를 판단하는 데 쓰인다.
    private final LocalDate expires_on;

    // 현재 품질 상태. 예를 들어 AVAILABLE은 등록 시 부여하는 초기 상태다.
    private final String quality_status;

    // 품질 문제 등으로 LOT을 차단한 이유. 저장된 이유가 없으면 null일 수 있다.
    private final String block_reason;

    // 품질 상태가 처음 설정되거나 마지막으로 바뀐 시각.
    private final LocalDateTime quality_status_changed_at;

    // LOT을 최초 등록한 시각.
    private final LocalDateTime created_at;

    // LOT 정보를 마지막으로 수정한 시각. 최초 등록 직후에는 null이다.
    private final LocalDateTime updated_at;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public LotResponse(
            Long lot_id,
            Long product_id,
            String lot_number,
            LocalDate manufactured_on,
            LocalDate expires_on,
            String quality_status,
            String block_reason,
            LocalDateTime quality_status_changed_at,
            LocalDateTime created_at,
            LocalDateTime updated_at
    ) {
        this.lot_id = lot_id;
        this.product_id = product_id;
        this.lot_number = lot_number;
        this.manufactured_on = manufactured_on;
        this.expires_on = expires_on;
        this.quality_status = quality_status;
        this.block_reason = block_reason;
        this.quality_status_changed_at = quality_status_changed_at;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    @JsonProperty("lot_id")
    public Long lot_id() {
        return lot_id;
    }

    @JsonProperty("product_id")
    public Long product_id() {
        return product_id;
    }

    @JsonProperty("lot_number")
    public String lot_number() {
        return lot_number;
    }

    @JsonProperty("manufactured_on")
    public LocalDate manufactured_on() {
        return manufactured_on;
    }

    @JsonProperty("expires_on")
    public LocalDate expires_on() {
        return expires_on;
    }

    @JsonProperty("quality_status")
    public String quality_status() {
        return quality_status;
    }

    @JsonProperty("block_reason")
    public String block_reason() {
        return block_reason;
    }

    @JsonProperty("quality_status_changed_at")
    public LocalDateTime quality_status_changed_at() {
        return quality_status_changed_at;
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
