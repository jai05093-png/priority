package min.boot.priority.farmfeedprofile;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// C 등록, R 조회, U 수정의 결과를 반환하는 공통 응답 DTO다.
// FarmFeedProfile.toResponse()가 엔티티의 값을 이 DTO에 담는다.
// Controller가 이 객체를 반환하면 Spring이 JSON으로 변환한다.
// 필드명을 snake_case로 유지해 React가 기존 JSON 이름으로 값을 읽을 수 있다.
public final class FarmFeedProfileResponse {
    // Oracle이 발급한 보유량 기록의 기본키다.
    // 상세 조회·수정·삭제 요청의 URL에 이 값을 사용한다.
    private final Long profile_id;

    // 보유량을 보고한 농가의 ID다.
    private final Long farm_id;

    // 어느 사료에 대한 보유량인지 나타내는 상품 ID다.
    // React는 farm_id와 product_id를 함께 비교해 같은 농가·상품의 소비 기록을 찾는다.
    private final Long product_id;

    // 농가가 보고한 사료 잔량이다. 단위는 kg이다.
    // BigDecimal로 280.50 같은 십진수 수량을 다룬다.
    // 0kg은 잔량이 없다고 보고한 값이다. 미보고 상태에는 반환할 기록 자체가 없다.
    private final BigDecimal reported_stock_kg;

    // 이 잔량이 보고된 날짜와 시각이다. 시간대 정보는 포함하지 않는다.
    // 화면은 이 값을 읽어 잔량 보고가 얼마나 최근인지 판단한다.
    private final LocalDateTime reported_at;

    // 데이터 출처다. REPORTED는 보고된 값, SIMULATED는 모의 실험용 값이다.
    private final String data_source;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public FarmFeedProfileResponse(
            Long profile_id,
            Long farm_id,
            Long product_id,
            BigDecimal reported_stock_kg,
            LocalDateTime reported_at,
            String data_source
    ) {
        this.profile_id = profile_id;
        this.farm_id = farm_id;
        this.product_id = product_id;
        this.reported_stock_kg = reported_stock_kg;
        this.reported_at = reported_at;
        this.data_source = data_source;
    }

    @JsonProperty("profile_id")
    public Long profile_id() {
        return profile_id;
    }

    @JsonProperty("farm_id")
    public Long farm_id() {
        return farm_id;
    }

    @JsonProperty("product_id")
    public Long product_id() {
        return product_id;
    }

    @JsonProperty("reported_stock_kg")
    public BigDecimal reported_stock_kg() {
        return reported_stock_kg;
    }

    @JsonProperty("reported_at")
    public LocalDateTime reported_at() {
        return reported_at;
    }

    @JsonProperty("data_source")
    public String data_source() {
        return data_source;
    }
}
