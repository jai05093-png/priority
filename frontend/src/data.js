const DAY_MS = 86_400_000;
const seoulDate = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit'
});

export const dayNumber = date => Date.parse(date?.slice(0, 10) + 'T00:00:00Z') / DAY_MS;
export const dateText = value => Number.isFinite(value) ? new Date(value * DAY_MS).toISOString().slice(0, 10) : '—';
export const today = () => dayNumber(seoulDate.format(new Date()));
// 수량은 0.01kg 단위 정수로 바꿔 계산한다. 소수점 오차가 가용 재고 배정에 누적되는 것을 줄인다.
const units = kg => Math.round(Number(kg) * 100);
export const kg = value => new Intl.NumberFormat('ko-KR', { maximumFractionDigits: 2 }).format(value / 100) + ' kg';

export async function loadData(signal) {
  const response = await fetch('/api/delivery-priority', { signal });
  if (!response.ok) throw new Error('서버 요청 실패 (' + response.status + '): delivery-priority');
  const result = await response.json();
  const sections = ['products', 'farms', 'profiles', 'consumption', 'orders',
    'shipments', 'lots', 'movements', 'orderItems', 'shipmentItems'];
  if (!sections.every(section => Array.isArray(result?.[section]))) {
    throw new Error('납품 우선순위 조회 응답을 읽을 수 없습니다.');
  }
  return result;
}

export function summarize(data, baseline) {
  const balances = new Map();
  for (const movement of data.movements) {
    balances.set(movement.lot_id, (balances.get(movement.lot_id) ?? 0) + units(movement.quantity_delta_kg));
  }
  const shipped = new Map();
  const latestShipment = new Map();
  const shipments = new Map(data.shipments.map(row => [row.shipment_id, row]));
  for (const item of data.shipmentItems) {
    shipped.set(item.order_item_id, (shipped.get(item.order_item_id) ?? 0) + units(item.shipped_qty_kg));
    const shippedAt = shipments.get(item.shipment_id)?.shipped_at;
    if (shippedAt && shippedAt > (latestShipment.get(item.order_item_id) ?? '')) latestShipment.set(item.order_item_id, shippedAt);
  }
  const orders = new Map(data.orders.map(row => [row.order_id, row]));
  const stock = new Map();
  for (const product of data.products) {
    let total = 0, available = 0;
    for (const lot of data.lots.filter(row => row.product_id === product.product_id)) {
      const balance = balances.get(lot.lot_id) ?? 0;
      // 장부상 총재고에는 차단 LOT도 포함된다. 배정량에는 출고 가능한 LOT 잔량만 넣는다.
      total += balance;
      if (product.is_active === 'Y' && product.supply_status === 'AVAILABLE'
          && lot.quality_status === 'AVAILABLE' && dayNumber(lot.expires_on) >= baseline) {
        available += Math.max(balance, 0);
      }
    }
    stock.set(product.product_id, { total, available });
  }
  const pending = data.orderItems.map(item => ({
    ...item,
    ...orders.get(item.order_id),
    remaining: units(item.ordered_qty_kg) - (shipped.get(item.order_item_id) ?? 0)
  })).filter(item => item.remaining > 0);
  const latestFarmShipment = new Map();
  for (const item of data.orderItems) {
    const order = orders.get(item.order_id);
    const timestamp = latestShipment.get(item.order_item_id);
    if (!order || !timestamp) continue;
    const key = order.farm_id + ':' + item.product_id;
    if (timestamp > (latestFarmShipment.get(key) ?? '')) latestFarmShipment.set(key, timestamp);
  }
  return { stock, pending, latestFarmShipment };
}

export function recommend(data, summary, productId, baseline) {
  const stock = summary.stock.get(productId) ?? { total: 0, available: 0 };
  const product = data.products.find(row => row.product_id === productId);
  let available = stock.available;
  const rows = summary.pending.filter(item => item.product_id === productId).map(item => {
    const farm = data.farms.find(row => row.farm_id === item.farm_id);
    const profile = data.profiles.find(row => row.farm_id === item.farm_id && row.product_id === productId);
    const consumption = data.consumption.filter(row => row.farm_id === item.farm_id && row.product_id === productId
      && dayNumber(row.usage_date) >= baseline - 7 && dayNumber(row.usage_date) < baseline)
      .sort((a, b) => a.usage_date.localeCompare(b.usage_date));
    const mean = consumption.length ? consumption.reduce((sum, row) => sum + units(row.consumed_kg), 0) / consumption.length : 0;
    const reportDay = dayNumber(profile?.reported_at);
    const age = baseline - reportDay;
    const shippedAfterReport = profile && (summary.latestFarmShipment.get(item.farm_id + ':' + productId) ?? '') > profile.reported_at;
    // 최근 완료된 7일 중 기록이 3일 이상이고, 잔량 보고가 최근 3일 이내일 때 소진일을 추정한다.
    const depletion = mean > 0 && consumption.length >= 3 && age >= 0 && age <= 3
      ? Math.max(baseline, reportDay + Math.ceil(units(profile.reported_stock_kg) / mean)) : null;
    const delivery = dayNumber(item.expected_delivery_date);
    const urgent = delivery < baseline || (depletion !== null && depletion < delivery);
    const deadline = Math.min(delivery, depletion ?? delivery) - Number(farm?.delivery_lead_days ?? 0);
    const reason = delivery < baseline ? '납품 예정일 경과'
      : urgent ? '예정 납품 전 사료 소진 예상'
      : depletion === null ? '납품 예정일 기준 · 소진일 미산출' : '납품 예정일과 예상 소진일 기준';
    return { item, farm, profile, consumption, mean, depletion, delivery, urgent, deadline, reason, shippedAfterReport };
  // 긴급 주문부터 보고, 같은 긴급도이면 소요일을 반영한 출고 판단 기한이 빠른 순으로 배정한다.
  }).sort((a, b) => Number(b.urgent) - Number(a.urgent) || a.deadline - b.deadline
    || (a.item.ordered_at ?? '').localeCompare(b.item.ordered_at ?? '') || a.item.order_item_id - b.item.order_item_id)
    .map(row => {
      // 앞 주문에 배정한 양은 다음 주문의 가용량에서 뺀다. 이 계산은 Oracle 원장을 변경하지 않는다.
      const allocation = Math.min(available, row.item.remaining);
      available -= allocation;
      const status = product?.supply_status === 'BLOCKED' || product?.is_active !== 'Y' ? '공급 제한'
        : allocation === 0 ? '재고 부족' : allocation < row.item.remaining ? '부분 가능' : '전량 가능';
      return { ...row, allocation, status };
    });
  return { rows, stock };
}
