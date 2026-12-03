package min.boot.priority.shipment;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 출고 헤더를 저장하고 조회하는 저장소다.
 *
 * JpaRepository<Shipment, Long>에서 Shipment는 관리할 엔티티이고,
 * Long은 Shipment의 기본키인 shipmentId의 타입이다.
 *
 * JpaRepository는 C 등록에 쓰는 저장 기능과 D 삭제에 쓰는 삭제 기능을 제공한다.
 * ShipmentQueries는 R 사업자별 목록·상세 조회, U·D 전 잠금 조회,
 * C 등록 전 주문 품목과 LOT 확인에 필요한 메서드를 선언한다.
 *
 * 프로젝트의 조회 조건은 ShipmentQueriesImpl에서 구현한다.
 */
public interface ShipmentRepository extends JpaRepository<Shipment, Long>, ShipmentQueries {
}