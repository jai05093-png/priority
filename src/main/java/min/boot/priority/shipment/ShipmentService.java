package min.boot.priority.shipment;

import min.boot.priority.shipmentitem.ShipmentItem;
import min.boot.priority.shipmentitem.ShipmentItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;

/**
 * 출고 초안의 등록·조회·취소·삭제에 필요한 업무 규칙을 처리한다.
 * ShipmentRepository는 출고 헤더를, ShipmentItemRepository는 출고 품목을 다룬다.
 */
@Service
public class ShipmentService {

    // 출고 품목 한 행에 입력할 수 있는 최대 수량(kg)이다.
    private static final BigDecimal MAX_SHIPPED_QTY_KG = new BigDecimal("9999999999.99");

    private final ShipmentRepository repository;
    private final ShipmentItemRepository shipmentItemRepository;

    // 농가와 상품의 소속을 확인할 때 사용하는 사업자 ID다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public ShipmentService(ShipmentRepository repository, ShipmentItemRepository shipmentItemRepository,
                           @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.shipmentItemRepository = shipmentItemRepository;
        this.business_id = business_id;
    }

    // R 목록 조회. 지정 사업자 소속의 출고 목록을 반환한다.
    @Transactional(readOnly = true)
    public List<ShipmentReadResponse> findAll() {
        // 저장소가 조회한 ShipmentRow를 한 건씩 API 응답 객체로 변환한다.
        return repository.findAllForBusiness(business_id).stream().map(this::toReadResponse).toList();
    }

    // R 상세 조회. 출고 ID와 사업자 범위가 일치하는 출고 한 건을 반환한다.
    @Transactional(readOnly = true)
    public ShipmentReadResponse findById(Long shipment_id) {
        // 앞에서 본 ShipmentQueriesImpl이 출고 품목을 따라 관련 주문과 사업자 소속을 확인한다.
        return repository.findByIdForBusiness(shipment_id, business_id)
                .map(this::toReadResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment not found."));
    }

    // U 취소. 출고 초안의 상태를 CANCELLED로 변경한다.
    @Transactional
    public ShipmentReadResponse cancel(Long shipment_id, JsonNode request) {
        // 본문은 shipment_status 키 하나만 가진 JSON 객체여야 한다.
        // 값은 문자열 "CANCELLED"여야 하며, 그 밖의 요청은 400으로 처리한다.
        if (request == null || !request.isObject() || request.size() != 1
                || !request.path("shipment_status").isString()
                || !"CANCELLED".equals(request.path("shipment_status").asString())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send only shipment_status with value CANCELLED.");
        }

        // 사업자 소속을 확인하며 출고 헤더를 잠근다.
        // 같은 헤더를 잠그는 출고 품목 변경 요청과 작업 순서를 조정할 수 있다.
        Shipment shipment = repository.findByIdForUpdate(shipment_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment not found."));
        if (!shipment.isDraft()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft shipments can be cancelled.");
        }

        // Shipment 엔티티에는 orderId가 없으므로 상세 조회에서 관련 주문 ID를 가져온다.
        Long order_id = findById(shipment_id).order_id();

        // 엔티티가 상태와 수정 시각을 바꾸고 응답을 만든다.
        // JPA는 관리 중인 엔티티의 변경을 감지해 트랜잭션 내에서 DB에 반영한다.
        return shipment.cancel(order_id);
    }

    // D 삭제. 재고 이동에 연결되지 않은 출고 초안의 품목과 헤더를 삭제한다.
    @Transactional
    public void delete(Long shipment_id) {
        // 취소와 같은 방식으로 작업할 출고 헤더를 잠금 조회한다.
        Shipment shipment = repository.findByIdForUpdate(shipment_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment not found."));
        if (!shipment.isDraft()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft shipments can be deleted.");
        }

        // 이 출고의 품목 중 movement_id가 있는 행을 센다.
        // 재고 이동 기록에 연결된 품목이 하나라도 있으면 409를 반환한다.
        if (shipmentItemRepository.countByShipmentIdAndMovementIdIsNotNull(shipment_id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Shipment is linked to a stock movement.");
        }

        // 출고 품목이 헤더의 shipment_id를 참조하므로 품목부터 삭제한다.
        // 두 삭제는 같은 트랜잭션에 있어, 처리 중 실패로 롤백되면 함께 되돌아간다.
        shipmentItemRepository.deleteAllForShipment(shipment_id);
        repository.delete(shipment);
    }

    // R 보조. 저장소의 조회 결과를 API 응답 DTO로 옮긴다.
    private ShipmentReadResponse toReadResponse(ShipmentQueries.ShipmentRow row) {
        return new ShipmentDto(row.shipmentId(), row.orderId(), row.shipmentStatus(),
                row.shippedAt(), row.createdAt(),
                row.updatedAt()).toResponse();
    }

    // C 등록. 출고 초안 헤더와 첫 출고 품목을 함께 저장한다.
    @Transactional
    public ShipmentResponse create(ShipmentRequest request) {
        // 먼저 필수 ID와 수량 형식을 검증하고, 이어서 DB에서 주문 품목과 LOT을 확인한다.
        validateItemInput(request.order_item_id(), request.lot_id(), request.shipped_qty_kg());
        validateItemReferences(request.order_item_id(), request.lot_id());

        // 헤더를 DRAFT로 저장해 shipment_id를 얻고, 그 ID로 첫 출고 품목을 연결한다.
        // 헤더의 주문·사업자 소속은 품목을 통해 확인하므로 두 행을 한 트랜잭션에 저장한다.
        Shipment shipment = repository.save(Shipment.draft());
        ShipmentItem item = shipmentItemRepository.save(new ShipmentItem(
                shipment.shipmentId(), request.order_item_id(), request.lot_id(), request.shipped_qty_kg()));

        // 등록 결과에 출고 ID, 첫 출고 품목 ID, 출고 상태를 담는다.
        return shipment.toResponse(item.shipmentItemId());
    }

    // C 보조. 주문 품목 ID와 LOT ID가 있는지 확인한 뒤 수량을 검사한다.
    public void validateItemInput(Long order_item_id, Long lot_id, BigDecimal shipped_qty_kg) {
        if (order_item_id == null || lot_id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "order_item_id and lot_id are required.");
        }
        validateShippedQuantity(shipped_qty_kg);
    }

    // 수량 검증. 양수이며 최대 수량 이내이고, 유효한 소수 자릿수가 두 자리 이하여야 한다.
    public void validateShippedQuantity(BigDecimal shipped_qty_kg) {
        // 소수부 끝의 0은 자릿수 검사에서 제외한다. 200.500은 허용되고 200.501은 거부된다.
        if (shipped_qty_kg == null || shipped_qty_kg.signum() <= 0
                || shipped_qty_kg.compareTo(MAX_SHIPPED_QTY_KG) > 0 || shipped_qty_kg.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "shipped_qty_kg must be between 0.01 and 9999999999.99 with at most two decimal places.");
        }
    }

    // 출고 품목의 연결 검증. 주문 상태와 LOT의 상품을 확인하고 관련 주문 ID를 반환한다.
    public Long validateItemReferences(Long order_item_id, Long lot_id) {
        // 두 조회 모두 사업자 범위를 적용한다. 조건에 맞는 품목 또는 LOT이 없으면 404를 반환한다.
        ShipmentQueries.ShipmentOrderItemRow item = repository.findOwnedOrderItem(order_item_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order item not found."));
        Long product_id = repository.findOwnedLotProduct(lot_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));

        // 16번 orders의 주문이 CONFIRMED 상태여야 출고 초안을 등록할 수 있다.
        if (!"CONFIRMED".equals(item.orderStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only confirmed orders can be shipped.");
        }

        // 17번 order_items의 상품과 14번 lots의 상품이 같은지 확인한다.
        if (!product_id.equals(item.productId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LOT must belong to the ordered product.");
        }
        return item.orderId();
    }
}