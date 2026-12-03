package min.boot.priority.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * R 조회용. 입고 품목의 LOT 및 재고 이동 참조를 확인하는 데 사용한다.
 * 이 엔티티로 확인한 참조 여부는 다른 테이블의 D 삭제 판단에 쓰인다.
 */
@Entity
@Immutable // Hibernate가 이 엔티티의 필드 변경을 감지해 UPDATE를 생성하는 작업을 생략한다.
@Table(name = "receipt_items")
public class ReceiptReference {

    // 입고 품목 한 행을 식별하는 기본키다.
    @Id
    @Column(name = "receipt_item_id")
    private Long receiptItemId;

    // 이 입고 품목이 참조하는 LOT의 ID다. 14번 lots의 lot_id와 연결된다.
    // Criteria API에서는 자바 필드명인 row.get("lotId")로 접근한다.
    @Column(name = "lot_id")
    private Long lotId;

    // 이 입고 품목과 연결된 재고 이동 기록의 ID다.
    // 15번 stock_movements의 movement_id를 가리킨다.
    @Column(name = "movement_id")
    private Long movementId;

    // JPA가 엔티티 객체를 만들 때 사용할 수 있는 기본 생성자다.
    protected ReceiptReference() {
    }
}