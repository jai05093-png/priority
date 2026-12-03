package min.boot.priority.lot;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

import java.util.List;

// Spring MVC가 이 클래스를 HTTP 요청을 처리하는 Controller로 등록한다.
// 메서드가 반환한 LotResponse나 목록은 JSON 응답으로 변환된다.
@RestController
// 이 클래스의 모든 API 주소는 /api/lots로 시작한다.
// 예를 들어 "/{lot_id}"를 붙이면 전체 주소는 /api/lots/{lot_id}다.
@RequestMapping("/api/lots")
public class LotController {

    // 상품의 사업자 소속, 날짜와 차단 사유, 삭제 가능 여부는 Service가 판단한다.
    private final LotService service;
    // final이므로 생성자에서 받은 서비스 참조를 다른 객체로 바꿀 수 없다.
    // Spring이 필요한 객체를 생성자로 전달한다.
    public LotController(LotService service) {
        this.service = service;
    }

    // R 목록 조회 | GET /api/lots
    // 현재 사업자의 한우 상품에 연결된 LOT를 조회한다.
    // Service와 Repository가 조회 범위와 정렬을 처리한다.
    // 조회 결과는 JSON 배열이며, LOT가 없으면 빈 배열 []이 반환된다.
    @GetMapping
    public List<LotResponse> findAll() {
        return service.findAll();
    }

    // R 상세 조회 | GET /api/lots/{lot_id}
    // @PathVariable은 URL에 들어 있는 lot_id를 꺼내 Long으로 변환한다.
    // 이 값은 Oracle이 발급한 숫자 기본키다. 사람이 읽는 lot_number와 구분한다.
    // LOT가 없거나 조회 범위 밖이면 Service에서 404로 처리한다.
    @GetMapping("/{lot_id}")
    public LotResponse findById(@PathVariable("lot_id") Long lot_id) {
        return service.findById(lot_id);
    }

    // U 수정 | PATCH /api/lots/{lot_id}
    // URL의 lot_id로 수정 대상을 정하고, 본문의 JSON으로 바꿀 값을 전달한다.
    // consumes는 요청 본문을 application/json으로 받겠다는 설정이다.
    // JsonNode를 사용하면 Service가 필드 생략과 명시적 null을 구분할 수 있다.
    @PatchMapping(path = "/{lot_id}", consumes = "application/json")
    public LotResponse update(@PathVariable("lot_id") Long lot_id, @RequestBody JsonNode request) {
        // 예를 들어 제조일을 생략하면 기존 값을 유지한다.
        // manufactured_on에 명시적 null을 보내면 그 값은 지울 수 있다.
        // 날짜의 순서와 품질 상태·차단 사유의 조합은 Service에서 검증한다.
        return service.update(lot_id, request);
    }

    // D 삭제 | DELETE /api/lots/{lot_id}
    // Service가 입고·출고·재고 원장에서 이 LOT를 참조하는지 확인한다.
    // 참조 이력이 있으면 409로 처리하고, 삭제에 성공하면 본문 없이 204를 응답한다.
    @DeleteMapping("/{lot_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("lot_id") Long lot_id) {
        service.delete(lot_id);
    }

    // C 등록 | POST /api/lots
    // @RequestBody가 JSON 본문을 LotRequest로 변환한다.
    // Service가 상품과 LOT 번호·날짜를 확인하고 엔티티를 저장한다.
    // 성공하면 201과 함께 Oracle이 발급한 lot_id가 담긴 응답을 반환한다.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LotResponse create(@RequestBody LotRequest request) {
        return service.create(request);
    }
}