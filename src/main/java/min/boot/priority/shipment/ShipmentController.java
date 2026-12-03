package min.boot.priority.shipment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * 출고의 등록·조회·취소·삭제 요청을 받는다.
 * @RequestMapping은 모든 메서드가 공유하는 URL 경로를 지정한다.
 * @RestController는 반환된 응답 객체를 HTTP 응답 본문에 담는다.
 */
@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    // 출고 상태 확인, 요청값 검증, 저장소 호출은 ShipmentService에서 담당한다.
    private final ShipmentService service;
    // Spring이 필요한 객체를 생성자로 전달한다.
    public ShipmentController(ShipmentService service) {
        this.service = service;
    }

    // R 목록 조회. GET /api/shipments
    @GetMapping
    public List<ShipmentReadResponse> findAll() {
        // 서비스가 반환한 출고 목록을 JSON 배열로 응답한다.
        return service.findAll();
    }

    // R 상세 조회. GET /api/shipments/{shipment_id}
    @GetMapping("/{shipment_id}")
    public ShipmentReadResponse findById(@PathVariable("shipment_id") Long shipment_id) {
        // @PathVariable은 URL에 들어온 출고 기본키를 Long으로 변환한다.
        return service.findById(shipment_id);
    }

    // U 취소. PATCH /api/shipments/{shipment_id}
    @PatchMapping(path = "/{shipment_id}", consumes = "application/json")
    public ShipmentReadResponse cancel(@PathVariable("shipment_id") Long shipment_id,
                                       @RequestBody JsonNode request) {
        // URL의 ID로 대상 출고를 지정하고, JSON 본문은 JsonNode로 받는다.
        // 취소 요청의 필드와 해당 출고의 취소 가능 여부는 서비스에서 확인한다.
        return service.cancel(shipment_id, request);
    }

    // D 삭제. DELETE /api/shipments/{shipment_id}
    @DeleteMapping("/{shipment_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("shipment_id") Long shipment_id) {
        // 삭제 가능 여부와 실제 삭제는 서비스에서 처리한다.
        // 정상 완료되면 HTTP 204를 반환하며 응답 본문은 비어 있다.
        service.delete(shipment_id);
    }

    // C 등록. POST /api/shipments
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentResponse create(@RequestBody ShipmentRequest request) {
        // Spring이 요청 JSON을 ShipmentRequest로 변환한다.
        // 등록에 성공하면 HTTP 201과 함께 서비스가 만든 등록 결과를 반환한다.
        return service.create(request);
    }
}