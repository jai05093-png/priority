package min.boot.priority.lot;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

// C 등록 요청 DTO
// 생성자와 접근 메서드를 직접 선언한다.
// 예를 들어 Service에서는 request.product_id()로 상품 ID를 읽는다.
// 필드명은 기존 JSON 이름과 맞추기 위해 snake_case로 유지한다.
public final class LotRequest {
    // 이 LOT가 속할 상품의 ID다. 등록할 때 반드시 필요하다.
    // Long은 null을 표현할 수 있어 Service가 누락 여부를 검사할 수 있다.
    // Service는 현재 사업자 소속의 활성 한우 상품인지 확인한다.
    private final Long product_id;

    // 담당자가 라벨에서 확인하거나 직접 입력하는 제조 단위 번호다.
    // Service가 앞뒤 공백을 제거하고 빈 값인지, 50자를 넘는지 검사한다.
    // 같은 상품에 같은 LOT 번호가 이미 있으면 DB 유일 제약조건이 중복을 막는다.
    private final String lot_number;

    // 유통기한은 필수값이다. "2027-02-22" 같은 YYYY-MM-DD 문자열로 받는다.
    // Service가 형식과 실제 달력 날짜를 검사한 뒤 LocalDate로 변환한다.
    private final String expires_on;

    // 제조일은 선택값이다. 생략하면 null로 전달될 수 있다.
    // 입력했다면 유통기한보다 늦을 수 없다. 두 날짜가 같으면 허용된다.
    private final String manufactured_on;

    // JSON 키를 생성자 매개변수에 연결한다.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public LotRequest(
            @JsonProperty("product_id") Long product_id,
            @JsonProperty("lot_number") String lot_number,
            @JsonProperty("expires_on") String expires_on,
            @JsonProperty("manufactured_on") String manufactured_on
    ) {
        this.product_id = product_id;
        this.lot_number = lot_number;
        this.expires_on = expires_on;
        this.manufactured_on = manufactured_on;
    }

    public Long product_id() {
        return product_id;
    }

    public String lot_number() {
        return lot_number;
    }

    public String expires_on() {
        return expires_on;
    }

    public String manufactured_on() {
        return manufactured_on;
    }
}
