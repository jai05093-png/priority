package min.boot.priority.farmdailyconsumption;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;

import java.util.List;

// Spring MVC에서 이 클래스를 HTTP 요청 처리용 Controller로 등록한다.
// 메서드에서 반환한 응답 DTO나 목록은 JSON으로 변환된다.
@RestController
// 이 클래스의 모든 API 주소는 /api/farm-daily-consumptions로 시작한다.
@RequestMapping("/api/farm-daily-consumptions")
public class FarmDailyConsumptionController {

    // 사업자 소속, 날짜, 소비량 같은 업무 규칙은 Service에서 검증한다.
    private final FarmDailyConsumptionService service;

    // PATCH 요청의 JSON을 이 엔드포인트에 맞는 설정으로 읽는 객체다.
    // 요청할 때마다 만들 필요가 없으므로 생성자에서 한 번 준비한다.
    private final ObjectReader patchReader;
    // Spring이 필요한 객체를 생성자로 전달한다.
    public FarmDailyConsumptionController(FarmDailyConsumptionService service, ObjectMapper mapper) {
        // JSON을 JsonNode 트리로 읽는다.
        // 소수 숫자는 BigDecimal로 읽어, 수량 검증 전에 부동소수점 반올림으로 값이 달라지는 것을 막는다.
        // JSON 값 하나를 읽고도 뒤에 토큰이 남으면 잘못된 본문으로 처리한다.
        // reader에 설정하는 옵션이므로 앱 전체의 ObjectMapper 설정을 바꾸지 않는다.
        this.patchReader = mapper.readerFor(JsonNode.class)
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.service = service;
    }

    // R 목록 조회 | GET /api/farm-daily-consumptions
    // 현재 사업자 소속 기록의 조회 조건과 정렬은 Service와 Repository에서 처리한다.
    // 결과는 JSON 배열로 반환되며, 기록이 없으면 빈 배열 []이다.
    @GetMapping
    public List<FarmDailyConsumptionResponse> findAll() {
        return service.findAll();
    }

    // R 상세 조회 | GET /api/farm-daily-consumptions/{consumption_id}
    // @PathVariable이 주소에서 소비 기록의 기본키를 꺼내 Long으로 변환한다.
    // 이 ID는 농가 ID나 상품 ID와 구분된다.
    @GetMapping("/{consumption_id}")
    public FarmDailyConsumptionResponse findById(@PathVariable("consumption_id") Long consumption_id) {
        return service.findById(consumption_id);
    }

    // U 수정 | PATCH /api/farm-daily-consumptions/{consumption_id}
    // consumes는 이 메서드가 application/json 요청 본문을 받도록 지정한다.
    // @RequestBody String으로 본문을 먼저 받은 뒤, 위에서 설정한 reader로 직접 읽는다.
    @PatchMapping(path = "/{consumption_id}", consumes = "application/json")
    public FarmDailyConsumptionResponse update(@PathVariable("consumption_id") Long consumption_id,
                                               @RequestBody String body) {
        JsonNode request;
        try {
            // JsonNode를 통해 Service가 필드 생략과 명시적 null을 구분할 수 있다.
            request = patchReader.readValue(body);
        } catch (JacksonException exception) {
            // JSON 문법이 잘못됐거나 뒤에 다른 JSON 값이 붙어 있으면 400으로 처리한다.
            // Service를 호출하기 전이므로 이 요청으로 소비 기록은 변경되지 않는다.
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON.", exception);
        }

        // JSON으로 읽을 수 있어도 날짜나 수량이 업무 규칙에 맞는지는 Service가 판단한다.
        return service.update(consumption_id, request);
    }

    // D 삭제 | DELETE /api/farm-daily-consumptions/{consumption_id}
    // Service가 사업자 소속을 확인해 해당 소비 기록을 삭제한다.
    // 성공하면 HTTP 204를 반환하며 응답 본문은 없다.
    @DeleteMapping("/{consumption_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("consumption_id") Long consumption_id) {
        service.delete(consumption_id);
    }

    // C 등록 | POST /api/farm-daily-consumptions
    // 받을 항목이 정해져 있으므로 Spring이 본문을 FarmDailyConsumptionRequest로 변환한다.
    // 저장에 성공하면 HTTP 201과 생성된 소비 기록을 반환한다.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FarmDailyConsumptionResponse create(@RequestBody FarmDailyConsumptionRequest request) {
        return service.create(request);
    }
}