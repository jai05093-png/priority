import React, { useEffect, useMemo, useRef, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { dateText, kg, loadData, recommend, summarize, today } from './data.js';
import DeliveryChat from './DeliveryChat.jsx';
import './style.css';

const items = [
  ['dashboard', '▦', '대시보드'],
  ['recommend', '⇢', '납품 우선순위']
];

function Metric({ title, value, note, symbol }) {
  return <article className="metric"><span className="metric-icon" aria-hidden="true">{symbol}</span>
    <span>{title}</span><strong>{value}</strong><small>{note}</small></article>;
}

function Dashboard({ data, summary, priority, navigate }) {
  const urgency = new Set(priority.filter(row => row.urgent).map(row => row.item.farm_id)).size;
  const stocks = [...summary.stock.values()];
  const sum = key => stocks.reduce((total, stock) => total + stock[key], 0);
  const openOrders = new Set(summary.pending.map(item => item.order_id)).size;
  const drafts = data.shipments.filter(row => row.shipment_status === 'DRAFT').length;
  const farms = data.farms.filter(row => row.is_active === 'Y').length;
  return <>
    <section className="hero">
      <span>납품 우선순위</span>
      <h2>{urgency ? <>먼저 확인할 농가가 <b>{urgency}곳</b> 있습니다.</> : '납품 예정 주문을 확인하세요.'}</h2>
      <p>소진 예상과 출고 가능량을 함께 확인하세요.</p>
      <button onClick={() => navigate('recommend')}>납품 우선순위 보기 <span aria-hidden="true">→</span></button>
    </section>
    <div className="metrics">
      <Metric title="현재 재고" value={kg(sum('total'))} note={'가용 재고 ' + kg(sum('available'))} symbol="▤" />
      <Metric title="미출고 주문" value={openOrders + '건'} note="확정 주문 중 미출고 수량 보유" symbol="□" />
      <Metric title="출고 초안" value={drafts + '건'} note="확정 전 출고" symbol="⇢" />
      <Metric title="관리 중인 농가" value={farms + '곳'} note="활성 농가" symbol="⌂" />
    </div>
    <section className="panel">
      <h2>품목별 재고</h2>
      <div className="inventory">{data.products.map(product => {
        const { total, available } = summary.stock.get(product.product_id);
        return <button key={product.product_id} onClick={() => navigate('recommend', product.product_id)}>
          <span><strong>{product.product_name}</strong><small>{product.product_code}</small></span>
          <span><strong>{kg(available)}</strong><small>실제 재고 {kg(total)}</small></span>
          <span aria-hidden="true">→</span>
        </button>;
      })}</div>
      {!data.products.length && <p className="empty">조회할 상품이 없습니다.</p>}
    </section>
  </>;
}

function FarmDetail({ row }) {
  const max = Math.max(1, ...row.consumption.map(record => Number(record.consumed_kg)));
  return <div className="farm-detail">
    <div><strong>최근 보고 잔량</strong>
      <p>{row.profile ? kg(Number(row.profile.reported_stock_kg) * 100) : '미보고'}</p>
      {row.profile && <small>{row.profile.reported_at.replace('T', ' ')}</small>}
      {row.shippedAfterReport && <p className="warning">보고 이후 출고 이력이 있어 잔량을 재확인해야 합니다.</p>}
    </div>
    <div><strong>최근 7일 소비 기록</strong>
      {row.consumption.length ? <div className="bars">{row.consumption.map(record =>
        <div className="bar" key={record.consumption_id}>
          <span>{record.usage_date.slice(5)}</span>
          <meter min="0" max={max} value={Number(record.consumed_kg)} aria-label={record.usage_date + ' 소비량'} />
          <b>{kg(Number(record.consumed_kg) * 100)}</b>
        </div>)}</div> : <p>기록이 없습니다.</p>}
    </div>
  </div>;
}

function RecommendationExplanation({ row, baseline }) {
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const request = useRef(null);
  useEffect(() => () => request.current?.abort(), []);

  async function loadExplanation() {
    const controller = new AbortController();
    request.current = controller;
    setLoading(true);
    setResult(null);
    setError('');
    try {
      const { product_id, order_item_id } = row.item;
      const path = `/api/delivery-priority/${product_id}/items/${order_item_id}/explanation`;
      const response = await fetch(path + '?' + new URLSearchParams({ baseline: dateText(baseline) }), {
        signal: controller.signal
      });
      if (response.status === 404) throw new Error('추천 데이터가 바뀌었습니다. 화면 데이터를 새로고침해 주세요.');
      if (!response.ok) throw new Error('AI 설명을 불러오지 못했습니다. Python 서버가 실행 중인지 확인해 주세요.');
      const data = await response.json();
      const current = data.recommendation;
      if (Math.round(current.remaining_kg * 100) !== row.item.remaining
          || Math.round(current.allocation_kg * 100) !== row.allocation
          || current.reason !== row.reason) {
        throw new Error('추천 데이터가 바뀌었습니다. 화면 데이터를 새로고침해 주세요.');
      }
      setResult(data);
    } catch (exception) {
      if (!controller.signal.aborted) setError(exception.message);
    } finally {
      if (!controller.signal.aborted) setLoading(false);
    }
  }

  return <div className="ai-explanation">
    <button type="button" onClick={loadExplanation} disabled={loading}>
      {result ? '설명 다시 받기' : 'AI 추천 이유 보기'}
    </button>
    {loading && <p role="status">AI가 추천 이유를 작성하고 있습니다.</p>}
    {error && <p role="alert" className="warning">{error}</p>}
    {result && <div role="status">
      <strong>{result.ai_generated ? 'AI 추천 설명' : '기본 추천 근거'}</strong>
      <p>{result.explanation.summary}</p>
      <p><b>확인할 항목</b> {result.explanation.check}</p>
    </div>}
  </div>;
}
 
function Priority({ products, selected, setSelected, result, baseline }) {
  return <>
    <section className="panel filter"><label htmlFor="product">사료 품목</label>
      <select id="product" value={selected ?? ''} onChange={event => setSelected(Number(event.target.value))}>
        {!products.length && <option value="">조회할 상품 없음</option>}
        {products.map(product => <option key={product.product_id} value={product.product_id}>{product.product_name}</option>)}
      </select>
      <div className="stock-pair"><span>전체 재고 <b>{kg(result.stock.total)}</b></span>
        <span>출고 가능 <b>{kg(result.stock.available)}</b></span></div>
    </section>
    <DeliveryChat key={baseline} baseline={baseline} />
    <section className="panel ranking">
      <div className="section-heading"><h2>추천 순서</h2><small>가용 재고 기준 · 실제 출고는 출고 관리에서 확정</small></div>
      {!result.rows.length && <p className="empty">선택한 품목에 미출고 주문이 없습니다.</p>}
      {result.rows.map((row, index) => <details key={row.item.order_item_id} className="order">
        <summary>
          <span className="rank">{index + 1}</span>
          <span className="farm-name"><strong>{row.farm?.farm_name ?? '농가 ' + row.item.farm_id}</strong>
            <small>{row.reason}</small></span>
          <span className={'badge ' + (row.urgent ? 'urgent' : '')}>{row.urgent ? '긴급' : row.status}</span>
          <span className="data"><small>납품 예정</small><b>{dateText(row.delivery)}</b></span>
          <span className="data"><small>예상 소진</small><b>{row.depletion === null ? '미산출' : dateText(row.depletion)}</b></span>
          <span className="data"><small>미출고량</small><b>{kg(row.item.remaining)}</b></span>
          <span className="data allocated"><small>{row.status}</small><b>{kg(row.allocation)}</b></span>
          <span className="expand" aria-hidden="true">⌄</span>
        </summary>
        <FarmDetail row={row} />
        <RecommendationExplanation row={row} baseline={baseline} />
      </details>)}
    </section>
  </>;
}

function App() {
  const [page, setPage] = useState(() => location.hash === '#recommend' ? 'recommend' : 'dashboard');
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [reload, setReload] = useState(0);
  const [selected, setSelected] = useState(null);
  const baseline = today();
  useEffect(() => {
    const sync = () => setPage(location.hash === '#recommend' ? 'recommend' : 'dashboard');
    window.addEventListener('hashchange', sync);
    return () => window.removeEventListener('hashchange', sync);
  }, []);
  useEffect(() => {
    const controller = new AbortController();
    loadData(controller.signal).then(result => {
      setData(result);
      setSelected(previous => result.products.some(product => product.product_id === previous)
        ? previous : result.products[0]?.product_id ?? null);
    }).catch(exception => { if (!controller.signal.aborted) setError(exception.message); });
    return () => controller.abort();
  }, [reload]);
  const summary = useMemo(() => data && summarize(data, baseline), [data, baseline]);
  const priorities = useMemo(() => data ? new Map(data.products.map(product => [
    product.product_id, recommend(data, summary, product.product_id, baseline)
  ])) : new Map(), [data, summary, baseline]);
  function navigate(next, productId) {
    if (productId !== undefined) setSelected(productId);
    location.hash = next;
    setPage(next);
    window.scrollTo(0, 0);
  }
  return <div className="layout">
    <aside className="sidebar"><a className="brand" href="#dashboard"><span>F</span>FeedBridge</a>
      <nav aria-label="주 메뉴">{items.map(([key, symbol, label]) =>
        <a key={key} href={'#' + key} aria-current={page === key ? 'page' : undefined}>
          <span aria-hidden="true">{symbol}</span>{label}</a>)}</nav>
    </aside>
    <div className="workspace"><header className="top"><b>FeedBridge</b><span>운영 관리</span>
      <button disabled={!data && !error} onClick={() => { setData(null); setError(''); setReload(value => value + 1); }}>데이터 새로고침</button>
    </header>
    <main>
      <div className="title"><div><h1>{page === 'recommend' ? '납품 우선순위' : '유통 운영 대시보드'}</h1>
        <p>{page === 'recommend' ? '품목별 재고와 농가 소진 위험을 함께 확인하세요.' : '재고와 미출고 현황을 한눈에 확인하세요.'}</p></div>
        <time dateTime={dateText(baseline)}>{dateText(baseline)} 기준</time></div>
      {error ? <p className="panel warning" role="alert">{error}</p> : !data ? <p className="panel" role="status">데이터를 불러오는 중입니다.</p>
        : page === 'recommend' ? <Priority products={data.products} selected={selected} setSelected={setSelected} baseline={baseline}
            result={priorities.get(selected) ?? { rows: [], stock: { total: 0, available: 0 } }} />
        : <Dashboard data={data} summary={summary} priority={[...priorities.values()].flatMap(value => value.rows)} navigate={navigate} />}
    </main></div>
  </div>;
}

createRoot(document.getElementById('root')).render(<App />);
