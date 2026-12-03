package min.boot.priority.product;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

/**
 * 상품 엔티티를 조회하고 저장하는 저장소다.
 * JpaRepository<Product, Long>의 Product는 관리할 엔티티이고,
 * Long은 기본키인 productId의 타입이다.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    // U 수정 · D 비활성화 전 조회. 상품 ID, 사업자 ID, 축종이 일치하는 상품 행을 잠근다.
    // ForUpdate는 메서드 이름에서 용도를 드러내고, 실제 잠금은 @Lock이 설정한다.
    // 잠금은 호출한 서비스의 트랜잭션이 종료될 때 해제된다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findForUpdateByProductIdAndBusinessIdAndLivestockType(
            Long productId, Long businessId, String livestockType);

    // R 목록 조회. 지정한 사업자와 축종에 해당하는 상품을 가져온다.
    // OrderByProductIdAsc는 상품 ID가 작은 순서부터 반환한다는 뜻이다.
    List<Product> findAllByBusinessIdAndLivestockTypeOrderByProductIdAsc(
            Long businessId, String livestockType);

    // R 상세 조회. 상품 ID, 사업자 ID, 축종이 모두 일치하는 상품 한 건을 조회한다.
    // 일치하는 상품이 없으면 Optional.empty()를 반환한다.
    Optional<Product> findByProductIdAndBusinessIdAndLivestockType(
            Long productId, Long businessId, String livestockType);
}