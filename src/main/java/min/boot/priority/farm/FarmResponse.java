package min.boot.priority.farm;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

// 농가 등록·조회·수정이 끝난 뒤 API 응답으로 보낼 항목을 정의한다.
// 생성자와 접근 메서드를 직접 선언한다.
// 예를 들어 Java에서 응답의 농가 ID를 읽으려면 response.farm_id()를 호출한다.
// Spring은 Controller가 반환한 이 객체를 JSON으로 변환한다.
public final class FarmResponse {
    // Oracle에서 발급한 농가 기본키다.
    // 화면에서 이 농가의 상세 조회나 수정 주소를 만들 때 사용한다.
    private final Long farm_id;

    // 농가가 소속된 사업자의 ID다.
    // 서버가 확인한 소속을 응답에 담는다. 농가 등록 요청에서 받는 값은 아니다.
    private final Long business_id;

    // 아래 세 항목은 농가 화면에 표시할 기본 정보다.
    // 연락처와 주소는 선택 입력이므로 저장된 값이 없으면 null일 수 있다.
    private final String farm_name;
    private final String contact_number;
    private final String address;

    // 농가까지 납품하는 데 걸리는 일수다.
    // 등록 단계에서 생략하면 서비스가 0으로 저장하므로 응답에서는 int로 받는다.
    // React의 납품 추천 계산에서는 출고 판단 기한을 구할 때 사용한다.
    private final int delivery_lead_days;

    // Y는 활성, N은 비활성이다.
    // 비활성화된 농가도 조회할 수 있으므로 화면은 이 값으로 상태를 구분한다.
    private final String is_active;

    // 농가가 처음 등록된 시각이다. 수정 시각은 현재 응답 항목에 포함되지 않는다.
    private final LocalDateTime created_at;

    // 호출부에서 받은 값을 응답 필드에 담는다.
    public FarmResponse(
            Long farm_id,
            Long business_id,
            String farm_name,
            String contact_number,
            String address,
            int delivery_lead_days,
            String is_active,
            LocalDateTime created_at
    ) {
        this.farm_id = farm_id;
        this.business_id = business_id;
        this.farm_name = farm_name;
        this.contact_number = contact_number;
        this.address = address;
        this.delivery_lead_days = delivery_lead_days;
        this.is_active = is_active;
        this.created_at = created_at;
    }

    @JsonProperty("farm_id")
    public Long farm_id() {
        return farm_id;
    }

    @JsonProperty("business_id")
    public Long business_id() {
        return business_id;
    }

    @JsonProperty("farm_name")
    public String farm_name() {
        return farm_name;
    }

    @JsonProperty("contact_number")
    public String contact_number() {
        return contact_number;
    }

    @JsonProperty("address")
    public String address() {
        return address;
    }

    @JsonProperty("delivery_lead_days")
    public int delivery_lead_days() {
        return delivery_lead_days;
    }

    @JsonProperty("is_active")
    public String is_active() {
        return is_active;
    }

    @JsonProperty("created_at")
    public LocalDateTime created_at() {
        return created_at;
    }
}
