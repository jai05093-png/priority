package min.boot.priority.order;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * 주문 등록·조회·수정·삭제 요청을 받는 컨트롤러.
 * @RestController는 메서드의 반환값을 HTTP 응답 본문에 담는다.
 * @RequestMapping의 /api/orders는 아래 메서드들이 공통으로 사용하는 URL이다.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    // 주문의 업무 규칙과 DB 처리 흐름은 OrderService에 맡긴다.
    private final OrderService service;
    // Spring이 필요한 객체를 생성자로 전달한다.
    public OrderController(OrderService service) {
        this.service = service;
    }

    // R 목록 조회. GET /api/orders
    @GetMapping
    public List<OrderResponse> findAll() {
        // 서비스가 반환한 주문 목록을 JSON 배열로 응답한다.
        return service.findAll();
    }

    // R 상세 조회. GET /api/orders/{order_id}
    @GetMapping("/{order_id}")
    public OrderResponse findById(@PathVariable("order_id") Long order_id) {
        // @PathVariable은 URL에서 주문 기본키를 꺼내 Long으로 변환한다.
        return service.findById(order_id);
    }

    // U 수정. PATCH /api/orders/{order_id}
    @PatchMapping(path = "/{order_id}", consumes = "application/json")
    public OrderResponse update(@PathVariable("order_id") Long order_id, @RequestBody JsonNode request) {
        // 수정할 주문은 URL의 ID로 지정하고, 바꿀 필드는 JSON 본문으로 받는다.
        // JsonNode를 전달하면 서비스에서 필드 생략과 명시적인 null을 구분할 수 있다.
        return service.update(order_id, request);
    }

    // D 삭제. DELETE /api/orders/{order_id}
    @DeleteMapping("/{order_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("order_id") Long order_id) {
        // 삭제 판단과 처리는 서비스에 맡긴다. 정상 완료 시 본문 없이 204를 반환한다.
        service.delete(order_id);
    }

    // C 등록. POST /api/orders
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@RequestBody OrderRequest request) {
        // Spring이 JSON 본문을 OrderRequest로 변환한다.
        // 등록에 성공하면 HTTP 201과 함께 생성된 주문 정보를 반환한다.
        return service.create(request);
    }
}