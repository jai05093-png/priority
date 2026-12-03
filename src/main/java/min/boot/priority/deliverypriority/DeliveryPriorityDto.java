package min.boot.priority.deliverypriority;

import min.boot.priority.product.ProductResponse;
import min.boot.priority.farm.FarmResponse;
import min.boot.priority.farmfeedprofile.FarmFeedProfileResponse;
import min.boot.priority.farmdailyconsumption.FarmDailyConsumptionResponse;
import min.boot.priority.order.OrderResponse;
import min.boot.priority.shipment.ShipmentReadResponse;
import min.boot.priority.lot.LotResponse;
import min.boot.priority.stockmovement.StockMovementResponse;
import min.boot.priority.orderitem.OrderItemResponse;
import min.boot.priority.shipmentitem.ShipmentItemResponse;

import java.util.List;

/**
 * 납품 우선순위 화면에 필요한 조회 데이터를 한 응답에 담는다.
 * React는 이 데이터로 미출고량과 추천 출고량을 계산한다.
 */
public final class DeliveryPriorityDto {
    private final List<ProductResponse> products;
    private final List<FarmResponse> farms;
    private final List<FarmFeedProfileResponse> profiles;
    private final List<FarmDailyConsumptionResponse> consumption;
    private final List<OrderResponse> orders;
    private final List<ShipmentReadResponse> shipments;
    private final List<LotResponse> lots;
    private final List<StockMovementResponse> movements;
    private final List<OrderItemResponse> orderItems;
    private final List<ShipmentItemResponse> shipmentItems;

    public DeliveryPriorityDto(
            List<ProductResponse> products,
            List<FarmResponse> farms,
            List<FarmFeedProfileResponse> profiles,
            List<FarmDailyConsumptionResponse> consumption,
            List<OrderResponse> orders,
            List<ShipmentReadResponse> shipments,
            List<LotResponse> lots,
            List<StockMovementResponse> movements,
            List<OrderItemResponse> orderItems,
            List<ShipmentItemResponse> shipmentItems
    ) {
        this.products = List.copyOf(products);
        this.farms = List.copyOf(farms);
        this.profiles = List.copyOf(profiles);
        this.consumption = List.copyOf(consumption);
        this.orders = List.copyOf(orders);
        this.shipments = List.copyOf(shipments);
        this.lots = List.copyOf(lots);
        this.movements = List.copyOf(movements);
        this.orderItems = List.copyOf(orderItems);
        this.shipmentItems = List.copyOf(shipmentItems);
    }

    public List<ProductResponse> getProducts() {
        return products;
    }

    public List<FarmResponse> getFarms() {
        return farms;
    }

    public List<FarmFeedProfileResponse> getProfiles() {
        return profiles;
    }

    public List<FarmDailyConsumptionResponse> getConsumption() {
        return consumption;
    }

    public List<OrderResponse> getOrders() {
        return orders;
    }

    public List<ShipmentReadResponse> getShipments() {
        return shipments;
    }

    public List<LotResponse> getLots() {
        return lots;
    }

    public List<StockMovementResponse> getMovements() {
        return movements;
    }

    public List<OrderItemResponse> getOrderItems() {
        return orderItems;
    }

    public List<ShipmentItemResponse> getShipmentItems() {
        return shipmentItems;
    }
}
