package min.boot.priority.shipmentitem;

/**
 * 출고 품목 저장소에 추가할 삭제 기능을 정의한다.
 * 실제 삭제 조건과 실행 방식은 구현 클래스에서 확인할 수 있다.
 */
public interface ShipmentItemQueries {

    // D 삭제. 18번 shipments의 기본키인 shipmentId로 삭제 대상을 지정한다.
    // shipment_id가 일치하는 모든 출고 품목을 삭제한다.
    // 반환 타입이 void이므로 호출부에 삭제된 행 수를 돌려주지 않는다.
    void deleteAllForShipment(Long shipmentId);
}