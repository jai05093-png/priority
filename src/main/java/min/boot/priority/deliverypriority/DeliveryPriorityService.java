package min.boot.priority.deliverypriority;

import min.boot.priority.product.ProductService;
import min.boot.priority.farm.FarmService;
import min.boot.priority.farmfeedprofile.FarmFeedProfileService;
import min.boot.priority.farmdailyconsumption.FarmDailyConsumptionService;
import min.boot.priority.order.OrderService;
import min.boot.priority.shipment.ShipmentService;
import min.boot.priority.lot.LotService;
import min.boot.priority.stockmovement.StockMovementService;
import min.boot.priority.orderitem.OrderItemService;
import min.boot.priority.shipmentitem.ShipmentItemService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryPriorityService {
    private final ProductService productsService;
    private final FarmService farmsService;
    private final FarmFeedProfileService profilesService;
    private final FarmDailyConsumptionService consumptionService;
    private final OrderService ordersService;
    private final ShipmentService shipmentsService;
    private final LotService lotsService;
    private final StockMovementService movementsService;
    private final OrderItemService orderItemsService;
    private final ShipmentItemService shipmentItemsService;

    public DeliveryPriorityService(
            ProductService productsService,
            FarmService farmsService,
            FarmFeedProfileService profilesService,
            FarmDailyConsumptionService consumptionService,
            OrderService ordersService,
            ShipmentService shipmentsService,
            LotService lotsService,
            StockMovementService movementsService,
            OrderItemService orderItemsService,
            ShipmentItemService shipmentItemsService
    ) {
        this.productsService = productsService;
        this.farmsService = farmsService;
        this.profilesService = profilesService;
        this.consumptionService = consumptionService;
        this.ordersService = ordersService;
        this.shipmentsService = shipmentsService;
        this.lotsService = lotsService;
        this.movementsService = movementsService;
        this.orderItemsService = orderItemsService;
        this.shipmentItemsService = shipmentItemsService;
    }

    @Transactional(readOnly = true)
    public DeliveryPriorityDto load() {
        var orders = ordersService.findAll();
        var shipments = shipmentsService.findAll();

        // 확정 주문과 확정 출고의 상세만 추천 계산에 쓰인다.
        var orderItems = orders.stream()
                .filter(order -> "CONFIRMED".equals(order.order_status()))
                .flatMap(order -> orderItemsService.findAll(order.order_id()).stream())
                .toList();
        var shipmentItems = shipments.stream()
                .filter(shipment -> "CONFIRMED".equals(shipment.shipment_status()))
                .flatMap(shipment -> shipmentItemsService.findAll(shipment.shipment_id()).stream())
                .toList();

        return new DeliveryPriorityDto(
                productsService.findAll(), farmsService.findAll(), profilesService.findAll(),
                consumptionService.findAll(), orders, shipments, lotsService.findAll(),
                movementsService.findAll(), orderItems, shipmentItems
        );
    }
}
