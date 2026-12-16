import { useMemo, useState } from 'react';
import { BY_ID, CATEGORY_NAMES } from '../../domain/catalog';
import { dayStart, e1rm, fmtDur, fmtW, isWeighted, weeklySets } from '../../domain/engine';
import { deleteSession, useStore } from '../../domain/store';
import type { Session } from '../../domain/types';
import { LineChart } from '../components/LineChart';
import { Sheet } from '../components/Sheet';

export function History() {
  const d = useStore(s => s);
  const [month, setMonth] = useState(() => { const n = new Date(); return new Date(n.getFullYear(), n.getMonth(), 1).getTime(); });
  const [open, setOpen] = useState<Session | null>(null);
  const [exSel, setExSel] = useState<string | null>(null);
  const sessions = useMemo(() => [...d.sessions].sort((a, b) => b.startedAt - a.startedAt), [d.sessions]);

  const m = new Date(month);
  const firstDow = (m.getDay() + 6) % 7;
  const daysIn = new Date(m.getFullYear(), m.getMonth() + 1, 0).getDate();
  const byDay = new Map<number, Session[]>();
  for (const s of d.sessions) { const k = dayStart(s.startedAt); byDay.set(k, [...(byDay.get(k) ?? []), s]); }
  const monthSessions = d.sessions.filter(s => { const t = new Date(s.startedAt); return t.getFullYear() === m.getFullYear() && t.getMonth() === m.getMonth(); });
  const monthSec = monthSessions.reduce((a, s) => a + (s.endedAt - s.startedAt) / 1000, 0);

  const ws = weeklySets(d);
  const cats = ['chest', 'back', 'shoulder', 'legs', 'arms', 'core'];

  const trained = [...new Set(sessions.flatMap(s => s.exercises.map(e => e.exId)))].filter(id => BY_ID[id] && isWeighted(BY_ID[id]));
  const sel = exSel ?? trained[0];
  const series = sel ? [...d.sessions].sort((a, b) => a.startedAt - b.startedAt).flatMap(s => {
    const e = s.exercises.find(x => x.exId === sel && x.unit !== 'stack');
    if (!e) return [];
    const best = Math.max(0, ...e.sets.filter(x => !x.warmup).map(x => e1rm(x, e.unit)));
    return best ? [{ x: s.startedAt, y: Math.round(best * 10) / 10 }] : [];
  }) : [];

  return (
    <div className="page">
      <div className="h1">기록</div>

      <div className="card mt18">
        <div className="row between">
          <button className="icon-btn" onClick={() => setMonth(new Date(m.getFullYear(), m.getMonth() - 1, 1).getTime())}>‹</button>
          <div className="h3">{m.getFullYear()}년 {m.getMonth() + 1}월</div>
          <button className="icon-btn" onClick={() => setMonth(new Date(m.getFullYear(), m.getMonth() + 1, 1).getTime())}>›</button>
        </div>
        <div className="mt12" style={{ display: 'grid', gridTemplateColumns: 'repeat(7,1fr)', gap: 6, textAlign: 'center' }}>
          {['월', '화', '수', '목', '금', '토', '일'].map(w => <div key={w} className="cap">{w}</div>)}
          {Array.from({ length: firstDow }).map((_, i) => <div key={'e' + i} />)}
          {Array.from({ length: daysIn }).map((_, i) => {
            const t = new Date(m.getFullYear(), m.getMonth(), i + 1).getTime();
            const ss = byDay.get(t);
            const isToday = t === dayStart(Date.now());
            return (
              <button key={i} onClick={() => ss && setOpen(ss[0])} style={{
                height: 38, borderRadius: 10, fontWeight: 700, fontSize: 14,
                background: ss ? 'var(--acc)' : 'transparent', color: ss ? 'var(--acc-ink)' : isToday ? 'var(--tx)' : 'var(--tx3)',
                boxShadow: isToday && !ss ? 'inset 0 0 0 1.5px var(--tx3)' : undefined
              }}>{i + 1}</button>
            );
          })}
        </div>
        <div className="row mt12">
          <div className="stat" style={{ background: 'var(--s2)' }}><div className="v num">{monthSessions.length}회</div><div className="k">이번 달 운동</div></div>
          <div className="stat" style={{ background: 'var(--s2)' }}><div className="v num">{fmtDur(monthSec)}</div><div className="k">이번 달 시간</div></div>
        </div>
      </div>

      <div className="card" style={{ marginTop: 14 }}>
        <div className="h3">최근 7일 부위별 세트</div>
        <div className="cap mt4">근성장 권장: 부위마다 주 10~20세트 (초록 구간)</div>
        <div className="col gap6 mt12">
          {cats.map(c => {
            const v = ws[c] ?? 0, max = 24;
            return (
              <div key={c} className="row">
                <span style={{ width: 40, fontSize: 13.5, color: 'var(--tx2)' }}>{CATEGORY_NAMES[c]}</span>
                <div className="grow" style={{ position: 'relative', height: 14, background: 'var(--s2)', borderRadius: 7 }}>
                  <div style={{ position: 'absolute', left: `${10 / max * 100}%`, width: `${10 / max * 100}%`, top: 0, bottom: 0, background: 'rgba(61,220,132,.15)' }} />
                  <div style={{ position: 'absolute', left: 0, top: 0, bottom: 0, width: `${Math.min(100, v / max * 100)}%`, background: v >= 10 ? 'var(--green)' : 'var(--tx3)', borderRadius: 7 }} />
                </div>
                <span className="num" style={{ width: 30, textAlign: 'right', fontWeight: 700, fontSize: 14 }}>{v}</span>
              </div>
            );
          })}
        </div>
      </div>

      {trained.length > 0 && (
        <div className="card" style={{ marginTop: 14 }}>
          <div className="h3">근력 성장 (추정 최대 무게)</div>
          <div className="chips scroll mt12">
            {trained.map(id => <button key={id} className={'chip' + (id === sel ? ' on' : '')} onClick={() => setExSel(id)}>{BY_ID[id].name}</button>)}
          </div>
          <div className="mt12"><LineChart points={series} unit="kg" /></div>
          <div className="cap mt4">무게 × (1 + 횟수/30). 무게와 횟수를 한 숫자로 합친 근력 지표예요.</div>
        </div>
      )}

      <div className="h3" style={{ marginTop: 22 }}>지난 운동</div>
      {sessions.length === 0 && <div className="sub mt8">첫 운동을 마치면 여기에 쌓여요.</div>}
      <div className="col gap6 mt8">
        {sessions.slice(0, 30).map(s => (
          <button key={s.id} className="card tight row" style={{ textAlign: 'left' }} onClick={() => setOpen(s)}>
            <div className="grow">
              <div className="cap">{new Date(s.startedAt).toLocaleDateString('ko-KR', { month: 'long', day: 'numeric', weekday: 'short' })}</div>
              <div style={{ fontWeight: 700 }} className="ellipsis">{s.title}</div>
            </div>
            <div style={{ textAlign: 'right' }}>
              <div className="num" style={{ fontWeight: 800 }}>{fmtDur((s.endedAt - s.startedAt) / 1000)}</div>
              <div className="cap num">{s.exercises.reduce((a, e) => a + e.sets.filter(x => !x.warmup).length, 0)}세트</div>
            </div>
          </button>
        ))}
      </div>

      {open && <SessionSheet s={open} onClose={() => setOpen(null)} />}
    </div>
  );
}

function SessionSheet({ s, onClose }: { s: Session; onClose: () => void }) {
  const [confirm, setConfirm] = useState(false);
  return (
    <Sheet onClose={onClose}>
      <div className="cap">{new Date(s.startedAt).toLocaleString('ko-KR', { month: 'long', day: 'numeric', weekday: 'short', hour: 'numeric', minute: '2-digit' })}</div>
      <div className="h2 mt4">{s.title}</div>
      <div className="sub mt4">{fmtDur((s.endedAt - s.startedAt) / 1000)} · 볼륨 {Math.round(s.volumeKg).toLocaleString()}kg</div>
      <div className="mt12">
        {s.exercises.map((e, i) => {
          const ex = BY_ID[e.exId]; const u = ex?.timeUnit === 'sec' ? '초' : ex?.timeUnit === 'min' ? '분' : '회';
          return (
            <div key={i} className="list-item" style={{ alignItems: 'flex-start' }}>
              <div className="grow">
                <div style={{ fontWeight: 700 }}>{ex?.name ?? e.exId}</div>
                <div className="cap num mt4" style={{ lineHeight: 1.6 }}>
                  {e.sets.map(x => (ex && isWeighted(ex) ? `${x.warmup ? 'W ' : ''}${fmtW(x.weight, e.unit)}×${x.reps}` : `${x.reps}${u}`)).join('   ')}
                </div>
              </div>
            </div>
          );
        })}
      </div>
      {!confirm ? <button className="btn ghost mt12" onClick={() => setConfirm(true)}>이 기록 삭제</button>
        : <button className="btn danger mt12" onClick={() => { deleteSession(s.id); onClose(); }}>정말 삭제 (되돌릴 수 없어요)</button>}
    </Sheet>
  );
}
