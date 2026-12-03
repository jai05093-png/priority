package min.boot.priority.order;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Oracle의 orders 테이블에서 주문 한 건을 표현한다.
 * 자바 클래스 이름은 Order, JPA에서 사용하는 엔티티 이름은 FarmOrder다.
 * @Table은 실제 Oracle 테이블 이름을 지정한다.
 */
@Entity(name = "FarmOrder")
@Table(name = "orders")
public class Order {

    // 주문의 기본키. 등록할 때 DB가 값을 생성하며, 주문 품목을 연결하는 데 사용한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    // 이 주문을 한 농가의 ID. farms 테이블의 farm_id와 연결된다.
    // 이 클래스는 Farm 객체 대신 농가 ID를 Long 값으로 보관한다.
    @Column(name = "farm_id", nullable = false)
    private Long farmId;

    // 주문을 확정한 시각. 초안 생성 시에는 값을 넣지 않으므로 null이다.
    @Column(name = "ordered_at")
    private LocalDateTime orderedAt;

    // 납품 예정일. 시각 없이 날짜만 관리하며, 납품 우선순위 판단에 쓰인다.
    @Column(name = "expected_delivery_date", nullable = false)
    private LocalDate expectedDeliveryDate;

    // 현재 주문 상태. 새 주문을 만들면 DRAFT(초안)로 시작한다.
    @Column(name = "order_status", nullable = false, length = 20)
    private String orderStatus;

    // 이 주문 데이터가 어떤 경로로 들어왔는지를 나타낸다.
    @Column(name = "data_source", nullable = false, length = 20)
    private String dataSource;

    // 초안이 처음 등록된 시각. 주문 확정 시각인 orderedAt과 구분한다.
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // 주문 정보가 수정된 시각. 최초 등록 직후에는 null이다.
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // JPA가 DB에서 읽은 값으로 Order 객체를 만들 때 사용하는 기본 생성자.
    protected Order() {
    }

    // C 등록. 서비스에서 넘긴 농가 ID, 납품 예정일, 데이터 출처로 새 초안을 만든다.
    Order(Long farmId, LocalDate expectedDeliveryDate, String dataSource) {
        this.farmId = farmId;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.dataSource = dataSource;

        // 주문 품목을 채운 뒤 확정하는 흐름이므로 초안 생성 시에는 orderedAt을 설정하지 않는다.
        this.orderStatus = "DRAFT";

        // 현재 시각을 마이크로초 단위(초 아래 6자리)까지 남긴다.
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    // U 수정. 납품 예정일과 데이터 출처를 반영하고 수정 시각을 기록한다.
    void update(LocalDate expectedDeliveryDate, String dataSource) {
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.dataSource = dataSource;
        this.updatedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    // 상태 확인. 서비스 등에서 초안에만 허용되는 작업인지 판단할 때 사용할 수 있다.
    public boolean isDraft() {
        return "DRAFT".equals(orderStatus);
    }

    // C·R·U 공통. 엔티티의 현재 값을 API 응답에 사용할 DTO로 옮긴다.
    OrderResponse toResponse() {
        return new OrderDto(orderId, farmId, orderedAt, expectedDeliveryDate,
                orderStatus, dataSource, createdAt, updatedAt).toResponse();
    }
}