package min.boot.priority.farm;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// JPA가 이 클래스를 DB에 저장하고 조회할 수 있는 엔티티로 관리한다.
// Farm 객체 하나는 Oracle farms 테이블의 농가 한 행에 대응한다.
@Entity
@Table(name = "farms")
public class Farm {

    // @Id는 농가를 고유하게 구분하는 기본키를 지정한다.
    // IDENTITY는 INSERT할 때 Oracle이 ID를 발급하는 방식이다.
    // Java에서는 farmId로 사용하고, DB에서는 farm_id 컬럼에 저장한다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "farm_id")
    private Long farmId;

    // 이 농가가 어느 사업자 소속인지 나타낸다.
    // FarmService에서 확인한 사업자 ID를 전달하고,
    // Repository는 이 값으로 조회·수정 대상을 해당 사업자 범위로 제한한다.
    @Column(name = "business_id", nullable = false)
    private Long businessId;

    // 농가명은 필수이며 DB 컬럼에는 최대 100자까지 저장한다.
    // 이 매핑은 DB 컬럼 조건을 나타낸다. 빈 이름 등 요청값 검증은 Service에서 수행한다.
    @Column(name = "farm_name", nullable = false, length = 100)
    private String farmName;

    // 연락처와 주소는 선택값이다.
    // address는 Java 필드명과 DB 컬럼명이 같아 name을 생략했다.
    @Column(name = "contact_number", length = 30)
    private String contactNumber;

    @Column(length = 255)
    private String address;

    // 이 농가까지 납품하는 데 걸리는 일수다.
    // 추천 화면에서는 납품 예정일과 예상 소진일 중 빠른 날짜에서
    // 이 일수를 빼서 언제까지 출고를 판단해야 하는지 계산한다.
    @Column(name = "delivery_lead_days", nullable = false)
    private int deliveryLeadDays;

    // Y는 활성 농가, N은 비활성 농가다.
    // Oracle에서는 한 글자를 저장하는 CHAR(1) 컬럼에 연결된다.
    @Column(name = "is_active", nullable = false, columnDefinition = "CHAR(1)")
    private String isActive;

    // 최초 등록 시각과 마지막 변경 시각을 따로 보관한다.
    // 생성자에서는 createdAt만 채우고, 수정·비활성화 시 updatedAt을 기록한다.
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // JPA가 DB에서 읽은 행으로 Farm 객체를 만들 때 사용하는 기본 생성자다.
    // JPA 쪽에서 접근할 수 있도록 protected로 둔다.
    protected Farm() {
    }

    // C 등록
    // Service가 검증한 값으로 새 Farm 객체를 만든다.
    // this.farmName은 객체의 필드이고, 오른쪽 farmName은 생성자에 들어온 값이다.
    // 실제 INSERT는 Service가 Repository에 이 객체를 저장할 때 수행된다.
    Farm(Long businessId, String farmName, String contactNumber, String address, int deliveryLeadDays) {
        this.businessId = businessId;
        this.farmName = farmName;
        this.contactNumber = contactNumber;
        this.address = address;
        this.deliveryLeadDays = deliveryLeadDays;

        // 새 농가는 활성 상태로 시작한다. 등록 시각은 서버에서 기록한다.
        this.isActive = "Y";
        this.createdAt = LocalDateTime.now();
    }

    // U 수정
    // PATCH에서 어떤 필드가 생략됐는지는 Service가 판단한다.
    // 이 메서드는 Service가 기존 값과 새 값을 합쳐 전달한 결과를 객체에 반영한다.
    void update(String farmName, String contactNumber, String address, int deliveryLeadDays) {
        this.farmName = farmName;
        this.contactNumber = contactNumber;
        this.address = address;
        this.deliveryLeadDays = deliveryLeadDays;
        this.updatedAt = LocalDateTime.now();
    }

    // D 비활성화
    // 주문 테이블이 이 농가를 참조하므로 행을 보존하고 상태만 N으로 바꾼다.
    void deactivate() {
        // 이미 비활성이면 바로 끝낸다. 같은 삭제 요청을 반복해도 수정 시각이 다시 기록되지 않는다.
        if ("N".equals(isActive)) {
            return;
        }

        this.isActive = "N";
        this.updatedAt = LocalDateTime.now();
    }

    // R 조회 및 공통 응답 변환
    // 조회 자체는 Repository가 담당한다. 이 메서드는 이미 읽은 Farm 객체를
    // API 응답용 DTO로 바꾼다. 등록·수정 결과를 반환할 때도 같은 변환을 사용한다.
    FarmResponse toResponse() {
        return new FarmDto(farmId, businessId, farmName, contactNumber, address,
                deliveryLeadDays, isActive, createdAt).toResponse();
    }
}