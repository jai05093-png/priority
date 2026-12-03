package min.boot.priority.farmdailyconsumption;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// C 등록, R 조회, U 수정이 성공했을 때 반환하는 공통 응답 DTO다.
// FarmDailyConsumption.toResponse()가 엔티티에서 필요한 값을 꺼내 이 DTO를 만든다.
// Spring은 Controller가 반환한 이 객체를 JSON으로 변환한다.
// 필드명을 snake_case로 유지해 React가 기존 API 이름으로 값을 읽을 수 있다.
public final class FarmDailyConsumptionResponse {
    // Oracle이 발급한 소비 기록 한 건의 기본키다.
    // 화면에서 이 기록을 상세 조회하거나 수정·삭제할 때 URL에 사용한다.
    private final Long consumption_id;

    // 이 사료를 소비한 농가의 ID다.
    private final Long farm_id;

    // 어느 사료의 소비량인지 식별하는 상품 ID다.
    // React는 farm_id와 product_id를 함께 사용해 같은 농가·품목의 기록을 모은다.
    private final Long product_id;

    // 실제로 사료를 소비한 날짜다. 시각 없이 날짜만 필요하므로 LocalDate를 사용한다.
    // 최근 7일 소비량을 계산할 때는 등록 시각이 아닌 이 날짜를 기준으로 한다.
    private final LocalDate usage_date;

    // 그날 소비한 사료의 양이다. 단위는 kg이다.
    // BigDecimal로 87.25 같은 소수 수량을 다룬다.
    // 0kg을 저장한 행은 응답에 포함된다. 미기록 날짜에는 반환할 행이 없다.
    private final BigDecimal consumed_kg;

    // REPORTED는 보고된 값, SIMULATED는 시연·모의 계산용으로 만든 값이다.
    private final String data_source;

    // 이 기록을 처음 저장한 서버 시각이다.
    // 소비일과 등록일은 다를 수 있으며, 소비량을 수정해도 최초 등록 시각은 유지된다.
    private final LocalDateTime created_at;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public FarmDailyConsumptionResponse(
            Long consumption_id,
            Long farm_id,
            Long product_id,
            LocalDate usage_date,
            BigDecimal consumed_kg,
            String data_source,
            LocalDateTime created_at
    ) {
        this.consumption_id = consumption_id;
        this.farm_id = farm_id;
        this.product_id = product_id;
        this.usage_date = usage_date;
        this.consumed_kg = consumed_kg;
        this.data_source = data_source;
        this.created_at = created_at;
    }

    @JsonProperty("consumption_id")
    public Long consumption_id() {
        return consumption_id;
    }

    @JsonProperty("farm_id")
    public Long farm_id() {
        return farm_id;
    }

    @JsonProperty("product_id")
    public Long product_id() {
        return product_id;
    }

    @JsonProperty("usage_date")
    public LocalDate usage_date() {
        return usage_date;
    }

    @JsonProperty("consumed_kg")
    public BigDecimal consumed_kg() {
        return consumed_kg;
    }

    @JsonProperty("data_source")
    public String data_source() {
        return data_source;
    }

    @JsonProperty("created_at")
    public LocalDateTime created_at() {
        return created_at;
    }
}
