package min.boot.priority.stockmovement;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 재고 증감 기록을 조회하거나 새 원장 기록을 추가하는 요청을 받는다.
 * 요청값 검증과 재고 원장 처리는 StockMovementService에 맡긴다.
 */
@RestController
@RequestMapping("/api/stock-movements")
public class StockMovementController {

    private final StockMovementService service;
    // Spring이 필요한 객체를 생성자로 전달한다.
    public StockMovementController(StockMovementService service) {
        this.service = service;
    }

    // R 목록 조회. GET /api/stock-movements
    @GetMapping
    public List<StockMovementResponse> findAll() {
        // 서비스가 반환한 재고 증감 기록 목록을 JSON 배열로 응답한다.
        return service.findAll();
    }

    // R 상세 조회. GET /api/stock-movements/{movement_id}
    @GetMapping("/{movement_id}")
    public StockMovementResponse findById(@PathVariable("movement_id") Long movement_id) {
        // URL에서 재고 이동 기록의 기본키를 읽는다.
        return service.findById(movement_id);
    }

    // C 등록. POST /api/stock-movements
    @PostMapping
    public ResponseEntity<StockMovementResponse> create(@RequestBody StockMovementRequest request) {
        // JSON 본문을 등록 요청 객체로 받고, 서비스 결과에 따라 응답 상태를 정한다.
        return registrationResponse(service.create(request));
    }

    // U 정정. POST /api/stock-movements/{movement_id}/corrections
    @PostMapping("/{movement_id}/corrections")
    public ResponseEntity<StockMovementResponse> correct(@PathVariable("movement_id") Long movement_id,
                                                         @RequestBody StockMovementCorrectionRequest request) {
        // URL의 movement_id는 정정 기준이 되는 원본 기록의 ID다.
        // 서비스가 원본을 보존하고 정정 내용을 새 원장 행으로 기록한다.
        return registrationResponse(service.correct(movement_id, request));
    }

    // D 취소. POST /api/stock-movements/{movement_id}/reversals
    @PostMapping("/{movement_id}/reversals")
    public ResponseEntity<StockMovementResponse> reverse(@PathVariable("movement_id") Long movement_id,
                                                         @RequestBody StockMovementReversalRequest request) {
        // 원본 증감 효과를 상쇄하는 새 기록을 만들도록 서비스에 요청한다.
        return registrationResponse(service.reverse(movement_id, request));
    }

    // C·U·D 공통. 서비스 결과를 HTTP 상태 코드와 응답 본문으로 변환한다.
    private ResponseEntity<StockMovementResponse> registrationResponse(StockMovementService.RegistrationResult result) {
        // 새 행이 생성되면 201, 서비스가 기존 기록을 반환하면 200으로 응답한다.
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.movement());
    }
}