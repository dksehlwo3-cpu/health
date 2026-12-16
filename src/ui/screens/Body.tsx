import { useState } from 'react';
import { insights, MEASURE_NAMES, weightTrend } from '../../domain/insights';
import { addBody, addMeasure, useStore } from '../../domain/store';
import type { BodyEntry, Measure } from '../../domain/types';
import { InsightCard } from '../components/InsightCard';
import { LineChart } from '../components/LineChart';
import { NumPad } from '../components/NumPad';
import { Sheet } from '../components/Sheet';

const today = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`; };
const KEYS = ['waist', 'hip', 'chest', 'shoulder', 'arm', 'thigh'] as const;
type MKey = typeof KEYS[number];
const HOW: Record<MKey, string> = {
  waist: '배꼽 높이, 숨을 편하게 내쉰 상태',
  hip: '엉덩이에서 가장 튀어나온 곳',
  chest: '젖꼭지 높이, 팔은 내린 채',
  shoulder: '양 어깨 가장 바깥쪽을 한 바퀴',
  arm: '힘 뺀 상태로 팔 가장 굵은 곳 (오른팔)',
  thigh: '사타구니 바로 아래 가장 굵은 곳 (오른쪽)'
};

/** 측정 위치 그림 */
function TapeFigure({ hi }: { hi: MKey | null }) {
  const y: Record<MKey, [number, number, number]> = { shoulder: [62, 38, 122], chest: [82, 50, 110], waist: [118, 54, 106], hip: [146, 52, 108], arm: [92, 112, 132], thigh: [180, 82, 106] };
  return (
    <svg viewBox="0 0 160 260" style={{ width: 120, height: 195, flex: 'none' }} aria-hidden>
      <g fill="#2b313b">
        <circle cx="80" cy="30" r="17" /><rect x="50" y="52" width="60" height="100" rx="18" />
        <rect x="28" y="56" width="20" height="80" rx="10" /><rect x="112" y="56" width="20" height="80" rx="10" />
        <rect x="53" y="146" width="24" height="100" rx="11" /><rect x="83" y="146" width="24" height="100" rx="11" />
      </g>
      {KEYS.map(k => { const [yy, x1, x2] = y[k]; const on = hi === k; return (
        <line key={k} x1={x1} x2={x2} y1={yy} y2={yy} stroke={on ? 'var(--acc)' : '#5b6472'} strokeWidth={on ? 5 : 2} strokeLinecap="round" />
      ); })}
    </svg>
  );
}

export function Body() {
  const d = useStore(s => s);
  const [wSheet, setWSheet] = useState(false);
  const [mSheet, setMSheet] = useState(false);
  const tr = weightTrend(d);
  const last = d.body[d.body.length - 1];
  const ins = insights(d);
  const lastM = d.measures[d.measures.length - 1];
  const prevM = d.measures[d.measures.length - 2];

  return (
    <div className="page">
      <div className="h1">몸 기록</div>
      {ins.length > 0 && <div className="col mt18">{ins.map(i => <InsightCard key={i.id} i={i} />)}</div>}

      <div className="card mt14" style={{ marginTop: 14 }}>
        <div className="row between">
          <div><div className="cap">체중 · 7일 평균</div>
            <div className="h1 num" style={{ fontSize: 30 }}>{tr.length ? (Math.round(tr[tr.length - 1].avg * 10) / 10) : d.profile.weight}<span className="sub"> kg</span></div></div>
          <button className="btn pri sm" onClick={() => setWSheet(true)}>오늘 기록</button>
        </div>
        {last && (last.fat || last.muscle) && <div className="cap mt4">인바디 · 체지방 {last.fat ?? '-'}% · 골격근 {last.muscle ?? '-'}kg</div>}
        <div className="mt12">
          <LineChart points={d.body.slice(-60).map(b => ({ x: new Date(b.date).getTime(), y: b.weight }))}
            line={tr.slice(-60).map(t => ({ x: new Date(t.date).getTime(), y: t.avg }))} unit="kg" lowerIsBetter={d.profile.goal === 'fatloss' || d.profile.fatMode} />
        </div>
        <div className="cap mt8">매일 아침 화장실 다녀와서 재면 정확해요. 하루하루 숫자보다 굵은 선(7일 평균)을 보세요.</div>
      </div>

      <div className="card" style={{ marginTop: 14 }}>
        <div className="row between">
          <div><div className="h3">신체 치수</div><div className="cap">{lastM ? `${lastM.date} 측정` : '아직 없어요'}</div></div>
          <button className="btn sec sm" onClick={() => setMSheet(true)}>치수 재기</button>
        </div>
        {lastM && (
          <div className="mt12">
            {KEYS.filter(k => lastM[k] !== undefined).map(k => {
              const v = lastM[k]!, p = prevM?.[k];
              const diff = p !== undefined ? Math.round((v - p) * 10) / 10 : null;
              const good = diff === null ? null : (k === 'waist' || k === 'hip') ? diff <= 0 : diff >= 0;
              return (
                <div className="list-item" key={k}>
                  <span className="grow">{MEASURE_NAMES[k]}</span>
                  <span className="num" style={{ fontWeight: 750 }}>{v}cm</span>
                  {diff !== null && <span className="num cap" style={{ width: 56, textAlign: 'right', color: diff === 0 ? undefined : good ? 'var(--green)' : 'var(--orange)' }}>{diff > 0 ? '+' : ''}{diff}</span>}
                </div>
              );
            })}
          </div>
        )}
        {d.measures.filter(m => m.waist).length >= 2 && (
          <div className="mt12"><div className="cap">허리둘레 추세</div>
            <LineChart points={d.measures.filter(m => m.waist).map(m => ({ x: new Date(m.date).getTime(), y: m.waist! }))} unit="cm" lowerIsBetter height={110} /></div>
        )}
      </div>

      {wSheet && <WeightSheet last={last} onClose={() => setWSheet(false)} />}
      {mSheet && <MeasureSheet last={lastM} onClose={() => setMSheet(false)} />}
    </div>
  );
}

function WeightSheet({ last, onClose }: { last?: BodyEntry; onClose: () => void }) {
  const p = useStore(s => s.profile);
  const [e, setE] = useState<BodyEntry>({ date: today(), weight: last?.weight ?? p.weight });
  const [pad, setPad] = useState<null | 'weight' | 'fat' | 'muscle'>(null);
  return (
    <Sheet onClose={onClose}>
      <div className="h2">오늘 체중</div>
      <div className="col mt18">
        <button className="field" onClick={() => setPad('weight')}><span className="k">체중</span><span className="v num">{e.weight}kg</span></button>
        <div className="cap mt8">인바디를 쟀다면 (선택)</div>
        <button className="field" onClick={() => setPad('fat')}><span className="k">체지방률</span><span className="v num">{e.fat ?? '-'}%</span></button>
        <button className="field" onClick={() => setPad('muscle')}><span className="k">골격근량</span><span className="v num">{e.muscle ?? '-'}kg</span></button>
      </div>
      <button className="btn pri mt18" onClick={() => { addBody(e); onClose(); }}>저장</button>
      {pad && <NumPad title={{ weight: '체중', fat: '체지방률', muscle: '골격근량' }[pad]} unit={pad === 'fat' ? '%' : 'kg'} decimal
        initial={(e[pad] as number | undefined) ?? 0} onClose={() => setPad(null)} onDone={v => { setE({ ...e, [pad]: v > 0 ? v : undefined }); setPad(null); }} />}
    </Sheet>
  );
}

function MeasureSheet({ last, onClose }: { last?: Measure; onClose: () => void }) {
  const [m, setM] = useState<Measure>({ date: today() });
  const [pad, setPad] = useState<MKey | null>(null);
  const [hi, setHi] = useState<MKey | null>('waist');
  return (
    <Sheet onClose={onClose}>
      <div className="h2">신체 치수 (cm)</div>
      <div className="sub mt4">재고 싶은 곳만 눌러서 입력하세요. 허리 하나만 재도 충분히 의미 있어요.</div>
      <div className="row mt12" style={{ alignItems: 'flex-start' }}>
        <TapeFigure hi={hi} />
        <div className="col gap6 grow">
          {KEYS.map(k => (
            <button key={k} className="field" style={{ padding: '9px 12px', boxShadow: hi === k ? 'inset 0 0 0 1.5px var(--acc)' : undefined }}
              onClick={() => { setHi(k); setPad(k); }}>
              <span className="k">{MEASURE_NAMES[k]}</span>
              <span className="v num" style={{ fontSize: 15 }}>{m[k] ?? <span className="cap">{last?.[k] ? `지난 ${last[k]}` : '-'}</span>}</span>
            </button>
          ))}
        </div>
      </div>
      {hi && <div className="g-tip mt12">📏 {MEASURE_NAMES[hi]}: {HOW[hi]}</div>}
      <button className="btn pri mt18" disabled={!KEYS.some(k => m[k])} style={{ opacity: KEYS.some(k => m[k]) ? 1 : .4 }} onClick={() => { addMeasure(m); onClose(); }}>저장</button>
      {pad && <NumPad title={`${MEASURE_NAMES[pad]} 둘레`} unit="cm" decimal initial={m[pad] ?? last?.[pad] ?? 0} onClose={() => setPad(null)}
        onDone={v => { setM({ ...m, [pad]: v > 0 ? v : undefined }); const i = KEYS.indexOf(pad); setHi(KEYS[i + 1] ?? pad); setPad(null); }} />}
    </Sheet>
  );
}
