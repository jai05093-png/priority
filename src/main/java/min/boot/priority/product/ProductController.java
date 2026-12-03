package min.boot.priority.product;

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
 * 상품의 등록·조회·수정·비활성화 요청을 받는다.
 * @RequestMapping은 모든 메서드의 공통 경로를 지정한다.
 * @RestController는 반환된 응답 객체를 HTTP 응답 본문에 담는다.
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    // 상품의 업무 규칙 적용과 저장소 호출은 ProductService에서 담당한다.
    private final ProductService service;

    // PATCH 본문을 JsonNode로 읽을 때 사용하는 전용 객체다.
    private final ObjectReader patchReader;

    // Spring이 필요한 객체를 생성자로 전달한다.
    public ProductController(ProductService service, ObjectMapper mapper) {
        // Spring이 관리하는 ObjectMapper에서 PATCH에 필요한 읽기 설정을 만든다.
        this.patchReader = mapper.readerFor(JsonNode.class)
                // 포장 중량이나 안전재고에 들어온 JSON 소수를 BigDecimal로 읽는다.
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                // 첫 JSON 값을 읽은 뒤 추가 토큰이 있으면 파싱 오류로 처리한다.
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.service = service;
    }

    // R 목록 조회. GET /api/products
    @GetMapping
    public List<ProductResponse> findAll() {
        // 서비스가 반환한 상품 목록을 JSON 배열로 응답한다.
        return service.findAll();
    }

    // R 상세 조회. GET /api/products/{product_id}
    @GetMapping("/{product_id}")
    public ProductResponse findById(@PathVariable("product_id") Long product_id) {
        // @PathVariable이 URL의 상품 기본키를 읽고 Long으로 변환한다.
        return service.findById(product_id);
    }

    // U 부분 수정. PATCH /api/products/{product_id}
    @PatchMapping(path = "/{product_id}", consumes = "application/json")
    public ProductResponse update(@PathVariable("product_id") Long product_id, @RequestBody String body) {
        // 본문을 문자열로 받아 생성자에서 설정한 PATCH 전용 규칙으로 읽는다.
        JsonNode request;
        try {
            request = patchReader.readValue(body);
        } catch (JacksonException exception) {
            // JSON 문법이 잘못됐거나 뒤에 추가 토큰이 있으면 400으로 처리한다.
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON.", exception);
        }

        // 수정할 상품 ID와 파싱한 본문을 전달한다.
        // 어떤 필드를 바꿀 수 있는지와 입력값이 유효한지는 서비스에서 확인한다.
        return service.update(product_id, request);
    }

    // D 비활성화. DELETE /api/products/{product_id}
    @DeleteMapping("/{product_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable("product_id") Long product_id) {
        // 서비스에 비활성화를 요청한다. 정상 완료되면 본문 없이 HTTP 204를 반환한다.
        service.deactivate(product_id);
    }

    // C 등록. POST /api/products
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@RequestBody ProductRequest request) {
        // Spring이 등록 JSON을 ProductRequest로 변환한다.
        // 등록에 성공하면 HTTP 201과 함께 생성된 상품 정보를 반환한다.
        return service.create(request);
    }
}