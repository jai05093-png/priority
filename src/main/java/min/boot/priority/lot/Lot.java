package min.boot.priority.lot;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

// Oracle의 lots 테이블에 매핑되는 JPA 엔티티다.
// Lot 객체 하나는 특정 상품의 제조 단위 한 건을 나타낸다.
@Entity
@Table(name = "lots")
public class Lot {

    // lotId는 등록할 때 Oracle이 발급하는 숫자 기본키다.
    // 출고 상세와 재고 원장에서 특정 LOT를 참조할 때 이 값을 사용한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "lot_id")
    private Long lotId;

    // 이 LOT가 어떤 사료 상품에 속하는지 나타낸다.
    // LotService와 Repository는 연결된 상품을 통해 사업자 소속을 확인한다.
    @Column(name = "product_id")
    private Long productId;

    // lotNumber는 담당자가 입력하거나 라벨에서 확인하는 제조 단위 번호다.
    // 예를 들어 DEMO-SILAGE-OK와 같은 문자열이다.
    // 같은 상품 내 LOT 번호 중복은 DB의 유일 제약조건으로 막는다.
    @Column(name = "lot_number")
    private String lotNumber;

    // 제조일과 유통기한은 날짜만 다루므로 LocalDate를 사용한다.
    // 제조일은 선택값이며, 제조일을 입력한 경우 유통기한보다 늦을 수 없다.
    // 날짜의 순서를 검증하는 곳은 LotService다.
    @Column(name = "manufactured_on")
    private LocalDate manufacturedOn;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    // AVAILABLE은 품질상 사용 가능한 상태, BLOCKED는 차단 상태다.
    // 실제 출고 가능량을 계산할 때는 품질 상태와 유통기한을 각각 확인한다.
    @Column(name = "quality_status")
    private String qualityStatus;

    // LOT를 차단한 이유를 저장한다.
    // 차단 시 사유가 필요한지, 차단 해제 시 사유를 지울지는 Service가 판단한다.
    @Column(name = "block_reason")
    private String blockReason;

    // 품질 상태가 처음 설정되거나 실제로 바뀐 시각이다.
    @Column(name = "quality_status_changed_at")
    private LocalDateTime qualityStatusChangedAt;

    // 최초 등록 시각이다. 이후 수정해도 이 값은 유지한다.
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // 마지막으로 수정한 시각이다. 신규 객체에서는 아직 값이 없다.
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // JPA가 DB에서 읽은 행을 Lot 객체로 만들 때 사용하는 기본 생성자다.
    protected Lot() {
    }

    // C 등록
    // Service에서 검증한 상품 ID, LOT 번호와 날짜로 새 엔티티를 만든다.
    // 실제 DB 저장은 Service가 이 객체를 Repository에 전달할 때 수행된다.
    Lot(Long productId, String lotNumber, LocalDate manufacturedOn, LocalDate expiresOn) {
        this.productId = productId;
        this.lotNumber = lotNumber;
        this.manufacturedOn = manufacturedOn;
        this.expiresOn = expiresOn;
        this.qualityStatus = "AVAILABLE";

        // 등록 시각과 최초 품질 상태 설정 시각을 같은 값으로 기록한다.
        // Oracle TIMESTAMP(6)에 맞춰 마이크로초보다 작은 부분은 잘라낸다.
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        this.qualityStatusChangedAt = createdAt;
    }

    // U 수정
    // Service가 기존 값과 요청값을 합친 뒤 최종 값을 이 메서드에 전달한다.
    // LOT ID, 연결 상품, LOT 번호는 이 메서드에서 변경하지 않는다.
    void update(LocalDate manufacturedOn, LocalDate expiresOn, String qualityStatus, String blockReason) {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);

        // 품질 상태가 실제로 달라졌을 때만 상태 변경 시각을 갱신한다.
        // 날짜나 차단 사유만 바뀌면 기존 품질 상태 변경 시각은 유지된다.
        if (!this.qualityStatus.equals(qualityStatus)) {
            this.qualityStatusChangedAt = now;
        }

        this.manufacturedOn = manufacturedOn;
        this.expiresOn = expiresOn;
        this.qualityStatus = qualityStatus;
        this.blockReason = blockReason;

        // 수정 메서드를 호출하면 마지막 수정 시각을 기록한다.
        this.updatedAt = now;
    }

    // R 조회 및 C 등록·U 수정 결과의 응답 변환
    // Repository가 조회를 수행한다. 이 메서드는 확보한 엔티티 값을 API 응답 DTO에 담는다.
    LotResponse toResponse() {
        return new LotDto(lotId, productId, lotNumber, manufacturedOn, expiresOn, qualityStatus,
                blockReason, qualityStatusChangedAt, createdAt, updatedAt).toResponse();
    }
}