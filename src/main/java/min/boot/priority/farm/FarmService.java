package min.boot.priority.farm;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Set;

// Spring이 이 클래스를 서비스 객체로 등록한다.
@Service
public class FarmService {

    // PATCH 요청에서 수정할 수 있는 JSON 필드명만 모아 둔다.
    // 예를 들어 business_id나 is_active가 들어오면 일반 수정 요청을 거부한다.
    // Set.of()로 만든 목록은 실행 중에 항목을 추가하거나 삭제할 수 없다.
    private static final Set<String> EDITABLE_FIELDS = Set.of(
            "farm_name", "contact_number", "address", "delivery_lead_days"
    );

    // Oracle에서 농가와 사업자 정보를 확인할 때 사용하는 Repository다.
    private final FarmRepository farmRepository;

    // 현재 개발 서버에서 조회·등록·수정·비활성화에 사용할 사업자 ID다.
    private final Long business_id;
    // 현재는 이 설정으로 사업자를 선택한다. 로그인 계정으로 사업자를 결정하는 연동은 별도다.
    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public FarmService(FarmRepository farmRepository, @Value("${app.farm.business-id}") Long business_id) {
        this.farmRepository = farmRepository;
        this.business_id = business_id;
    }

    // C 등록
    // 입력 검증 → 사업자 확인 → Farm 생성 → 저장 → 응답 변환 순서로 처리한다.
    // @Transactional은 이 메서드의 DB 작업을 하나의 트랜잭션으로 묶는다.
    @Transactional
    public FarmResponse create(FarmRequest request) {
        // 앞뒤 공백과 길이를 확인한다. 공백만 들어온 값은 normalize()에서 null이 된다.
        String farm_name = normalize(request.farm_name(), "farm_name", 100);
        if (farm_name == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "farm_name is required.");
        }

        // 연락처와 주소는 선택값이므로 normalize()가 반환한 null도 허용한다.
        String contact_number = normalize(request.contact_number(), "contact_number", 30);
        String address = normalize(request.address(), "address", 255);

        // 등록 DTO의 Integer는 null을 표현할 수 있다. 값이 없으면 0일을 적용한다.
        int delivery_lead_days = request.delivery_lead_days() == null ? 0 : request.delivery_lead_days();
        if (delivery_lead_days < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "delivery_lead_days must be zero or higher.");
        }

        // FarmRepository가 FarmQueries에서 물려받은 메서드다.
        // FarmQueriesImpl이 Oracle에서 해당 사업자가 활성 상태인지 확인한다.
        // 서버에 설정된 사업자를 사용할 수 없으면 농가를 저장하기 전에 503으로 중단한다.
        if (farmRepository.countActiveBusiness(business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Development business is unavailable.");
        }

        // Farm 생성자는 신규 농가를 활성 상태로 만들고 등록 시각을 기록한다.
        // save()로 저장한 결과를 화면에 반환할 FarmResponse로 변환한다.
        Farm farm = new Farm(business_id, farm_name, contact_number, address, delivery_lead_days);
        return farmRepository.save(farm).toResponse();
    }

    // R 목록 조회
    // readOnly는 이 트랜잭션이 조회 용도임을 나타내는 힌트다.
    @Transactional(readOnly = true)
    public List<FarmResponse> findAll() {
        // Repository 메서드 이름에 사업자 조건과 농가 ID 오름차순 정렬이 들어 있다.
        // Farm::toResponse는 각각의 Farm에 toResponse()를 호출한다는 뜻이다.
        // 마지막 toList()가 변환 결과를 List<FarmResponse>로 모은다.
        return farmRepository.findAllByBusinessIdOrderByFarmIdAsc(business_id).stream()
                .map(Farm::toResponse)
                .toList();
    }

    // R 상세 조회
    @Transactional(readOnly = true)
    public FarmResponse findById(Long farm_id) {
        // 농가 ID와 사업자 ID가 모두 일치해야 조회된다.
        // 일치하는 농가가 있으면 map()이 응답으로 변환하고, 없으면 orElseThrow()가 404를 반환하도록 한다.
        // 다른 사업자의 농가를 요청한 경우에도 같은 404 응답을 사용한다.
        return farmRepository.findByFarmIdAndBusinessId(farm_id, business_id)
                .map(Farm::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Farm not found."));
    }

    // U 수정
    // PATCH는 요청에 들어온 필드만 바꾼다. 생략된 필드는 DB에서 읽은 값으로 유지한다.
    @Transactional
    public FarmResponse update(Long farm_id, JsonNode request) {
        // JSON 객체가 아니거나, {}처럼 비어 있거나,
        // 수정 허용 목록에 없는 필드가 하나라도 포함되면 400으로 처리한다.
        if (!request.isObject() || request.isEmpty() || !EDITABLE_FIELDS.containsAll(request.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send one or more editable farm fields.");
        }

        // Repository의 @Lock이 현재 사업자 소속의 농가 행에 쓰기 잠금을 건다.
        // 잠금을 얻은 뒤 현재 값을 읽어야 동시 수정 시 생략된 필드를 오래된 값으로 덮어쓰지 않는다.
        Farm farm = farmRepository.findForUpdateByFarmIdAndBusinessId(farm_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Farm not found."));

        // 기존 값은 생략된 필드를 채우는 데 사용한다.
        // 필수값인 농가명은 null이나 공백으로 지울 수 없다.
        FarmResponse current = farm.toResponse();
        String farm_name = patchText(request, "farm_name", current.farm_name(), 100);
        if (farm_name == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "farm_name is required.");
        }

        // 선택값은 생략하면 유지하고, 명시적으로 null을 보내면 지운다.
        String contact_number = patchText(request, "contact_number", current.contact_number(), 30);
        String address = patchText(request, "address", current.address(), 255);

        // 우선 기존 소요일을 사용한다. 요청에 값이 있으면 타입과 범위를 확인한 뒤 바꾼다.
        int delivery_lead_days = current.delivery_lead_days();
        JsonNode leadDays = request.get("delivery_lead_days");
        if (leadDays != null) {
            // 정수형 JSON 숫자이면서 Java int 범위 안에 있어야 하고, 음수일 수 없다.
            // 문자열 "2", 소수 2.5, 명시적 null은 모두 이 조건을 통과하지 못한다.
            if (!leadDays.isIntegralNumber() || !leadDays.canConvertToInt() || leadDays.intValue() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "delivery_lead_days must be a nonnegative integer.");
            }
            delivery_lead_days = leadDays.intValue();
        }

        // 조회한 Farm은 현재 트랜잭션에서 JPA가 관리하고 있다.
        // Farm.update()로 필드를 바꾸면 JPA가 변경을 감지해 커밋 전에 DB에 반영한다.
        // 그래서 여기서는 save()를 다시 호출하지 않는다.
        farm.update(farm_name, contact_number, address, delivery_lead_days);
        return farm.toResponse();
    }

    // D 비활성화
    // 주문이 참조하는 농가 행을 유지하고, Farm에서 활성 상태만 N으로 바꾼다.
    @Transactional
    public void deactivate(Long farm_id) {
        // 수정 작업과 같은 잠금 조회를 사용해, 같은 농가의 수정과 비활성화가 동시에 값을 바꾸지 않게 한다.
        Farm farm = farmRepository.findForUpdateByFarmIdAndBusinessId(farm_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Farm not found."));

        // 이미 비활성이면 Farm.deactivate()는 값과 시각을 그대로 둔다.
        // 응답 본문 없이 204를 보내는 규칙은 FarmController에 있다.
        farm.deactivate();
    }

    // PATCH의 문자열 필드를 읽는다. 필드마다 유지·삭제·변경 중 어떤 요청인지 구분한다.
    private String patchText(JsonNode request, String field, String currentValue, int maxLength) {
        JsonNode value = request.get(field);

        // JSON에 이 필드 자체가 없으면 get()이 Java의 null을 반환한다.
        if (value == null) {
            return currentValue;
        }

        // 필드가 있고 값이 JSON null이면, 그 값을 지우라는 요청으로 해석한다.
        // 필수 필드에서 null을 허용할지는 이 메서드를 호출한 쪽에서 판단한다.
        if (value.isNull()) {
            return null;
        }

        // 주소나 연락처에 숫자·객체 같은 타입을 보내면 400으로 처리한다.
        if (!value.isString()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a string.");
        }
        return normalize(value.asString(), field, maxLength);
    }

    // 등록과 수정에서 공통으로 사용하는 문자열 정리와 길이 검사다.
    private String normalize(String value, String field, int maxLength) {
        // 입력이 없거나 공백뿐이면 저장할 문자열이 없는 것으로 처리한다.
        if (value == null || value.isBlank()) {
            return null;
        }

        // strip()은 앞뒤 공백을 제거한다. 길이는 정리된 값으로 검사한다.
        // codePointCount()는 Java 문자열의 UTF-16 코드 단위 수 대신 유니코드 코드 포인트 수를 센다.
        String trimmed = value.strip();
        if (trimmed.codePointCount(0, trimmed.length()) > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is too long.");
        }
        return trimmed;
    }
}