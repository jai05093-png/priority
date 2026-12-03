package min.boot.priority.farm;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

import java.util.List;

// Spring MVC가 이 클래스를 HTTP 요청을 처리하는 Controller로 등록한다.
// 메서드가 반환한 FarmResponse나 목록은 HTTP 응답 본문의 JSON으로 변환된다.
@RestController
// 아래 메서드의 주소는 모두 /api/farms로 시작한다.
// 예를 들어 @GetMapping("/{farm_id}")의 전체 주소는 /api/farms/{farm_id}다.
@RequestMapping("/api/farms")
public class FarmController {

    // 농가 입력값 검증, 사업자 소속 확인, 저장·수정은 FarmService에 맡긴다.
    // final이므로 생성자에서 받은 서비스 참조를 이후에 다른 객체로 바꿀 수 없다.
    private final FarmService farmService;
    // Spring이 필요한 객체를 생성자로 전달한다.
    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    // C 등록 | POST /api/farms
    // @RequestBody는 요청 본문의 JSON을 FarmRequest 객체로 변환한다.
    // 입력값 검증과 저장이 성공하면 생성된 농가 정보와 HTTP 201을 반환한다.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FarmResponse create(@RequestBody FarmRequest request) {
        return farmService.create(request);
    }

    // R 목록 조회 | GET /api/farms
    // 조회 범위는 Service와 Repository에서 현재 사업자 소속으로 제한한다.
    // List<FarmResponse>는 JSON 배열로 반환되며, 결과가 없으면 빈 배열 []이다.
    @GetMapping
    public List<FarmResponse> findAll() {
        return farmService.findAll();
    }

    // U 수정 | PATCH /api/farms/{farm_id}
    // @PathVariable은 주소에서 수정할 농가 ID를 꺼낸다.
    // JsonNode는 전달된 JSON 필드를 그대로 읽을 수 있어,
    // Service에서 필드 생략과 명시적인 null을 구분할 수 있다.
    @PatchMapping("/{farm_id}")
    public FarmResponse update(@PathVariable("farm_id") Long farm_id, @RequestBody JsonNode request) {
        return farmService.update(farm_id, request);
    }

    // D 비활성화 | DELETE /api/farms/{farm_id}
    // Service를 거쳐 Farm의 isActive를 N으로 바꿔 기존 주문의 농가 참조를 유지한다.
    // 성공하면 void와 @ResponseStatus에 의해 응답 본문 없이 HTTP 204를 반환한다.
    @DeleteMapping("/{farm_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable("farm_id") Long farm_id) {
        farmService.deactivate(farm_id);
    }

    // R 상세 조회 | GET /api/farms/{farm_id}
    // 목록 조회와 HTTP 방식은 같다. 주소에 ID가 있으면 상세 조회가 실행된다.
    // 현재 사업자 소속의 농가 한 건을 찾으면 HTTP 200과 농가 정보를 반환한다.
    @GetMapping("/{farm_id}")
    public FarmResponse findById(@PathVariable("farm_id") Long farm_id) {
        return farmService.findById(farm_id);
    }
}