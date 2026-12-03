package min.boot.priority.order;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 주문 등록·조회·수정·삭제의 업무 규칙을 처리한다.
 * 컨트롤러에서 받은 입력을 검증하고, 저장소를 통해 주문과 관련 데이터를 확인한다.
 * 등록·조회·수정 결과는 OrderResponse로 변환해 컨트롤러에 돌려준다.
 */
@Service
public class OrderService {

    // PATCH로 변경할 수 있는 JSON 필드다. 납품 예정일과 데이터 출처만 허용한다.
    private static final Set<String> EDITABLE_FIELDS = Set.of("expected_delivery_date", "data_source");

    private final OrderRepository repository;

    // 농가와 주문의 소속 확인에 사용하는 사업자 ID다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public OrderService(OrderRepository repository, @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.business_id = business_id;
    }

    // C 등록. 입력을 확인하고 16번 orders에 새 주문 초안을 저장한다.
    @Transactional
    public OrderResponse create(OrderRequest request) {
        // 주문을 어느 농가에 연결할지 지정해야 한다.
        if (request.farm_id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "farm_id is required.");
        }

        // 요청의 날짜 문자열을 LocalDate로 변환하고 데이터 출처가 허용된 값인지 확인한다.
        LocalDate expected_delivery_date = parseDeliveryDate(request.expected_delivery_date());
        validateDataSource(request.data_source());

        // 05번 farms에서 농가 ID, 사업자 소속, 활성 상태가 모두 일치하는지 확인한다.
        // 해당하는 농가가 없으면 404를 반환한다.
        if (repository.countActiveFarm(request.farm_id(), business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active farm not found.");
        }

        // Order 생성자가 주문을 DRAFT로 시작하고 등록 시각을 설정한다.
        // 저장 후 생성된 주문 ID를 포함한 응답을 반환한다.
        Order order = new Order(request.farm_id(), expected_delivery_date, request.data_source());
        return repository.save(order).toResponse();
    }

    // R 목록 조회. 현재 사업자 소속 농가들의 주문을 반환한다.
    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        // OrderQueriesImpl이 농가 소속을 확인하고 정렬한다.
        // map은 조회한 Order를 한 건씩 OrderResponse로 변환한다.
        return repository.findAllForBusiness(business_id).stream()
                .map(Order::toResponse)
                .toList();
    }

    // R 상세 조회. 주문 ID와 사업자 범위가 일치하는 주문 한 건을 반환한다.
    @Transactional(readOnly = true)
    public OrderResponse findById(Long order_id) {
        // 주문을 찾았다면 응답으로 변환한다. 주문이 없거나 조회 범위 밖이면 404를 반환한다.
        return repository.findByIdForBusiness(order_id, business_id)
                .map(Order::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
    }

    // U 수정. 초안 주문의 납품 예정일과 데이터 출처를 부분 수정한다.
    @Transactional
    public OrderResponse update(Long order_id, JsonNode request) {
        // 수정할 값이 하나 이상 들어 있는 JSON 객체가 필요하다.
        // 허용 목록에 없는 필드가 하나라도 포함되면 400을 반환한다.
        if (request == null || !request.isObject() || request.isEmpty()
                || !EDITABLE_FIELDS.containsAll(request.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send one or more editable order fields.");
        }

        // 필드가 생략되면 readPatchText()가 Java null을 반환한다.
        // 값이 전달된 필드만 날짜나 출처의 유효성을 검사한다.
        String deliveryDateText = readPatchText(request, "expected_delivery_date");
        LocalDate expected_delivery_date = deliveryDateText == null ? null : parseDeliveryDate(deliveryDateText);

        String data_source = readPatchText(request, "data_source");
        if (data_source != null) {
            validateDataSource(data_source);
        }

        // 사업자 범위를 확인하면서 대상 주문 행을 잠근다.
        // 같은 주문을 변경하는 작업과 겹쳐도 잠금 안에서 현재 상태와 값을 확인한다.
        Order order = repository.findByIdForUpdate(order_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        OrderResponse current = order.toResponse();

        // 확정 또는 취소된 주문의 이력을 보존하기 위해 초안만 일반 수정할 수 있다.
        if (!"DRAFT".equals(current.order_status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft orders can be updated.");
        }

        // 전달된 값은 새 값으로 바꾸고, 생략된 값은 현재 주문에서 가져온다.
        // Order.update()가 수정 시각을 기록하고, JPA가 엔티티 변경을 감지해 DB에 반영한다.
        order.update(expected_delivery_date == null ? current.expected_delivery_date() : expected_delivery_date,
                data_source == null ? current.data_source() : data_source);
        return order.toResponse();
    }

    // D 삭제. 연결된 품목이 없는 초안 주문을 DB에서 삭제한다.
    @Transactional
    public void delete(Long order_id) {
        // 수정과 마찬가지로 사업자 범위를 확인하고 주문 행을 잠근다.
        Order order = repository.findByIdForUpdate(order_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));

        // DRAFT 상태가 아니면 삭제할 수 없으므로 409를 반환한다.
        if (!"DRAFT".equals(order.toResponse().order_status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft orders can be deleted.");
        }

        // 17번 order_items에서 이 주문을 참조하는 품목 행이 있는지 확인한다.
        // 품목이 한 행이라도 있으면 주문 삭제를 거부한다.
        if (repository.countItems(order_id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Orders with items cannot be deleted.");
        }

        try {
            // delete()로 삭제를 요청하고 flush()로 SQL을 DB에 보낸다.
            // 외래키 위반이 발생하면 이 메서드 안에서 예외를 확인할 수 있다.
            repository.delete(order);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Spring 예외에 감싸인 원인을 따라가며 Hibernate의 제약조건 예외를 찾는다.
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    // 제약조건 이름이 없으면 DB 오류 메시지에서 이름을 찾는다.
                    String name = violation.getConstraintName();
                    String identifier = name == null ? violation.getSQLException().getMessage() : name;

                    // DB가 주문 품목의 외래키 때문에 삭제를 막았다면 같은 409를 반환한다.
                    if (identifier != null && identifier.toUpperCase(Locale.ROOT).contains("FK_ORDER_ITEMS_ORDER")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Orders with items cannot be deleted.", exception);
                    }
                }
            }

            // 주문 품목 외래키 위반으로 확인되지 않은 오류는 원래 예외를 전달한다.
            throw exception;
        }
    }

    // U 보조. PATCH의 특정 필드를 읽고, 전달된 값이 JSON 문자열인지 확인한다.
    private String readPatchText(JsonNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null) {
            // JSON에 키가 없으면 서비스에서 기존 값을 유지할 수 있도록 null을 반환한다.
            return null;
        }
        if (!value.isString()) {
            // JSON에 null을 명시하거나 숫자 등을 보내면 문자열 조건을 통과하지 못한다.
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a string.");
        }
        return value.asString();
    }

    // C·U 공통. 데이터 출처는 ACTUAL 또는 SIMULATED만 허용한다.
    private void validateDataSource(String data_source) {
        if (!"ACTUAL".equals(data_source) && !"SIMULATED".equals(data_source)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "data_source must be ACTUAL or SIMULATED.");
        }
    }

    // C·U 공통. 납품 예정일의 형식을 확인한 뒤 실제 날짜로 변환한다.
    private LocalDate parseDeliveryDate(String expected_delivery_date) {
        // 네 자리 연도, 두 자리 월, 두 자리 일과 하이픈으로 구성되어야 한다.
        if (expected_delivery_date == null || !expected_delivery_date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "expected_delivery_date must use YYYY-MM-DD.");
        }
        try {
            // 2월 30일 같은 날짜는 LocalDate.parse()에서 걸러지고, 연도 0000은 별도로 거른다.
            LocalDate date = LocalDate.parse(expected_delivery_date);
            if (date.getYear() > 0) {
                return date;
            }
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "expected_delivery_date is not a valid date.", exception);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "expected_delivery_date is not a valid date.");
    }
}