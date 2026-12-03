import { useEffect, useRef, useState } from 'react';
import { dateText, kg } from './data.js';

export default function DeliveryChat({ baseline }) {
  const [question, setQuestion] = useState('');
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [previousFarmId, setPreviousFarmId] = useState(null);
  const request = useRef(null);
  useEffect(() => () => request.current?.abort(), []);

  async function send(event) {
    event.preventDefault();
    const text = question.trim();
    if (!text || loading) return;
    const controller = new AbortController();
    request.current = controller;
    setLoading(true);
    setError('');
    try {
      const query = new URLSearchParams({ baseline: dateText(baseline) });
      const response = await fetch('/api/delivery-priority/chat?' + query, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ question: text, previous_farm_id: previousFarmId }),
        signal: controller.signal
      });
      if (!response.ok) throw new Error('답변을 가져오지 못했습니다. Python 서버가 실행 중인지 확인해 주세요.');
      const result = await response.json();
      setMessages(history => [...history, { question: text, ...result }]);
      setPreviousFarmId(result.needs_farm_id);
      setQuestion('');
    } catch (exception) {
      if (!controller.signal.aborted) setError(exception.message);
    } finally {
      if (!controller.signal.aborted) setLoading(false);
    }
  }

  return <details className="panel delivery-chat">
    <summary>납품 챗봇</summary>
    <div className="chat-body">
      <form onSubmit={send}>
        <label htmlFor="delivery-question">납품 질문</label>
        <div className="chat-input">
          <input id="delivery-question" value={question} onChange={event => setQuestion(event.target.value)}
            placeholder="예: 볏짚을 어느 농가에 먼저 납품해?" maxLength={300} disabled={loading} />
          <button type="submit" disabled={loading || !question.trim()}>질문 보내기</button>
        </div>
      </form>
      {loading && <p role="status">추천 데이터를 확인하고 있습니다.</p>}
      {error && <p role="alert" className="warning">{error}</p>}
      <div className="chat-history" role="log" aria-label="챗봇 대화">
        {messages.map((message, index) => <article key={index}>
          <p className="chat-question">{message.question}</p>
          <p><strong>{message.answer}</strong></p>
          {message.facts.length > 0 && <ul>
            {message.facts.map(fact => <li key={fact.order_item_id ?? fact.product_name}>
              {fact.order_item_id === undefined
                ? <>{fact.product_name} · 전체 {kg(fact.total_stock_kg * 100)} · 출고 가능 {kg(fact.available_stock_kg * 100)}</>
                : <><b>{fact.rank}위 {fact.farm_name} · {fact.product_name}</b>
                  <div>미출고 {kg(fact.remaining_kg * 100)} · 추천 출고 {kg(fact.allocation_kg * 100)}</div>
                  <div>납품 예정 {fact.delivery_date} · 예상 소진 {fact.depletion_date ?? '미산출'}</div>
                  <div>{fact.reason}</div></>}
            </li>)}
          </ul>}
          {message.ai_summary && <p>AI 설명 · {message.ai_summary}</p>}
        </article>)}
      </div>
    </div>
  </details>;
}
