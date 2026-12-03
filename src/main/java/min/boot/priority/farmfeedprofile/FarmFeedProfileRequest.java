package min.boot.priority.farmfeedprofile;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// C 등록 요청 DTO
// Controller의 @RequestBody가 등록 요청의 JSON을 이 DTO로 변환한다.
// 생성자와 접근 메서드를 직접 선언한다.
// 예를 들어 Service에서는 request.reported_stock_kg()으로 보고 잔량을 읽는다.
public final class FarmFeedProfileRequest {
    // 보유량을 보고한 농가의 ID다.
    // Long은 null을 표현할 수 있으므로 Service가 누락 여부를 검사할 수 있다.
    private final Long farm_id;

    // 보유량을 보고한 사료의 상품 ID다.
    // Service는 농가와 상품이 현재 사업자 소속이고 활성 상태인지 확인한다.
    private final Long product_id;

    // 농가가 보고한 사료 잔량이다. 단위는 kg이다.
    // BigDecimal을 사용해 280.50 같은 십진수 수량을 정확하게 다룬다.
    // Service가 0 이상인지, DB에 저장할 수 있는 범위와 소수 자릿수인지 검증한다.
    private final BigDecimal reported_stock_kg;

    // 이 잔량을 보고한 시각이다. 예를 들어 "2026-12-01T09:30:00"으로 보낸다.
    // LocalDateTime은 날짜와 시각을 담으며 시간대 정보는 포함하지 않는다.
    // 납품 추천에서는 이 시각을 기준으로 잔량 보고가 얼마나 오래됐는지 판단한다.
    private final LocalDateTime reported_at;

    // 잔량 데이터의 출처다. REPORTED는 보고된 값, SIMULATED는 모의 실험용 값이다.
    // 두 값 중 하나인지 확인하는 곳은 Service다.
    private final String data_source;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public FarmFeedProfileRequest(
            @JsonProperty("farm_id") Long farm_id,
            @JsonProperty("product_id") Long product_id,
            @JsonProperty("reported_stock_kg") BigDecimal reported_stock_kg,
            @JsonProperty("reported_at") LocalDateTime reported_at,
            @JsonProperty("data_source") String data_source
    ) {
        this.farm_id = farm_id;
        this.product_id = product_id;
        this.reported_stock_kg = reported_stock_kg;
        this.reported_at = reported_at;
        this.data_source = data_source;
    }

    public Long farm_id() {
        return farm_id;
    }

    public Long product_id() {
        return product_id;
    }

    public BigDecimal reported_stock_kg() {
        return reported_stock_kg;
    }

    public LocalDateTime reported_at() {
        return reported_at;
    }

    public String data_source() {
        return data_source;
    }
}
