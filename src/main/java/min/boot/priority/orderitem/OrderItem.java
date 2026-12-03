package min.boot.priority.orderitem;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * 주문에 연결된 상품 한 행을 표현한다.
 * order_id로 orders의 주문과 연결하고,
 * product_id로 products의 상품을 식별한다.
 */
@Entity
@Table(name = "order_items")
public class OrderItem {

    // 주문 품목 한 행의 기본키다. 저장할 때 DB가 값을 생성한다.
    // 주문 ID와 별개이므로 같은 주문에 연결된 각 품목 행을 구분할 수 있다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_id")
    private Long orderItemId;

    // 이 품목이 속한 주문의 ID다. 16번 orders의 order_id와 연결된다.
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    // 주문한 상품의 ID다. 03번 products의 product_id와 연결된다.
    @Column(name = "product_id", nullable = false)
    private Long productId;

    // 주문 수량의 단위는 kg이다. 소수 수량을 정확히 다루도록 BigDecimal을 사용한다.
    // precision = 12, scale = 2는 전체 12자리 중 소수부가 2자리라는 뜻이다.
    @Column(name = "ordered_qty_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal orderedQtyKg;

    // JPA가 DB에서 조회한 값으로 엔티티를 만들 때 사용하는 기본 생성자다.
    protected OrderItem() {
    }

    // C 등록. 연결할 주문과 상품, 주문 수량으로 새 품목 객체를 만든다.
    OrderItem(Long orderId, Long productId, BigDecimal orderedQtyKg) {
        this.orderId = orderId;
        this.productId = productId;

        // 600이나 600.5를 각각 600.00과 600.50으로 맞춘다.
        // 반올림 규칙이 없어 600.125처럼 반올림이 필요한 값은 예외가 발생한다.
        this.orderedQtyKg = orderedQtyKg.setScale(2);
    }

    // U 수정. 기존 주문과 상품의 연결을 유지하면서 수량만 바꾼다.
    void updateQuantity(BigDecimal orderedQtyKg) {
        this.orderedQtyKg = orderedQtyKg.setScale(2);
    }

    // C·R·U 공통. 현재 엔티티 값을 API 응답용 객체에 옮긴다.
    OrderItemResponse toResponse() {
        return new OrderItemDto(orderItemId, orderId, productId, orderedQtyKg).toResponse();
    }
}