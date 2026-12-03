package min.boot.priority.farmfeedprofile;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;

import java.util.List;

// Spring MVC가 이 클래스를 HTTP 요청을 처리하는 Controller로 등록한다.
// 메서드에서 반환한 응답 DTO와 목록은 JSON으로 변환된다.
@RestController
// 아래 메서드의 API 주소는 모두 /api/farm-feed-profiles로 시작한다.
@RequestMapping("/api/farm-feed-profiles")
public class FarmFeedProfileController {

    // 농가·상품의 소속 확인, 보유량 검증과 저장은 Service에 맡긴다.
    private final FarmFeedProfileService service;

    // PATCH 요청 본문을 JsonNode로 읽을 때 사용하는 Jackson 객체다.
    // 생성자에서 설정해 두고 수정 요청마다 같은 reader를 재사용한다.
    private final ObjectReader patchReader;
    // Spring이 필요한 객체를 생성자로 전달한다.
    public FarmFeedProfileController(FarmFeedProfileService service, ObjectMapper mapper) {
        this.service = service;

        // JSON을 트리 형태로 읽으면 어떤 필드가 들어왔는지 개별적으로 확인할 수 있다.
        // 소수 숫자를 BigDecimal로 읽어 수량 검증 전에 정밀도가 손실되는 것을 막는다.
        // 이 옵션은 PATCH에 쓰는 reader에 적용된다.
        this.patchReader = mapper.readerFor(JsonNode.class)
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
    }

    // R 목록 조회 | GET /api/farm-feed-profiles
    // Service가 현재 사업자 소속의 보유량 기록을 조회한다.
    // Controller가 반환한 List는 JSON 배열이 되며, 기록이 없으면 []를 반환한다.
    @GetMapping
    public List<FarmFeedProfileResponse> findAll() {
        return service.findAll();
    }

    // R 상세 조회 | GET /api/farm-feed-profiles/{profile_id}
    // @PathVariable이 URL에 들어 있는 보유량 기록 ID를 읽어 Long으로 변환한다.
    // profile_id는 보유량 기록의 기본키다. farm_id는 농가, product_id는 상품을 가리킨다.
    @GetMapping("/{profile_id}")
    public FarmFeedProfileResponse findById(@PathVariable("profile_id") Long profile_id) {
        return service.findById(profile_id);
    }

    // U 수정 | PATCH /api/farm-feed-profiles/{profile_id}
    // consumes로 JSON 요청을 받도록 지정하고, 본문은 우선 문자열로 전달받는다.
    // 그래야 위에서 준비한 PATCH 전용 reader로 JSON을 읽을 수 있다.
    @PatchMapping(path = "/{profile_id}", consumes = "application/json")
    public FarmFeedProfileResponse update(@PathVariable("profile_id") Long profile_id, @RequestBody String body) {
        JsonNode request;
        try {
            // 파싱한 JSON 트리에는 각 키의 존재 여부가 남는다.
            // Service는 이를 보고 생략된 필드와 명시적으로 null을 보낸 필드를 구분한다.
            request = patchReader.readValue(body);
        } catch (tools.jackson.core.JacksonException exception) {
            // Jackson이 본문을 읽지 못하면 Service를 호출하기 전에 HTTP 400으로 응답한다.
            // 원래 예외도 전달해 서버에서 파싱 실패 원인을 추적할 수 있게 한다.
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid JSON.", exception);
        }

        // JSON을 읽는 데 성공해도 값이 업무 조건에 맞는지는 Service가 판단한다.
        // 예를 들어 음수 보유량은 정상적인 JSON 숫자지만 등록 가능한 수량은 아니다.
        return service.update(profile_id, request);
    }

    // D 삭제 | DELETE /api/farm-feed-profiles/{profile_id}
    // Service가 사업자 범위를 확인한 뒤 보유량 기록 한 건을 삭제한다.
    // 성공하면 HTTP 204를 반환한다. 응답 본문은 없다.
    @DeleteMapping("/{profile_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("profile_id") Long profile_id) {
        service.delete(profile_id);
    }

    // C 등록 | POST /api/farm-feed-profiles
    // 등록할 항목은 정해져 있으므로 Spring이 JSON을 FarmFeedProfileRequest로 변환한다.
    // 저장에 성공하면 HTTP 201과 생성된 보유량 정보를 반환한다.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FarmFeedProfileResponse create(@RequestBody FarmFeedProfileRequest request) {
        return service.create(request);
    }
}