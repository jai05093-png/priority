package min.boot.priority.shipmentitem;

import min.boot.priority.shipment.Shipment;
import min.boot.priority.shipment.ShipmentRepository;
import min.boot.priority.shipment.ShipmentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * 기존 출고에 연결된 품목의 CRUD를 처리한다.
 * ShipmentRepository는 부모 출고를 잠금 조회할 때 사용한다.
 * ShipmentService의 출고 조회와 품목 검증을 재사용한다.
 */
@Service
public class ShipmentItemService {

    // U 수정에서 허용하는 JSON 키다. 출고에 사용할 LOT과 출고 수량을 바꿀 수 있다.
    private static final Set<String> EDITABLE_FIELDS = Set.of("lot_id", "shipped_qty_kg");

    private final ShipmentItemRepository repository;
    private final ShipmentRepository shipmentRepository;
    private final ShipmentService shipmentService;

    // 잠금 조회에서 출고의 사업자 소속을 확인할 때 사용하는 설정값이다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public ShipmentItemService(ShipmentItemRepository repository, ShipmentRepository shipmentRepository, ShipmentService shipmentService,
                               @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.shipmentRepository = shipmentRepository;
        this.shipmentService = shipmentService;
        this.business_id = business_id;
    }

    // R 목록 조회. 지정한 출고에 속한 품목을 품목 ID 오름차순으로 반환한다.
    @Transactional(readOnly = true)
    public List<ShipmentItemResponse> findAll(Long shipment_id) {
        // 부모 출고가 현재 사업자의 조회 범위에 있는지 먼저 확인한다.
        // 조회할 수 없는 출고는 ShipmentService.findById()에서 404로 처리한다.
        shipmentService.findById(shipment_id);

        // 조회한 엔티티를 한 건씩 응답 DTO로 바꾼다.
        return repository.findAllByShipmentIdOrderByShipmentItemIdAsc(shipment_id).stream()
                .map(ShipmentItem::toResponse)
                .toList();
    }

    // R 상세 조회. 지정한 출고 아래의 품목 한 건을 반환한다.
    @Transactional(readOnly = true)
    public ShipmentItemResponse findById(Long shipment_id, Long shipment_item_id) {
        shipmentService.findById(shipment_id);

        // 부모 출고 ID와 품목 ID가 모두 일치해야 조회된다.
        // 다른 출고의 품목 ID를 전달하면 이 조건을 충족하지 못해 404를 반환한다.
        return repository.findByShipmentIdAndShipmentItemId(shipment_id, shipment_item_id)
                .map(ShipmentItem::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment item not found."));
    }

    // U 부분 수정. 초안 품목의 LOT이나 출고 수량을 변경한다.
    @Transactional
    public ShipmentItemResponse update(Long shipment_id, Long shipment_item_id, JsonNode request) {
        // 본문은 lot_id와 shipped_qty_kg 중 하나 이상을 가진 JSON 객체여야 한다.
        // 빈 객체이거나 허용 목록 밖의 키가 있으면 400을 반환한다.
        if (request == null || !request.isObject() || request.isEmpty()
                || !EDITABLE_FIELDS.containsAll(request.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send lot_id, shipped_qty_kg, or both.");
        }

        // 키를 생략하면 lot_id를 Java null로 남겨 두고 나중에 기존 값을 사용한다.
        // 키가 있으면 Long 범위에 들어오는 JSON 정수여야 한다. 문자열과 JSON null은 거부한다.
        JsonNode lot = request.get("lot_id");
        Long lot_id = null;
        if (lot != null) {
            if (!lot.isIntegralNumber() || !lot.canConvertToLong()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "lot_id must be an integer.");
            }
            lot_id = lot.longValue();
        }

        // 수량을 전달했다면 JSON 숫자인지 확인하고 BigDecimal로 읽는다.
        // 허용 범위와 소수 자릿수는 ShipmentService의 공통 검증을 사용한다.
        JsonNode quantity = request.get("shipped_qty_kg");
        BigDecimal shipped_qty_kg = null;
        if (quantity != null) {
            if (!quantity.isNumber()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "shipped_qty_kg must be a number.");
            }
            shipped_qty_kg = quantity.decimalValue();
            shipmentService.validateShippedQuantity(shipped_qty_kg);
        }

        // 출고 헤더를 잠근 뒤 대상 품목을 조회한다.
        // 같은 헤더를 잠그는 품목 추가·삭제나 출고 취소와 작업 순서를 조정한다.
        Shipment shipment = lockShipment(shipment_id);
        ShipmentItem item = repository.findByShipmentIdAndShipmentItemId(shipment_id, shipment_item_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment item not found."));
        ShipmentItemResponse current = item.toResponse();

        // 부모 출고가 DRAFT이고 이 품목에 연결된 재고 이동 기록이 없어야 수정할 수 있다.
        if (!shipment.isDraft() || current.movement_id() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft items without stock movements can be updated.");
        }

        // LOT을 지정한 요청에서는 기존 주문 품목과 새 LOT의 연결 조건을 다시 검증한다.
        // 이 검증은 주문 확정 상태와 두 상품 ID의 일치 여부도 확인한다.
        if (lot_id != null) {
            shipmentService.validateItemReferences(current.order_item_id(), lot_id);
        }

        // 생략한 필드는 기존 값을 사용한다.
        // JPA가 조회한 엔티티의 변경을 감지해 트랜잭션에서 DB에 반영한다.
        item.update(lot_id == null ? current.lot_id() : lot_id,
                shipped_qty_kg == null ? current.shipped_qty_kg() : shipped_qty_kg);
        return item.toResponse();
    }

    // D 개별 삭제. 조건을 충족하는 초안 품목 한 건을 삭제한다.
    @Transactional
    public void delete(Long shipment_id, Long shipment_item_id) {
        Shipment shipment = lockShipment(shipment_id);
        ShipmentItem item = repository.findByShipmentIdAndShipmentItemId(shipment_id, shipment_item_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment item not found."));

        // 출고가 초안 상태이고, 삭제할 품목에 재고 이동 기록이 연결되지 않아야 한다.
        if (!shipment.isDraft() || item.toResponse().movement_id() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft items without stock movements can be deleted.");
        }

        // 출고의 주문과 사업자 소속은 품목을 통해 확인한다.
        // 마지막 품목을 지우면 소속을 확인할 연결이 사라지므로 개별 삭제를 거부한다.
        if (repository.countByShipmentId(shipment_id) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The last shipment item cannot be deleted separately.");
        }
        repository.delete(item);
    }

    // C·U·D 공통. 사업자 범위 안에서 18번 shipments의 부모 출고 행을 잠금 조회한다.
    private Shipment lockShipment(Long shipment_id) {
        return shipmentRepository.findByIdForUpdate(shipment_id, business_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment not found."));
    }

    // C 등록. 기존 출고 초안에 같은 주문의 품목을 추가한다.
    @Transactional
    public ShipmentItemResponse create(Long shipment_id, ShipmentItemRequest request) {
        // 주문 품목 ID와 LOT ID가 있는지 확인하고 출고 수량을 검증한다.
        shipmentService.validateItemInput(request.order_item_id(), request.lot_id(), request.shipped_qty_kg());

        // 헤더를 잠근 상태에서 새 품목을 추가할 수 있는 초안인지 확인한다.
        Shipment shipment = lockShipment(shipment_id);
        if (!shipment.isDraft()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft shipments can receive items.");
        }

        // 기존 출고가 연결된 주문 ID를 가져온다.
        // 추가할 주문 품목과 LOT을 검증하고, 그 주문 품목의 부모 주문 ID를 얻는다.
        Long order_id = shipmentService.findById(shipment_id).order_id();
        Long itemOrderId = shipmentService.validateItemReferences(request.order_item_id(), request.lot_id());

        // 같은 사업자 소속이어도 서로 다른 주문의 품목은 한 출고에 담을 수 없다.
        if (!order_id.equals(itemOrderId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Item must belong to the same order as the shipment.");
        }

        // 검사를 통과한 품목을 저장하고, 생성된 출고 품목 ID를 포함한 응답을 반환한다.
        ShipmentItem item = new ShipmentItem(shipment_id, request.order_item_id(), request.lot_id(),
                request.shipped_qty_kg());
        return repository.save(item).toResponse();
    }
}