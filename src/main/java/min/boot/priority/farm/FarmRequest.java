package min.boot.priority.farm;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

// C 등록 요청 DTO
// FarmController의 @RequestBody가 등록 요청의 JSON을 이 DTO로 변환한다.
// 생성자와 접근 메서드를 직접 선언한다.
// 예를 들어 Service에서는 request.farm_name()으로 농가명을 읽는다.
public final class FarmRequest {
    // 농가명은 필수 입력이다. 빈 이름과 길이는 FarmService에서 검증한다.
    // 이름을 snake_case로 두어 기존 JSON의 farm_name과 일치시킨다.
    private final String farm_name;

    // 연락처는 선택 입력이다. 전화번호 앞자리의 0과 하이픈을 유지하기 위해 문자열로 받는다.
    private final String contact_number;

    // 주소는 선택 입력이다. 입력하지 않으면 null로 넘어갈 수 있다.
    private final String address;

    // 납품 소요일은 정수로 받는다.
    // Integer는 null을 표현할 수 있어, 값이 없으면 Service가 기본값 0을 적용한다.
    // 음수가 들어오면 Service가 등록을 거부한다.
    private final Integer delivery_lead_days;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public FarmRequest(
            @JsonProperty("farm_name") String farm_name,
            @JsonProperty("contact_number") String contact_number,
            @JsonProperty("address") String address,
            @JsonProperty("delivery_lead_days") Integer delivery_lead_days
    ) {
        this.farm_name = farm_name;
        this.contact_number = contact_number;
        this.address = address;
        this.delivery_lead_days = delivery_lead_days;
    }

    public String farm_name() {
        return farm_name;
    }

    public String contact_number() {
        return contact_number;
    }

    public String address() {
        return address;
    }

    public Integer delivery_lead_days() {
        return delivery_lead_days;
    }
}
