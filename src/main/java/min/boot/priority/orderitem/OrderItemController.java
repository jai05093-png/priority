package min.boot.priority.orderitem;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;

import java.util.List;

/**
 * 특정 주문에 속한 품목의 등록·조회·수정·삭제 요청을 받는다.
 * URL에서 주문 ID와 품목 ID를 꺼내고, 요청 본문과 함께 서비스에 전달한다.
 */
@RestController
@RequestMapping("/api/orders/{order_id}/items")
public class OrderItemController {

    // 주문과 품목의 관계 확인, 수량 검증, 저장 등은 서비스에 맡긴다.
    private final OrderItemService service;

    // PATCH 요청의 JSON 본문을 읽는 데 사용하는 전용 설정이다.
    private final ObjectReader patchReader;

    // Spring이 필요한 객체를 생성자로 전달한다.
    public OrderItemController(OrderItemService service, ObjectMapper mapper) {
        // JSON을 필드별로 읽을 수 있는 JsonNode로 변환한다.
        this.patchReader = mapper.readerFor(JsonNode.class)
                // 소수 입력을 BigDecimal로 읽어 kg 수량을 정확하게 다룬다.
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                // 첫 JSON 값을 읽은 뒤 추가 토큰이 있으면 오류로 처리한다.
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.service = service;
    }

    // R 목록 조회. GET /api/orders/{order_id}/items
    @GetMapping
    public List<OrderItemResponse> findAll(@PathVariable("order_id") Long order_id) {
        // URL에서 주문 ID를 꺼내 해당 주문의 품목 목록을 요청한다.
        return service.findAll(order_id);
    }

    // R 상세 조회. GET /api/orders/{order_id}/items/{order_item_id}
    @GetMapping("/{order_item_id}")
    public OrderItemResponse findById(@PathVariable("order_id") Long order_id,
                                      @PathVariable("order_item_id") Long order_item_id) {
        // 주문 ID와 품목 ID를 함께 전달해 해당 주문 아래의 품목 한 건을 조회한다.
        return service.findById(order_id, order_item_id);
    }

    // U 수량 수정. PATCH /api/orders/{order_id}/items/{order_item_id}
    @PatchMapping(path = "/{order_item_id}", consumes = "application/json")
    public OrderItemResponse update(@PathVariable("order_id") Long order_id,
                                    @PathVariable("order_item_id") Long order_item_id,
                                    @RequestBody String body) {
        // 본문을 문자열로 받아 위에서 설정한 PATCH 전용 JSON 읽기 규칙을 적용한다.
        JsonNode request;
        try {
            request = patchReader.readValue(body);
        } catch (JacksonException exception) {
            // JSON 문법이 잘못됐거나 뒤에 추가 토큰이 있으면 서비스 호출 전에 400을 반환한다.
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON.", exception);
        }

        // JSON을 읽는 데 성공하면 수정 필드와 수량 검증은 서비스에 맡긴다.
        return service.update(order_id, order_item_id, request);
    }

    // D 삭제. DELETE /api/orders/{order_id}/items/{order_item_id}
    @DeleteMapping("/{order_item_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("order_id") Long order_id,
                       @PathVariable("order_item_id") Long order_item_id) {
        // 서비스가 대상 품목의 삭제를 완료하면 본문 없이 HTTP 204를 반환한다.
        service.delete(order_id, order_item_id);
    }

    // C 등록. POST /api/orders/{order_id}/items
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderItemResponse create(@PathVariable("order_id") Long order_id, @RequestBody OrderItemRequest request) {
        // 주문 ID는 URL에서, 품목 등록 정보는 JSON 본문에서 읽는다.
        // 등록에 성공하면 HTTP 201과 함께 생성된 품목 정보를 반환한다.
        return service.create(order_id, request);
    }
}