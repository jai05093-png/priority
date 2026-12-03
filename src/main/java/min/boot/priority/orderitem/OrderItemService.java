package min.boot.priority.orderitem;

import min.boot.priority.order.Order;
import min.boot.priority.order.OrderRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * 주문 품목의 등록·조회·수정·삭제에 필요한 업무 규칙을 적용한다.
 * OrderRepository로 부모 주문을 확인하고,
 * OrderItemRepository로 품목 조회, 저장, 삭제 및 참조 확인을 수행한다.
 */
@Service
public class OrderItemService {

    // 전체 12자리 중 소수부 2자리를 사용하는 주문 수량 컬럼의 최댓값이다.
    private static final BigDecimal MAX_ORDERED_QTY_KG = new BigDecimal("9999999999.99");

    private final OrderItemRepository repository;
    private final OrderRepository orderRepository;

    // 주문과 상품의 소속을 확인할 때 사용하는 사업자 ID다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public OrderItemService(OrderItemRepository repository, OrderRepository orderRepository,
                            @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.orderRepository = orderRepository;
        this.business_id = business_id;
    }

    // R 목록 조회. 특정 주문에 연결된 품목을 반환한다.
    @Transactional(readOnly = true)
    public List<OrderItemResponse> findAll(Long order_id) {
        // 부모 주문부터 확인한다. 주문이 없거나 사업자 범위 밖이면 404다.
        // 주문이 존재하고 등록된 품목이 없다면 빈 목록을 반환한다.
        if (orderRepository.findByIdForBusiness(order_id, business_id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found.");
        }

        // 조회된 OrderItem을 한 건씩 응답 객체로 변환한다.
        return repository.findAllForOrder(order_id, business_id).stream()
                .map(OrderItem::toResponse)
                .toList();
    }

    // R 상세 조회. 지정한 주문 아래의 품목 한 건을 반환한다.
    @Transactional(readOnly = true)
    public OrderItemResponse findById(Long order_id, Long order_item_id) {
        // 품목 ID, 부모 주문 ID, 사업자 범위를 함께 확인한다.
        // 세 조건을 만족하는 품목이 없으면 404를 반환한다.
        return repository.findByIdForOrder(order_id, order_item_id, business_id)
                .map(OrderItem::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order item not found."));
    }

    // U 수정. 초안 주문 품목의 수량을 변경한다.
    @Transactional
    public OrderItemResponse update(Long order_id, Long order_item_id, JsonNode request) {
        // PATCH 본문은 ordered_qty_kg 한 필드만 들어 있는 JSON 객체여야 한다.
        if (request == null || !request.isObject() || request.size() != 1 || !request.has("ordered_qty_kg")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send only ordered_qty_kg.");
        }

        // JSON 숫자 600.50은 받을 수 있다. 문자열 "600.50"이나 null을 보내면 400을 반환한다.
        JsonNode amount = request.get("ordered_qty_kg");
        if (!amount.isNumber()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ordered_qty_kg must be a number.");
        }

        BigDecimal ordered_qty_kg = amount.decimalValue();
        validateQuantity(ordered_qty_kg);

        // 부모 주문을 먼저 잠근 뒤, 그 주문에 속한 품목을 조회한다.
        // 같은 주문 행을 변경하는 작업과 겹쳐도 잠금 안에서 초안 여부를 확인할 수 있다.
        Order order = lockOrder(order_id);
        OrderItem item = repository.findByIdForOrder(order_id, order_item_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order item not found."));

        if (!order.isDraft()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft order items can be updated.");
        }

        // 조회한 엔티티의 수량을 바꾸면 JPA가 변경을 감지해 트랜잭션에서 DB에 반영한다.
        item.updateQuantity(ordered_qty_kg);
        return item.toResponse();
    }

    // D 삭제. 출고 품목에서 참조하지 않는 초안 주문 품목을 삭제한다.
    @Transactional
    public void delete(Long order_id, Long order_item_id) {
        // 수정과 같은 순서로 부모 주문을 잠그고 대상 품목을 찾는다.
        Order order = lockOrder(order_id);
        OrderItem item = repository.findByIdForOrder(order_id, order_item_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order item not found."));

        if (!order.isDraft()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft order items can be deleted.");
        }

        // 19번 shipment_items에서 이 품목을 참조하는 행이 하나라도 있으면 409를 반환한다.
        if (repository.countShipmentItems(order_item_id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order item is referenced by a shipment.");
        }

        try {
            // 삭제를 요청하고 flush()로 SQL을 DB에 보낸다.
            // 사전 검사 뒤 출고 품목이 이 행을 참조하게 된 경우에도 DB 외래키가 삭제를 막는다.
            repository.delete(item);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Spring 예외에 감싸진 원인을 따라가며 Hibernate의 제약조건 예외를 찾는다.
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    String identifier = name == null ? violation.getSQLException().getMessage() : name;

                    // 출고 품목의 외래키 위반으로 식별되면 사전 검사와 같은 409를 반환한다.
                    if (identifier != null && identifier.toUpperCase(Locale.ROOT).contains("FK_SHIPMENT_ITEMS_ORDER_ITEM")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Order item is referenced by a shipment.", exception);
                    }
                }
            }

            // 위 외래키 위반으로 식별되지 않은 오류는 원래 예외를 전달한다.
            throw exception;
        }
    }

    // C·U 공통. 수량이 양수이고 컬럼에 저장할 수 있는 범위와 소수 자릿수인지 확인한다.
    private void validateQuantity(BigDecimal ordered_qty_kg) {
        // 뒤쪽의 0을 뺀 뒤 소수 자릿수를 센다. 600.500은 허용되고 600.501은 거부된다.
        if (ordered_qty_kg == null || ordered_qty_kg.signum() <= 0
                || ordered_qty_kg.compareTo(MAX_ORDERED_QTY_KG) > 0 || ordered_qty_kg.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "ordered_qty_kg must be between 0.01 and 9999999999.99 with at most two decimal places.");
        }
    }

    // C·U·D 공통. 사업자 범위 안에서 16번 orders의 부모 주문을 잠금 조회한다.
    private Order lockOrder(Long order_id) {
        return orderRepository.findByIdForUpdate(order_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
    }

    // C 등록. 초안 주문에 활성 상품과 수량을 연결한다.
    @Transactional
    public OrderItemResponse create(Long order_id, OrderItemRequest request) {
        // 주문 ID는 URL에서 받고, 상품 ID와 수량은 요청 본문에서 받는다.
        if (request.product_id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "product_id is required.");
        }

        BigDecimal ordered_qty_kg = request.ordered_qty_kg();
        validateQuantity(ordered_qty_kg);

        // 주문 수정·삭제와 같은 부모 주문 행을 잠근 상태에서 초안 여부를 확인한다.
        Order order = lockOrder(order_id);
        if (!order.isDraft()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft orders can receive items.");
        }

        // 03번 products에서 현재 사업자 소속의 활성 상품인지 확인한다.
        if (repository.countActiveProduct(request.product_id(), business_id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active product not found.");
        }

        try {
            // 저장과 flush를 수행해 상품 중복 제약조건 위반을 이 메서드에서 처리한다.
            return repository.saveAndFlush(new OrderItem(order_id, request.product_id(), ordered_qty_kg)).toResponse();
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    String identifier = name == null ? violation.getSQLException().getMessage() : name;

                    // 같은 주문에 동일한 상품이 이미 들어 있으면 409를 반환한다.
                    if (identifier != null && identifier.toUpperCase(Locale.ROOT).contains("UK_ORDER_ITEMS_PRODUCT")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "This product is already in the order.", exception);
                    }
                }
            }
            throw exception;
        }
    }
}