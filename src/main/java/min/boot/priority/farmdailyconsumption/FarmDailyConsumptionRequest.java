package min.boot.priority.farmdailyconsumption;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

// C 등록 요청 DTO
// Controller의 @RequestBody가 JSON 본문을 이 DTO로 변환한다.
// 생성자와 접근 메서드를 직접 선언한다.
// 예를 들어 Service에서는 request.consumed_kg()으로 소비량을 읽는다.
public final class FarmDailyConsumptionRequest {
    // 어느 농가가 사료를 소비했는지 지정한다.
    // Long은 null을 표현할 수 있으므로, 누락하면 Service의 필수값 검사에 걸린다.
    private final Long farm_id;

    // 어떤 사료를 소비했는지 지정한다.
    // Service는 이 상품과 위 농가가 모두 현재 사업자 소속이고 활성 상태인지 확인한다.
    private final Long product_id;

    // 실제 소비가 발생한 날짜다. JSON에서는 "2026-12-01"처럼 문자열로 받는다.
    // Service가 YYYY-MM-DD 형식과 실제 달력 날짜를 검증하고 LocalDate로 변환한다.
    private final String usage_date;

    // kg 단위 소비량이다. BigDecimal은 87.25 같은 십진수 수량을 정확히 다룬다.
    // Service에서 0 이상이고 유효한 소수 자릿수가 두 자리 이내인지 확인한다.
    // 0kg은 그날 소비하지 않았다고 남긴 유효한 기록이다.
    private final BigDecimal consumed_kg;

    // 소비 기록의 출처다. REPORTED는 보고된 값, SIMULATED는 시뮬레이션 값이다.
    // Service가 두 값 중 하나인지 확인한다.
    private final String data_source;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public FarmDailyConsumptionRequest(
            @JsonProperty("farm_id") Long farm_id,
            @JsonProperty("product_id") Long product_id,
            @JsonProperty("usage_date") String usage_date,
            @JsonProperty("consumed_kg") BigDecimal consumed_kg,
            @JsonProperty("data_source") String data_source
    ) {
        this.farm_id = farm_id;
        this.product_id = product_id;
        this.usage_date = usage_date;
        this.consumed_kg = consumed_kg;
        this.data_source = data_source;
    }

    public Long farm_id() {
        return farm_id;
    }

    public Long product_id() {
        return product_id;
    }

    public String usage_date() {
        return usage_date;
    }

    public BigDecimal consumed_kg() {
        return consumed_kg;
    }

    public String data_source() {
        return data_source;
    }
}
