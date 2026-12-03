package min.boot.priority.shipmentitem;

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
 * 특정 출고에 속한 품목의 등록·조회·수정·삭제 요청을 받는다.
 * 모든 요청 경로에 부모 출고의 shipment_id가 들어간다.
 * 반환된 응답 객체는 Spring이 JSON 응답으로 변환한다.
 */
@RestController
@RequestMapping("/api/shipments/{shipment_id}/items")
public class ShipmentItemController {

    // 출고 상태와 품목 소속 확인, 입력값 검증, 저장소 호출을 담당하는 서비스다.
    private final ShipmentItemService service;

    // PATCH 요청 본문을 JsonNode로 읽는 데 사용할 전용 설정이다.
    private final ObjectReader patchReader;

    // Spring이 필요한 객체를 생성자로 전달한다.
    public ShipmentItemController(ShipmentItemService service, ObjectMapper mapper) {
        // Spring이 전달한 ObjectMapper에서 PATCH용 JSON 읽기 설정을 만든다.
        this.patchReader = mapper.readerFor(JsonNode.class)
                // 200.50 같은 소수 수량을 BigDecimal로 읽는다.
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                // 첫 JSON 값을 읽은 뒤 추가 토큰이 있으면 파싱 오류로 처리한다.
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.service = service;
    }

    // R 목록 조회. GET /api/shipments/{shipment_id}/items
    @GetMapping
    public List<ShipmentItemResponse> findAll(@PathVariable("shipment_id") Long shipment_id) {
        // URL에서 출고 ID를 꺼내 이 출고에 연결된 품목 목록을 요청한다.
        return service.findAll(shipment_id);
    }

    // R 상세 조회. GET /api/shipments/{shipment_id}/items/{shipment_item_id}
    @GetMapping("/{shipment_item_id}")
    public ShipmentItemResponse findById(@PathVariable("shipment_id") Long shipment_id,
                                         @PathVariable("shipment_item_id") Long shipment_item_id) {
        // 두 ID를 함께 전달해 지정한 출고 아래의 품목 한 건을 조회한다.
        return service.findById(shipment_id, shipment_item_id);
    }

    // U 부분 수정. PATCH /api/shipments/{shipment_id}/items/{shipment_item_id}
    @PatchMapping(path = "/{shipment_item_id}", consumes = "application/json")
    public ShipmentItemResponse update(@PathVariable("shipment_id") Long shipment_id,
                                       @PathVariable("shipment_item_id") Long shipment_item_id,
                                       @RequestBody String body) {
        // 본문을 문자열로 받아 생성자에서 설정한 PATCH용 규칙으로 직접 읽는다.
        JsonNode request;
        try {
            request = patchReader.readValue(body);
        } catch (JacksonException exception) {
            // JSON 문법이 잘못됐거나 추가 토큰이 있으면 서비스 호출 전에 HTTP 400을 반환한다.
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON.", exception);
        }

        // 파싱한 JSON을 두 ID와 함께 넘긴다.
        // 변경할 필드, 수량의 유효성, 해당 품목의 수정 가능 여부는 서비스가 확인한다.
        return service.update(shipment_id, shipment_item_id, request);
    }

    // D 삭제. DELETE /api/shipments/{shipment_id}/items/{shipment_item_id}
    @DeleteMapping("/{shipment_item_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("shipment_id") Long shipment_id,
                       @PathVariable("shipment_item_id") Long shipment_item_id) {
        // 지정한 출고의 품목 한 건을 삭제하도록 요청한다. 성공하면 본문 없이 HTTP 204를 반환한다.
        service.delete(shipment_id, shipment_item_id);
    }

    // C 등록. POST /api/shipments/{shipment_id}/items
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentItemResponse create(@PathVariable("shipment_id") Long shipment_id,
                                       @RequestBody ShipmentItemRequest request) {
        // 출고 ID는 URL에서 읽고, 등록에 필요한 값은 JSON 본문에서 읽는다.
        // 등록에 성공하면 HTTP 201과 함께 생성된 출고 품목 정보를 반환한다.
        return service.create(shipment_id, request);
    }
}