import { useState } from 'react';
import { bmi, bodyFat, fatLevel, navyFat } from '../../domain/body';
import { insights, MEASURE_NAMES, weightTrend } from '../../domain/insights';
import { parseInbody, parseSizeTable, PART_NAMES, type Part, type SizeTable } from '../../domain/ocr';
import { fromTable, GARMENT_NAMES, koreanSize, type Garment } from '../../domain/sizing';
import { addBody, addMeasure, toast, useStore } from '../../domain/store';
import type { BodyEntry, Measure } from '../../domain/types';
import { isNative, pickImage, readText } from '../../native/device';
import { InsightCard } from '../components/InsightCard';
import { LineChart } from '../components/LineChart';
import { NumPad } from '../components/NumPad';
import { Sheet } from '../components/Sheet';

const today = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`; };
const KEYS = ['neck', 'shoulder', 'chest', 'arm', 'waist', 'hip', 'thigh'] as const;
type MKey = typeof KEYS[number];

/** 측정 위치 상세 (위치 · 자세 · 요령 · 어디에 쓰이는지) */
const HOW: Record<MKey, { where: string; pose: string; tip: string; use: string }> = {
  neck: { where: '목젖 바로 아래, 목이 가장 가는 곳', pose: '고개는 정면, 어깨 힘 빼기', tip: '줄자 앞쪽을 살짝 아래로 기울여 목에 수직으로', use: '체지방률 계산' },
  shoulder: { where: '양쪽 어깨 가장 튀어나온 곳(어깨 바깥 둥근 근육)을 지나 한 바퀴', pose: '팔은 옆에 편하게 내리고 바로 서기', tip: '혼자 어려우면 가족 도움 · 거울로 수평 확인', use: '어깨·등 비율 → 루틴' },
  chest: { where: '젖꼭지 높이 → 겨드랑이 아래 → 등 날개뼈 아래를 지나 수평으로', pose: '팔 내리고, 숨을 편하게 내쉰 상태', tip: '등 쪽이 처지지 않게 거울로 확인', use: '옷 사이즈 (상의)' },
  arm: { where: '오른팔, 어깨와 팔꿈치 사이 가장 굵은 곳', pose: '팔을 아래로 늘어뜨리고 힘 뺀 상태', tip: '힘 줘서 재고 싶으면 매번 똑같이 힘 주고 재기', use: '팔 정체 → 집중 제안' },
  waist: { where: '배꼽 높이에서 바닥과 수평으로 한 바퀴', pose: '숨을 편하게 내쉰 끝에서 · 배에 힘 주거나 넣지 않기', tip: '가장 중요한 치수 · 매번 같은 시간(아침 공복)에', use: '뱃살 관리 · 체지방률 · 바지' },
  hip: { where: '옆에서 봤을 때 엉덩이가 가장 튀어나온 곳', pose: '발을 모으고 엉덩이 힘 빼기', tip: '줄자가 앞뒤로 수평인지 거울로 확인', use: '옷 사이즈 (하의)' },
  thigh: { where: '오른쪽, 엉덩이 아래 주름 바로 밑(사타구니에서 2~3cm 아래) 가장 굵은 곳', pose: '양발에 체중을 똑같이, 다리 힘 빼기', tip: '바지 위가 아니라 맨살에', use: '하체 정체 → 집중 제안' }
};

/** wger 실제 인체 그림 위에 줄자 위치 (200×369 좌표) */
const TAPE: Record<MKey, [number, number, number]> = {
  neck: [50, 85, 115], shoulder: [70, 47, 152], chest: [90, 57, 143], arm: [113, 41, 62], waist: [147, 66, 134], hip: [178, 61, 139], thigh: [202, 62, 100]
};

/** 선택한 위치 확대 그림 */
function TapeZoom({ k }: { k: MKey }) {
  const [y, x1, x2] = TAPE[k];
  const pad = k === 'arm' ? 22 : 20;
  const vx = x1 - pad, vw = x2 - x1 + pad * 2, vh = Math.max(46, vw * 0.62), vy = y - vh / 2;
  const rx = (x2 - x1) / 2, ry = Math.max(3, rx * 0.13);
  return (
    <svg viewBox={`${vx} ${vy} ${vw} ${vh}`} style={{ width: 118, height: Math.round(118 * vh / vw), flex: 'none', borderRadius: 10, background: '#0b0d10' }}>
      <image href="muscles/front.svg" x={0} y={0} width={200} height={369} opacity={0.6} />
      <path d={`M ${x1} ${y} A ${rx} ${ry} 0 0 1 ${x2} ${y}`} fill="none" stroke="#d4ff3a" strokeWidth={vw / 90} strokeDasharray={`${vw / 45} ${vw / 45}`} />
      <path d={`M ${x1} ${y} A ${rx} ${ry} 0 0 0 ${x2} ${y}`} fill="none" stroke="#d4ff3a" strokeWidth={vw / 40} strokeLinecap="round" />
      {k === 'waist' && <circle cx={100} cy={y + ry - 0.5} r={vw / 50} fill="#ff5a5a" />}
    </svg>
  );
}

function TapeFigure({ hi, onPick, width = 150 }: { hi: MKey | null; onPick?: (k: MKey) => void; width?: number }) {
  const h = Math.round(width * 369 / 200);
  return (
    <div style={{ position: 'relative', width, height: h, flex: 'none' }}>
      <img src="muscles/front.svg" alt="" style={{ width, height: h, opacity: .5, filter: 'grayscale(1)' }} />
      <svg viewBox="0 0 200 369" style={{ position: 'absolute', inset: 0, width, height: h }}>
        {KEYS.map((k, i) => {
          const [y, x1, x2] = TAPE[k], on = hi === k, rx = (x2 - x1) / 2, ry = Math.max(3, rx * 0.13);
          const col = on ? '#d4ff3a' : 'rgba(255,255,255,.35)';
          return (
            <g key={k} onClick={() => onPick?.(k)} style={{ cursor: 'pointer' }}>
              <rect x={x1 - 4} y={y - 9} width={x2 - x1 + 8} height={18} fill="transparent" />
              {/* 뒤쪽 반 (점선) · 앞쪽 반 (실선) */}
              <path d={`M ${x1} ${y} A ${rx} ${ry} 0 0 1 ${x2} ${y}`} fill="none" stroke={col} strokeWidth={on ? 2 : 1} strokeDasharray="3 3" />
              <path d={`M ${x1} ${y} A ${rx} ${ry} 0 0 0 ${x2} ${y}`} fill="none" stroke={col} strokeWidth={on ? 4 : 2} strokeLinecap="round" />
              {on && k === 'waist' && <circle cx={100} cy={y + ry - 1} r={2.4} fill="#ff5a5a" />}
              <circle cx={k === 'arm' ? x1 - 9 : x2 + 9} cy={y} r={on ? 8 : 6.5} fill={on ? '#d4ff3a' : '#2b313b'} />
              <text x={k === 'arm' ? x1 - 9 : x2 + 9} y={y + 3.2} textAnchor="middle" fontSize={on ? 9.5 : 8} fontWeight={800} fill={on ? '#0d0f12' : '#c8ced8'}>{i + 1}</text>
            </g>
          );
        })}
      </svg>
    </div>
  );
}

export function Body() {
  const d = useStore(s => s);
  const [wSheet, setWSheet] = useState(false);
  const [mSheet, setMSheet] = useState(false);
  const [cSheet, setCSheet] = useState(false);
  const tr = weightTrend(d);
  const last = d.body[d.body.length - 1];
  const ins = insights(d);
  const lastM = d.measures[d.measures.length - 1];
  const prevM = d.measures[d.measures.length - 2];
  const fat = bodyFat(d);
  const wAvg = tr.length ? Math.round(tr[tr.length - 1].avg * 10) / 10 : d.profile.weight;

  return (
    <div className="page">
      <div className="h1">몸 기록</div>
      {ins.length > 0 && <div className="col mt18">{ins.map(i => <InsightCard key={i.id} i={i} />)}</div>}

      <div className="card" style={{ marginTop: 14 }}>
        <div className="row between">
          <div><div className="cap">체중 · 7일 평균</div>
            <div className="h1 num" style={{ fontSize: 30 }}>{wAvg}<span className="sub"> kg</span></div></div>
          <button className="btn pri sm" onClick={() => setWSheet(true)}>오늘 기록</button>
        </div>
        {last && (last.fat || last.muscle) && <div className="cap mt4">인바디 {last.date} · 체지방 {last.fat ?? '-'}% · 골격근 {last.muscle ?? '-'}kg</div>}
        <div className="mt12">
          <LineChart points={d.body.slice(-60).map(b => ({ x: new Date(b.date).getTime(), y: b.weight }))}
            line={tr.slice(-60).map(t => ({ x: new Date(t.date).getTime(), y: t.avg }))} unit="kg" lowerIsBetter={d.profile.goal === 'fatloss' || d.profile.fatMode} />
        </div>
        <div className="cap mt8">매일 아침 화장실 다녀와서 재면 정확해요. 하루하루 숫자보다 굵은 선(7일 평균)을 보세요.</div>
      </div>

      <div className="card" style={{ marginTop: 14 }}>
        <div className="h3">체지방률 · BMI</div>
        <div className="row mt12">
          <div className="stat flat">
            <div className="v num">{fat ? <>{fat.value}<small>%</small></> : '–'}</div>
            <div className="k">{fat ? <>체지방률 · {fatLevel(d.profile.gender, fat.value).label}</> : '체지방률'}</div>
          </div>
          <div className="stat flat"><div className="v num">{bmi(d.profile, wAvg).toFixed(1)}</div><div className="k">BMI (참고)</div></div>
        </div>
        <div className="cap mt8">{fat
          ? fat.source === 'inbody' ? `인바디 기록 (${fat.date})` : `목·허리${d.profile.gender === 'female' ? '·엉덩이' : ''} 둘레와 키로 추정 (미 해군 공식, 오차 ±3~4%) · 인바디를 재면 그 값을 써요`
          : `줄자로 목과 허리${d.profile.gender === 'female' ? ', 엉덩이' : ''}만 재면 체지방률을 계산해 드려요`}</div>
        <div className="cap mt4">BMI는 근육이 많으면 높게 나와요. 체지방률과 허리둘레가 더 정확한 지표예요.</div>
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
              const good = diff === null ? null : (k === 'waist' || k === 'hip' || k === 'neck') ? diff <= 0 : diff >= 0;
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

      <button className="card" style={{ marginTop: 14, width: '100%', textAlign: 'left', display: 'block' }} onClick={() => setCSheet(true)}>
        <div className="row between"><span className="h3">👕 옷 사이즈 찾기</span><span className="cap">›</span></div>
        <div className="cap mt4">쇼핑몰 사이즈표 사진을 올리면 내 치수로 맞는 사이즈를 골라드려요 · 아우터는 한 치수 크게</div>
      </button>

      {wSheet && <WeightSheet last={last} onClose={() => setWSheet(false)} />}
      {mSheet && <MeasureSheet last={lastM} onClose={() => setMSheet(false)} />}
      {cSheet && <ClothesSheet onClose={() => setCSheet(false)} />}
    </div>
  );
}

function WeightSheet({ last, onClose }: { last?: BodyEntry; onClose: () => void }) {
  const p = useStore(s => s.profile);
  const [e, setE] = useState<BodyEntry>({ date: today(), weight: last?.weight ?? p.weight });
  const [pad, setPad] = useState<null | 'weight' | 'fat' | 'muscle'>(null);
  const [busy, setBusy] = useState(false);
  const [found, setFound] = useState<string | null>(null);
  async function fromPhoto() {
    if (!isNative) { toast('사진 인식은 폰 앱에서만 돼요'); return; }
    const img = await pickImage(); if (!img) return;
    setBusy(true);
    const lines = await readText(img);
    setBusy(false);
    if (!lines) { toast('글자를 읽지 못했어요. 밝은 곳에서 정면으로 다시 찍어주세요'); return; }
    const r = parseInbody(lines);
    const got = [r.weight && `체중 ${r.weight}`, r.fat && `체지방 ${r.fat}%`, r.muscle && `골격근 ${r.muscle}`].filter(Boolean);
    if (!got.length) { toast('인바디 숫자를 찾지 못했어요. 직접 입력해 주세요'); return; }
    setE({ ...e, weight: r.weight ?? e.weight, fat: r.fat ?? e.fat, muscle: r.muscle ?? e.muscle, date: r.date && r.date <= today() ? r.date : e.date });
    setFound(`읽은 값: ${got.join(' · ')}${r.date ? ` · ${r.date}` : ''}\n틀린 숫자는 눌러서 고친 뒤 저장하세요`);
  }
  return (
    <Sheet onClose={onClose}>
      <div className="h2">오늘 체중</div>
      <button className="btn sec mt14" onClick={fromPhoto} disabled={busy}>{busy ? '읽는 중…' : '📷 인바디 결과지 · 앱 화면 사진으로 채우기'}</button>
      {found && <div className="hint mt8" style={{ whiteSpace: 'pre-line' }}>{found}</div>}
      <div className="col mt14">
        <button className="field" onClick={() => setPad('weight')}><span className="k">체중</span><span className="v num">{e.weight}kg</span></button>
        <div className="cap mt8">인바디를 쟀다면 (선택) {e.date !== today() ? `· 측정일 ${e.date}` : ''}</div>
        <button className="field" onClick={() => setPad('fat')}><span className="k">체지방률</span><span className="v num">{e.fat ?? '-'}%</span></button>
        <button className="field" onClick={() => setPad('muscle')}><span className="k">골격근량</span><span className="v num">{e.muscle ?? '-'}kg</span></button>
      </div>
      <div className="cap mt8">사진은 폰 안에서만 읽고 저장하거나 밖으로 보내지 않아요.</div>
      <button className="btn pri mt18" onClick={() => { addBody(e); onClose(); }}>저장</button>
      {pad && <NumPad title={{ weight: '체중', fat: '체지방률', muscle: '골격근량' }[pad]} unit={pad === 'fat' ? '%' : 'kg'} decimal
        initial={(e[pad] as number | undefined) ?? 0} onClose={() => setPad(null)} onDone={v => { setE({ ...e, [pad]: v > 0 ? v : undefined }); setPad(null); }} />}
    </Sheet>
  );
}

function MeasureSheet({ last, onClose }: { last?: Measure; onClose: () => void }) {
  const p = useStore(s => s.profile);
  const [m, setM] = useState<Measure>({ date: today() });
  const [pad, setPad] = useState<MKey | null>(null);
  const [hi, setHi] = useState<MKey>('neck');
  const how = HOW[hi];
  const est = navyFat(p, { waist: m.waist ?? last?.waist, neck: m.neck ?? last?.neck, hip: m.hip ?? last?.hip });
  return (
    <Sheet onClose={onClose}>
      <div className="h2">신체 치수 (cm)</div>
      <div className="sub mt4">번호를 누르면 위치를 자세히 보여줘요. 허리 하나만 재도 의미 있어요.</div>
      <div className="row mt12" style={{ alignItems: 'flex-start', gap: 10 }}>
        <TapeFigure hi={hi} onPick={setHi} width={128} />
        <div className="col gap6 grow" style={{ minWidth: 0 }}>
          {KEYS.map((k, i) => (
            <button key={k} className="field" style={{ padding: '7px 10px', boxShadow: hi === k ? 'inset 0 0 0 1.5px var(--acc)' : undefined }}
              onClick={() => { if (hi === k) setPad(k); else setHi(k); }}>
              <span className="k"><b className="num" style={{ color: hi === k ? 'var(--acc)' : 'var(--tx3)', marginRight: 6 }}>{i + 1}</b>{MEASURE_NAMES[k]}</span>
              <span className="v num" style={{ fontSize: 15 }}>{m[k] ?? <span className="cap">{last?.[k] ? `지난 ${last[k]}` : '-'}</span>}</span>
            </button>
          ))}
        </div>
      </div>
      <div className="tape-how mt12">
        <div className="row between"><b>{KEYS.indexOf(hi) + 1}. {MEASURE_NAMES[hi]}</b><span className="tag-m s" style={{ fontSize: 11 }}>{how.use}</span></div>
        <div className="row mt8" style={{ alignItems: 'flex-start', gap: 12 }}>
          <TapeZoom k={hi} />
          <div className="grow" style={{ minWidth: 0 }}>
            <div><span className="lbl">위치</span>{how.where}</div>
            <div className="mt4"><span className="lbl">자세</span>{how.pose}</div>
          </div>
        </div>
        <div className="mt8"><span className="lbl">요령</span>{how.tip}</div>
        {hi === 'waist' && <div className="cap mt4">빨간 점 = 배꼽. 바지 허리선이 아니라 배꼽 높이예요.</div>}
        <button className="btn pri sm mt12" onClick={() => setPad(hi)}>{MEASURE_NAMES[hi]} 입력</button>
      </div>
      <div className="cap mt12">공통: 아침 공복 · 줄자는 맨살에 닿되 살이 눌리지 않게 · 2번 재서 평균</div>
      {est !== null && <div className="hint mt8">추정 체지방률 {est}% (목·허리{p.gender === 'female' ? '·엉덩이' : ''} 기준)</div>}
      <button className="btn pri mt14" disabled={!KEYS.some(k => m[k])} style={{ opacity: KEYS.some(k => m[k]) ? 1 : .4 }} onClick={() => { addMeasure(m); onClose(); }}>저장</button>
      {pad && <NumPad title={`${MEASURE_NAMES[pad]} 둘레`} unit="cm" decimal initial={m[pad] ?? last?.[pad] ?? 0} onClose={() => setPad(null)}
        onDone={v => { setM({ ...m, [pad]: v > 0 ? v : undefined }); const i = KEYS.indexOf(pad); setHi(KEYS[i + 1] ?? pad); setPad(null); }} />}
    </Sheet>
  );
}

const MANUAL_SIZES = ['S', 'M', 'L', 'XL', 'XXL'];

function ClothesSheet({ onClose }: { onClose: () => void }) {
  const d = useStore(s => s);
  const p = d.profile;
  const lat = (k: keyof Measure) => [...d.measures].reverse().find(m => m[k] !== undefined)?.[k] as number | undefined;
  const body = { chest: lat('chest'), waist: lat('waist'), hip: lat('hip'), thigh: lat('thigh') };
  const [g, setG] = useState<Garment>('top');
  const [table, setTable] = useState<SizeTable | null>(null);
  const [busy, setBusy] = useState(false);
  const [cell, setCell] = useState<null | { part: Part; i: number }>(null);
  const keyPart: Part = g === 'bottom' ? 'waist' : 'chest';
  const advice = table ? fromTable(table, body, g) : null;
  const plain = koreanSize(p, body, g);
  const need = g === 'bottom' ? !body.waist : !body.chest;

  async function fromPhoto() {
    if (!isNative) { toast('사진 인식은 폰 앱에서만 돼요 · 아래 "직접 입력"을 써주세요'); return; }
    const img = await pickImage(); if (!img) return;
    setBusy(true);
    const lines = await readText(img);
    setBusy(false);
    const t = lines ? parseSizeTable(lines) : null;
    if (!t) { toast('표를 읽지 못했어요. 표만 크게 나오게 캡처하거나 직접 입력해 주세요'); return; }
    setTable(t);
  }
  return (
    <Sheet onClose={onClose}>
      <div className="h2">옷 사이즈 찾기</div>
      <div className="chips mt14">
        {(Object.keys(GARMENT_NAMES) as Garment[]).map(k => (
          <button key={k} className={'chip' + (g === k ? ' on' : '')} onClick={() => setG(k)}>{GARMENT_NAMES[k].name}</button>
        ))}
      </div>
      <div className="cap mt8">{GARMENT_NAMES[g].desc} → <b className="acc">{GARMENT_NAMES[g].rule}</b></div>
      {need && <div className="hint down mt12">먼저 몸 탭 → 치수 재기에서 {g === 'bottom' ? '허리(+엉덩이)' : '가슴'}둘레를 재주세요</div>}

      {!need && (advice || plain) && (
        <div className="size-res mt14">
          <div className="cap">{advice ? '사이즈표 기준 추천' : '내 치수 기준 (국내 호칭)'}</div>
          <div className="big num">{(advice ?? plain)!.size}</div>
          {(advice ?? plain)!.lines.map((l, i) => <div key={i} className="cap mt4">· {l}</div>)}
          {!advice && <div className="cap mt8">브랜드마다 달라요. 사이즈표를 올리면 훨씬 정확해요.</div>}
        </div>
      )}

      <button className="btn sec mt14" onClick={fromPhoto} disabled={busy}>{busy ? '표 읽는 중…' : '📷 사이즈표 사진 · 캡처 올리기'}</button>
      {!table && <button className="btn ghost mt8" onClick={() => setTable({ sizes: MANUAL_SIZES, rows: { [keyPart]: MANUAL_SIZES.map(() => null) } })}>직접 입력 ({PART_NAMES[keyPart]})</button>}

      {table && (
        <div className="mt14" style={{ overflowX: 'auto' }}>
          <div className="cap">읽은 표 (단면 cm) · 숫자를 누르면 고칠 수 있어요</div>
          <table className="size-tbl mt8">
            <thead><tr><th />{table.sizes.map((s, i) => <th key={i} className={advice?.size === s ? 'on' : ''}>{s}</th>)}</tr></thead>
            <tbody>
              {(Object.keys(table.rows) as Part[]).map(part => (
                <tr key={part}><th>{PART_NAMES[part]}</th>
                  {table.rows[part]!.map((v, i) => <td key={i} className={advice?.size === table.sizes[i] ? 'on' : ''} onClick={() => setCell({ part, i })}>{v ?? '–'}</td>)}</tr>
              ))}
              {!table.rows[keyPart] && <tr><th>{PART_NAMES[keyPart]}</th>{table.sizes.map((_, i) => <td key={i} onClick={() => setCell({ part: keyPart, i })}>+</td>)}</tr>}
            </tbody>
          </table>
          <button className="btn ghost sm mt8" onClick={() => setTable(null)}>표 지우기</button>
        </div>
      )}
      <div className="cap mt12">사이즈표의 '단면'은 옷을 펼쳐서 잰 값이라 ×2 해서 내 둘레와 비교해요. 핏(오버핏·슬림핏)에 따라 다를 수 있으니 참고용이에요.</div>
      {cell && table && <NumPad title={`${table.sizes[cell.i]} ${PART_NAMES[cell.part]}`} unit="cm" decimal initial={table.rows[cell.part]?.[cell.i] ?? 0}
        onClose={() => setCell(null)} onDone={v => {
          const row = [...(table.rows[cell.part] ?? table.sizes.map(() => null))]; row[cell.i] = v > 0 ? v : null;
          setTable({ ...table, rows: { ...table.rows, [cell.part]: row } }); setCell(null);
        }} />}
    </Sheet>
  );
}
