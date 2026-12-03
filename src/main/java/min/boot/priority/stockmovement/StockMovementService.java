package min.boot.priority.stockmovement;

import min.boot.priority.lot.LotRepository;
import min.boot.priority.product.Product;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 재고 증감 기록을 등록하고 조회한다.
 * 정정과 취소는 원본 행을 보존하고 같은 LOT에 새 증감 기록을 추가한다.
 */
@Service
public class StockMovementService {

    // 취소 키는 서버가 이 접두사에 원본 movement_id를 붙여 만든다.
    private static final String REVERSAL_KEY_PREFIX = "reversal:movement:";

    // 원장 한 행에 저장할 수 있는 증감량의 절댓값 상한이다.
    // DECIMAL(12,2)는 전체 12자리 중 소수부가 2자리라는 뜻이다.
    private static final BigDecimal MAX_DELTA_KG = new BigDecimal("9999999999.99");

    private final StockMovementRepository repository;
    private final LotRepository lotRepository;

    // LOT과 원장 기록의 조회 범위를 제한하는 사업자 ID다.
    private final Long business_id;

    // Spring이 생성자로 필요한 객체를 전달하고, @Value로 사업자 ID 설정을 읽는다.
    public StockMovementService(StockMovementRepository repository, LotRepository lotRepository,
                                @Value("${app.farm.business-id}") Long business_id) {
        this.repository = repository;
        this.lotRepository = lotRepository;
        this.business_id = business_id;
    }

    // C 등록. 요청에서 지정한 LOT에 증감 기록 한 건을 추가한다.
    @Transactional
    public RegistrationResult create(StockMovementRequest request) {
        Long lot_id = request.lot_id();
        BigDecimal quantity_delta_kg = request.quantity_delta_kg();
        if (lot_id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "lot_id is required.");
        }

        // 증감량, 재시도 확인용 키, 변동 사유를 검증한다.
        validateDelta(quantity_delta_kg);
        String idempotency_key = clientKey(request.idempotency_key());
        String reason = requiredText(request.reason(), "reason", 255);

        // LOT을 잠근 상태에서 잔량을 확인하고 새 기록을 추가한다.
        lockLot(lot_id);
        return append(lot_id, quantity_delta_kg, idempotency_key, reason);
    }

    // U 정정. 원본이 속한 LOT에 요청으로 받은 차이만큼 새 기록을 추가한다.
    @Transactional
    public RegistrationResult correct(Long movement_id, StockMovementCorrectionRequest request) {
        BigDecimal quantity_delta_kg = request.quantity_delta_kg();
        validateDelta(quantity_delta_kg);
        String idempotency_key = clientKey(request.idempotency_key());

        // 저장하는 사유에 원본 ID를 포함한다. 접두사를 붙인 최종 문자열도 255자 이하여야 한다.
        String explanation = requiredText(request.reason(), "reason", 255);
        String reason = requiredText("Correction of movement " + movement_id + ": " + explanation, "reason", 255);

        // URL로 지정한 원본을 조회하고, 정정할 LOT을 원본에서 가져온다.
        StockMovementResponse original = findById(movement_id);
        Long lot_id = original.lot_id();
        lockLot(lot_id);

        // 입고 또는 출고 품목이 참조하는 기록의 수동 정정을 거부한다.
        if (repository.countLinkedMovement(movement_id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Receipt or shipment movements cannot be corrected here.");
        }

        // 서비스는 차이를 다시 계산하지 않는다. 예를 들어 +100kg을 +80kg으로
        // 바로잡으려면 호출자가 -20kg을 보내고, 원장에는 -20kg 행이 추가된다.
        return append(lot_id, quantity_delta_kg, idempotency_key, reason);
    }

    // D 취소. 원본의 증감량과 부호가 반대인 기록을 추가한다.
    @Transactional
    public RegistrationResult reverse(Long movement_id, StockMovementReversalRequest request) {
        String explanation = requiredText(request.reason(), "reason", 255);
        String reason = requiredText("Reversal of movement " + movement_id + ": " + explanation, "reason", 255);
        StockMovementResponse original = findById(movement_id);
        Long lot_id = original.lot_id();
        lockLot(lot_id);

        // 이미 취소용으로 만들어진 행이나 입고·출고 품목이 참조하는 행은 취소를 거부한다.
        if (original.idempotency_key().startsWith(REVERSAL_KEY_PREFIX) || repository.countLinkedMovement(movement_id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only initial stock or manual adjustments can be reversed.");
        }

        // 원본 ID로 취소 키를 고정한다. 같은 원본을 다시 취소해도 같은 키를 사용한다.
        // negate()는 +20.50을 -20.50으로, -20.50을 +20.50으로 바꾼다.
        String idempotency_key = REVERSAL_KEY_PREFIX + movement_id;
        return append(lot_id, original.quantity_delta_kg().negate(), idempotency_key, reason);
    }

    // C·U 보조. 클라이언트가 보낸 키를 검증하고 서버 전용 취소 접두사를 보호한다.
    private String clientKey(String value) {
        String key = requiredText(value, "idempotency_key", 100);
        if (key.startsWith(REVERSAL_KEY_PREFIX)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "idempotency_key uses a reserved prefix.");
        }
        return key;
    }

    // C·U·D 공통. 사업자와 축종을 확인한 뒤 해당 LOT 행에 잠금을 건다.
    private void lockLot(Long lot_id) {
        // LOT에 연결된 상품의 소속과 축종으로 조회 범위를 확인한다.
        Long product_id = lotRepository.findOwnedProductId(lot_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));

        // 같은 LOT을 잠그는 요청을 순서대로 처리한다.
        // 두 요청이 같은 잔량을 동시에 읽고 각각 차감하는 상황을 막기 위한 잠금이다.
        lotRepository.findForUpdateByLotIdAndProductId(lot_id, product_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "LOT not found."));
    }

    // C·U·D 공통. 재시도와 잔량을 확인한 뒤 필요한 경우 새 원장 행을 저장한다.
    private RegistrationResult append(Long lot_id, BigDecimal quantity_delta_kg, String idempotency_key, String reason) {
        // 잔량 검사보다 먼저 같은 키의 기록을 찾는다.
        // 이후 잔량이 달라졌어도 같은 요청은 기존 성공 결과를 돌려받을 수 있다.
        Optional<StockMovement> existing = repository.findByIdempotencyKey(idempotency_key);
        if (existing.isPresent()) {
            StockMovement movement = existing.get();

            // 같은 키라도 LOT·증감량·저장 사유 중 하나가 다르면 409를 반환한다.
            if (!movement.matches(lot_id, quantity_delta_kg, reason)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key is already in use.");
            }
            return new RegistrationResult(movement.toResponse(), false);
        }

        // 원장 증감량의 합이 현재 잔량이다. 아직 기록이 없으면 0kg으로 시작한다.
        // 이번 증감량을 더한 결과가 음수면 거부한다. 정확히 0kg이 되는 것은 허용한다.
        BigDecimal balance = repository.sumForLot(lot_id).orElse(BigDecimal.ZERO);
        if (balance.add(quantity_delta_kg).signum() < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Adjustment would make stock negative.");
        }

        try {
            // 새 원장 행을 저장하고 flush하여 DB 제약조건 오류를 이 메서드에서 확인한다.
            StockMovement movement = new StockMovement(lot_id, quantity_delta_kg, idempotency_key, reason);
            return new RegistrationResult(repository.saveAndFlush(movement).toResponse(), true);
        } catch (DataIntegrityViolationException exception) {
            // 서로 다른 LOT을 잠근 요청도 같은 키를 동시에 사용할 수 있다.
            // 저장 전 조회에서 중복을 발견하지 못한 경우에는 DB의 유일키가 중복을 막는다.
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    String identifier = name == null ? violation.getSQLException().getMessage() : name;
                    if (identifier != null
                            && identifier.toUpperCase(Locale.ROOT).contains("UK_STOCK_MOVEMENTS_IDEMPOTENCY")) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key is already in use.", exception);
                    }
                }
            }
            throw exception;
        }
    }

    // R 목록 조회. 지정 사업자의 한우 상품에 연결된 원장 기록을 응답 목록으로 변환한다.
    @Transactional(readOnly = true)
    public List<StockMovementResponse> findAll() {
        return repository.findAllForBusiness(business_id, Product.CATTLE_LIVESTOCK_TYPE).stream()
                .map(StockMovement::toResponse)
                .toList();
    }

    // R 상세 조회. 이동 기록 ID와 사업자·축종 조건이 맞는 기록 한 건을 반환한다.
    @Transactional(readOnly = true)
    public StockMovementResponse findById(Long movement_id) {
        return repository.findByIdForBusiness(movement_id, business_id, Product.CATTLE_LIVESTOCK_TYPE)
                .map(StockMovement::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock movement not found."));
    }

    // C·U 공통. 0이 아닌 증감량이 컬럼 범위에 들어오는지 검사한다.
    private void validateDelta(BigDecimal quantity_delta_kg) {
        // 양수와 음수를 모두 받는다. 소수부 끝의 0을 제외하므로 -20.500은 허용된다.
        if (quantity_delta_kg == null || quantity_delta_kg.signum() == 0
                || quantity_delta_kg.abs().compareTo(MAX_DELTA_KG) > 0
                || quantity_delta_kg.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "quantity_delta_kg must be nonzero and within DECIMAL(12,2).");
        }
    }

    // 필수 문자열의 앞뒤 공백을 제거하고 최대 글자 수를 확인한다.
    private String requiredText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required.");
        }
        String normalized = value.strip();
        if (normalized.codePointCount(0, normalized.length()) > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is too long.");
        }
        return normalized;
    }

    // 컨트롤러는 created가 true면 201 Created, false면 200 OK로 응답한다.
    record RegistrationResult(StockMovementResponse movement, boolean created) {
    }
}