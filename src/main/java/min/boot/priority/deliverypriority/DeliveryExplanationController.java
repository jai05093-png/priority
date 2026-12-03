package min.boot.priority.deliverypriority;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;

@RestController
public class DeliveryExplanationController {
    private final RestClient priorityAi;

    public DeliveryExplanationController(@Value("${app.priority-ai.base-url:http://127.0.0.1:8000}") String baseUrl) {
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(110));
        this.priorityAi = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    // 화면과 동일한 기준일을 넘기고 Python의 설명 응답을 JSON으로 전달한다.
    @GetMapping(path = "/api/delivery-priority/{productId}/items/{orderItemId}/explanation",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> explain(@PathVariable("productId") long productId,
                                          @PathVariable("orderItemId") long orderItemId,
                                          @RequestParam("baseline") LocalDate baseline) {
        try {
            return priorityAi.get()
                    .uri(uri -> uri.path("/recommendations/{productId}/items/{orderItemId}/explanation")
                            .queryParam("source", "oracle")
                            .queryParam("baseline", baseline)
                            .build(productId, orderItemId))
                    .retrieve()
                    .toEntity(String.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "추천 품목을 찾을 수 없습니다.");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI 서버에서 설명을 가져오지 못했습니다.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI 서버 연결을 확인하세요.");
        }
    }

    @PostMapping(path = "/api/delivery-priority/chat", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> chat(@RequestBody String request,
                                       @RequestParam("baseline") LocalDate baseline) {
        try {
            return priorityAi.post()
                    .uri(uri -> uri.path("/chat").queryParam("source", "oracle")
                            .queryParam("baseline", baseline).build())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toEntity(String.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 422) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "질문을 확인하세요.");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "챗봇 응답을 가져오지 못했습니다.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI 서버 연결을 확인하세요.");
        }
    }
}
