import { useEffect, useState } from 'react';
import { BY_ID, CATEGORY_NAMES, EXERCISES, MUSCLE_NAMES } from '../../domain/catalog';
import { fmtClock, fmtDur, fmtNum, fmtW, isWeighted, lastSetsFor, snap, unitLabel } from '../../domain/engine';
import {
  addExercise, addSet, adjustRest, cancelWorkout, changeRest, changeStep, changeUnit, finishWorkout, moveExercise, pipInfo, removeExercise,
  removeSet, rerollCheat, setCurrent, setFeedback, setReps, setWeight, skipRest, stepWeight, swapExercise, toggleSet, useStore, type FinishSummary
} from '../../domain/store';
import { sessionKcal } from '../../domain/body';
import { fmtMD } from '../../domain/cheat';
import type { ActiveExercise, Feedback, Unit } from '../../domain/types';
import { IcCheck, IcChevL, IcChevR, IcClose, IcInfo, IcMore } from '../components/Icons';
import { MuscleSticker } from '../components/MuscleSticker';
import { NumPad } from '../components/NumPad';
import { Sheet } from '../components/Sheet';
import { GuideSheet } from './Guide';
import { Haptics, ImpactStyle } from '@capacitor/haptics';

type Dlg = null | { t: 'w' | 'r'; si: number } | { t: 'unit' } | { t: 'step' } | { t: 'rest' } | { t: 'more' } | { t: 'swap' } | { t: 'add' }
  | { t: 'list' } | { t: 'guide' } | { t: 'finish' } | { t: 'cancel' } | { t: 'done'; s: FinishSummary };

function useNow(ms = 250) {
  const [n, setN] = useState(Date.now());
  useEffect(() => { const i = setInterval(() => setN(Date.now()), ms); return () => clearInterval(i); }, [ms]);
  return n;
}

export function Workout({ onMinimize, onDone }: { onMinimize: () => void; onDone: () => void }) {
  const a = useStore(s => s.active);
  const data = useStore(s => s);
  const now = useNow();
  const [dlg, setDlg] = useState<Dlg>(null);

  if (!a) {
    if (dlg?.t === 'done') return <DoneScreen s={dlg.s} onClose={() => { setDlg(null); onDone(); }} />;
    return null;
  }
  const ei = a.current;
  const e = a.plan.exercises[ei];
  const ex = BY_ID[e.exId];
  const weighted = isWeighted(ex);
  const elapsed = (now - a.startedAt) / 1000;
  const restLeft = a.restEndAt ? (a.restEndAt - now) / 1000 : 0;
  const prev = lastSetsFor(data, e.exId);
  const repU = ex.timeUnit === 'sec' ? '초' : ex.timeUnit === 'min' ? '분' : '회';
  let workNo = 0;

  return (
    <div className="wo">
      <div className="wo-head">
        <button className="icon-btn" onClick={onMinimize} aria-label="최소화"><span style={{ width: 22, display: 'flex', transform: 'rotate(-90deg)' }}><IcChevL /></span></button>
        <div className="grow">
          <div className="cap ellipsis">{a.plan.title}</div>
          <div className="wo-clock num">{fmtClock(elapsed)}</div>
        </div>
        <button className="btn pri sm" onClick={() => setDlg({ t: 'finish' })}>완료</button>
      </div>
      <div className="segs">
        {a.plan.exercises.map((x, i) => (
          <button key={i} className={i === ei ? 'cur' : x.sets.every(s => s.done) ? 'done' : ''} onClick={() => setCurrent(i)} aria-label={`${i + 1}번째 운동`} />
        ))}
      </div>

      <div className="wo-body">
        <div className="row" style={{ alignItems: 'flex-start' }}>
          <div className="grow">
            <div className="cap">{ei + 1} / {a.plan.exercises.length} · {CATEGORY_NAMES[ex.category]}{e.swappedFrom ? ` · ${e.swappedFrom}에서 교체` : ''}</div>
            <div className="h1" style={{ fontSize: 24, marginTop: 2 }}>{ex.name}</div>
            <div className="cap mt4">{ex.primary.map(m => MUSCLE_NAMES[m]).join(' · ')} · {ex.tempo}</div>
          </div>
          <button className="icon-btn" onClick={() => setDlg({ t: 'more' })} aria-label="더보기"><span style={{ width: 22, display: 'flex' }}><IcMore /></span></button>
        </div>

        <button className="row mt12" style={{ width: '100%', alignItems: 'stretch', gap: 12 }} onClick={() => setDlg({ t: 'guide' })}>
          <MuscleSticker primary={ex.primary} secondary={ex.secondary} height={128} />
          <div className="card tight grow" style={{ textAlign: 'left', display: 'flex', flexDirection: 'column', justifyContent: 'space-between' }}>
            <div style={{ fontSize: 13.5, lineHeight: 1.5 }}><b style={{ color: 'var(--blue)' }}>세팅</b> {ex.setup[0]}</div>
            <div className="row gap6 mt8" style={{ color: 'var(--blue)', fontSize: 13, fontWeight: 700 }}><span style={{ width: 16, display: 'flex' }}><IcInfo /></span>사용법 · 꿀팁 · 주의점</div>
          </div>
        </button>

        <div className="chips mt12">
          {weighted && <button className="chip" onClick={() => setDlg({ t: 'unit' })}>단위 {unitLabel(e.unit)} ▾</button>}
          {weighted && <button className="chip" onClick={() => setDlg({ t: 'step' })}>한 칸 {fmtW(e.step, e.unit)} ▾</button>}
          {ex.kind !== 'cardio' && <button className="chip" onClick={() => setDlg({ t: 'rest' })}>휴식 {fmtClock(e.rest)}{data.profile.restFixed > 0 && data.settings[e.exId]?.restManual !== true ? ' · 전체' : ''} ▾</button>}
        </div>

        {e.hint && <div className={'hint mt12' + (e.trend === 'DOWN' ? ' down' : '')}>{e.hint}</div>}

        <div className="col gap6 mt12">
          {e.sets.map((s, si) => {
            if (!s.warmup) workNo++;
            const p = !s.warmup ? prev?.sets[workNo - 1] : undefined;
            return (
              <div key={si}>
                <div className={'set-row' + (s.done ? ' done' : s.warmup ? ' warm' : '')}>
                  <div className="set-no num" style={s.warmup ? { color: 'var(--orange)' } : undefined}>{s.warmup ? 'W' : workNo}</div>
                  {weighted ? (
                    <div className="stepper">
                      <button className="pm" onClick={() => stepWeight(ei, si, -1)}>−</button>
                      <button className="val num" onClick={() => setDlg({ t: 'w', si })}>{fmtNum(s.weight)}<small>{unitLabel(e.unit)}</small></button>
                      <button className="pm" onClick={() => stepWeight(ei, si, 1)}>+</button>
                    </div>
                  ) : <div className="cap" style={{ textAlign: 'center' }}>{ex.kind === 'cardio' ? '유산소' : '맨몸'}</div>}
                  <div className="stepper">
                    <button className="pm" onClick={() => setReps(ei, si, s.reps - (ex.timeUnit === 'sec' ? 5 : 1))}>−</button>
                    <button className="val num" onClick={() => setDlg({ t: 'r', si })}>{s.reps}<small>{repU}</small></button>
                    <button className="pm" onClick={() => setReps(ei, si, s.reps + (ex.timeUnit === 'sec' ? 5 : 1))}>+</button>
                  </div>
                  <button className={'check' + (s.done ? ' on' : '')} onClick={() => { if (!s.done) Haptics.impact({ style: ImpactStyle.Medium }).catch(() => {}); toggleSet(ei, si); }} aria-label="세트 완료"><IcCheck /></button>
                </div>
                {p && !s.done && <div className="prev num">지난번 {weighted ? fmtW(p.weight, prev!.unit) + ' × ' : ''}{p.reps}{repU}</div>}
              </div>
            );
          })}
        </div>
        <div className="row mt8">
          <button className="chip" onClick={() => addSet(ei)}>+ 세트</button>
          <button className="chip" onClick={() => removeSet(ei)}>− 세트</button>
          <span className="grow" />
          {weighted && e.sets.filter(s => !s.warmup).length > 1 && <span className="cap">1세트 무게를 바꾸면 아래도 같이 바뀌어요</span>}
        </div>

        {ex.kind !== 'cardio' && (
          <div className="mt18">
            <div className="cap">오늘 이 운동 어땠어요? (다음 무게에 반영)</div>
            <div className="chips mt8">
              {([['good', '딱 좋음'], ['heavy', '무거웠음'], ['pain', '관절 불편']] as [Feedback, string][]).map(([k, t]) => (
                <button key={k} className={'chip' + (e.feedback === k ? ' on' : '')} onClick={() => setFeedback(ei, k)}>{t}</button>
              ))}
            </div>
          </div>
        )}
      </div>

      <div className="wo-foot">
        {restLeft > 0 ? (
          <div className={'rest' + (restLeft <= 5 ? ' urgent' : '')}>
            <div className="row between">
              <div className="t num">{fmtClock(Math.ceil(restLeft))}</div>
              <div className="cap ellipsis" style={{ textAlign: 'right', maxWidth: '60%' }}>휴식 중<br />{a.restLabel}</div>
            </div>
            <div className="bar"><i style={{ width: `${Math.max(0, Math.min(100, restLeft / a.restTotal * 100))}%` }} /></div>
            <div className="row gap6" style={{ marginBottom: 8 }}>
              <button className="btn sec sm grow" onClick={() => adjustRest(-15)}>−15초</button>
              <button className="btn sec sm grow" onClick={() => adjustRest(15)}>+15초</button>
              <button className="btn pri sm grow" onClick={skipRest}>건너뛰기</button>
            </div>
            <div className="cap">화면을 꺼도, 다른 앱을 봐도 끝나면 이어폰으로 알려드려요</div>
          </div>
        ) : (
          <div className="row">
            <button className="btn sec" style={{ width: 64 }} disabled={ei === 0} onClick={() => setCurrent(ei - 1)} aria-label="이전 운동"><span style={{ width: 24, display: 'flex', opacity: ei === 0 ? .3 : 1 }}><IcChevL /></span></button>
            <button className="btn sec grow" onClick={() => setDlg({ t: 'list' })}>전체 {a.plan.exercises.length}종목 보기</button>
            <button className="btn sec" style={{ width: 64 }} disabled={ei === a.plan.exercises.length - 1} onClick={() => setCurrent(ei + 1)} aria-label="다음 운동"><span style={{ width: 24, display: 'flex', opacity: ei === a.plan.exercises.length - 1 ? .3 : 1 }}><IcChevR /></span></button>
          </div>
        )}
      </div>

      {dlg?.t === 'w' && <NumPad title={`${ex.name} 무게`} unit={unitLabel(e.unit)} initial={e.sets[dlg.si].weight} decimal
        onClose={() => setDlg(null)} onDone={v => { setWeight(ei, dlg.si, v); setDlg(null); }} />}
      {dlg?.t === 'r' && <NumPad title={`${ex.name} ${repU === '회' ? '횟수' : '시간'}`} unit={repU} initial={e.sets[dlg.si].reps} decimal={false}
        onClose={() => setDlg(null)} onDone={v => { setReps(ei, dlg.si, v); setDlg(null); }} />}
      {dlg?.t === 'unit' && <UnitSheet e={e} onPick={u => { changeUnit(ei, u); setDlg(null); }} onClose={() => setDlg(null)} />}
      {dlg?.t === 'step' && <StepSheet e={e} onPick={(v, b) => { changeStep(ei, v, b); setDlg(null); }} onClose={() => setDlg(null)} />}
      {dlg?.t === 'rest' && <RestSheet e={e} fixed={data.profile.restFixed} onPick={(v, all) => { changeRest(ei, v, all); setDlg(null); }} onClose={() => setDlg(null)} />}
      {dlg?.t === 'guide' && <GuideSheet exId={e.exId} onClose={() => setDlg(null)} />}
      {dlg?.t === 'more' && (
        <Sheet onClose={() => setDlg(null)}>
          <div className="col">
            <button className="btn sec" onClick={() => setDlg({ t: 'swap' })}>기구 바꾸기 (사람 있음 · 없음)</button>
            <button className="btn sec" onClick={() => setDlg({ t: 'add' })}>운동 추가</button>
            <div className="row">
              <button className="btn sec" onClick={() => { moveExercise(ei, -1); setDlg(null); }}>순서 앞으로</button>
              <button className="btn sec" onClick={() => { moveExercise(ei, 1); setDlg(null); }}>순서 뒤로</button>
            </div>
            <button className="btn danger" onClick={() => { removeExercise(ei); setDlg(null); }}>이 운동 빼기</button>
            <button className="btn ghost" onClick={() => setDlg({ t: 'cancel' })}>운동 전체 취소</button>
          </div>
        </Sheet>
      )}
      {(dlg?.t === 'swap' || dlg?.t === 'add') && (
        <ExercisePicker title={dlg.t === 'swap' ? `${ex.name} 대신` : '운동 추가'}
          first={dlg.t === 'swap' ? ex.alts : []} category={dlg.t === 'swap' ? ex.category : undefined}
          onClose={() => setDlg(null)} onPick={id => { if (dlg.t === 'swap') swapExercise(ei, id); else addExercise(id); setDlg(null); }} />
      )}
      {dlg?.t === 'list' && (
        <Sheet onClose={() => setDlg(null)}>
          <div className="h2">오늘 운동</div>
          <div className="mt12">
            {a.plan.exercises.map((x, i) => {
              const xe = BY_ID[x.exId]; const dn = x.sets.filter(s => s.done).length;
              return (
                <button key={i} className="list-item" style={{ width: '100%', textAlign: 'left' }} onClick={() => { setCurrent(i); setDlg(null); }}>
                  <span className="num" style={{ width: 22, color: 'var(--tx3)', fontWeight: 700 }}>{i + 1}</span>
                  <span className="grow ellipsis" style={{ fontWeight: i === ei ? 800 : 600, color: i === ei ? 'var(--acc)' : undefined }}>{xe.name}</span>
                  <span className="cap num">{dn}/{x.sets.length}</span>
                </button>
              );
            })}
          </div>
        </Sheet>
      )}
      {dlg?.t === 'finish' && (
        <Sheet onClose={() => setDlg(null)}>
          <div className="h2">운동을 마칠까요?</div>
          <div className="sub mt8">운동 시간 {fmtDur(elapsed)} · 완료한 세트만 기록돼요.{a.plan.exercises.some(x => x.sets.some(s => !s.done)) ? ' 아직 안 한 세트가 있어요.' : ''}</div>
          <button className="btn pri mt18" onClick={() => { const s = finishWorkout(); setDlg(s ? { t: 'done', s } : null); }}>완료하고 저장</button>
          <button className="btn ghost mt8" onClick={() => setDlg(null)}>계속 운동</button>
        </Sheet>
      )}
      {dlg?.t === 'cancel' && (
        <Sheet onClose={() => setDlg(null)}>
          <div className="h2">운동을 취소할까요?</div>
          <div className="sub mt8">오늘 한 세트가 기록되지 않고 사라져요.</div>
          <button className="btn danger mt18" onClick={() => { cancelWorkout(); setDlg(null); onMinimize(); }}>기록 없이 취소</button>
          <button className="btn ghost mt8" onClick={() => setDlg(null)}>돌아가기</button>
        </Sheet>
      )}
    </div>
  );
}

function UnitSheet({ e, onPick, onClose }: { e: ActiveExercise; onPick: (u: Unit) => void; onClose: () => void }) {
  const opts: [Unit, string, string][] = [
    ['kg', 'kg (킬로그램)', '대부분의 국내 기구'],
    ['lb', 'lb (파운드)', '해머스트렝스 · 라이프피트니스 등 수입 기구 (1lb ≈ 0.45kg)'],
    ['stack', '칸 (핀 번호)', '숫자 없이 1·2·3… 칸만 있는 기구']
  ];
  return (
    <Sheet onClose={onClose}>
      <div className="h2">이 기구의 무게 표시</div>
      <div className="sub mt4">기구에 적힌 그대로 고르세요. 이 기구는 다음에도 기억해요.</div>
      <div className="col mt18">
        {opts.map(([u, t, d]) => (
          <button key={u} className={'ob-opt' + (e.unit === u ? ' on' : '')} onClick={() => onPick(u)}><div><div className="t">{t}</div><div className="d">{d}</div></div></button>
        ))}
      </div>
    </Sheet>
  );
}

function StepSheet({ e, onPick, onClose }: { e: ActiveExercise; onPick: (v: number, base: number) => void; onClose: () => void }) {
  const [pad, setPad] = useState<null | 'step' | 'a' | 'b'>(null);
  const [ab, setAb] = useState<[number, number]>([0, 0]);
  const opts = e.unit === 'kg' ? [1, 1.25, 2, 2.5, 4.5, 5, 7, 10] : e.unit === 'lb' ? [2.5, 5, 7.5, 10, 12.5, 15, 16.5, 20] : [0.5, 1];
  const u = unitLabel(e.unit);
  const step = ab[1] > ab[0] && ab[0] > 0 ? Math.round((ab[1] - ab[0]) * 1000) / 1000 : 0;
  const base = step ? Math.round((ab[0] % step) * 1000) / 1000 : 0;
  const preview = step ? [-1, 0, 1, 2, 3].map(k => snap(ab[0] + k * step, step, base)).filter(v => v > 0) : [];
  const curBase = e.base ?? 0;
  if (pad === 'step') return <NumPad title="+/− 한 번에 바뀌는 무게" unit={u} initial={e.step} decimal onClose={() => setPad(null)} onDone={v => v > 0 && onPick(v, 0)} />;
  if (pad) return <NumPad title={pad === 'a' ? '기구에 적힌 숫자 하나' : '바로 다음 칸 숫자'} unit={u} initial={pad === 'a' ? ab[0] : ab[1]} decimal
    onClose={() => setPad(null)} onDone={v => { setAb(pad === 'a' ? [v, ab[1]] : [ab[0], v]); setPad(null); }} />;
  return (
    <Sheet onClose={onClose}>
      <div className="h2">기구 무게 눈금</div>
      <div className="sub mt4">무게판에 적힌 숫자 그대로 맞추면 앱이 그 숫자로만 올리고 내려요.</div>
      <div className="card tight mt14" style={{ background: 'var(--s2)' }}>
        <div style={{ fontWeight: 700 }}>기구 숫자로 맞추기 <span className="acc" style={{ fontSize: 12 }}>추천</span></div>
        <div className="cap mt4">예: 49.5 · 66 · 82.5 처럼 적혀 있으면 연속된 두 숫자(49.5, 66)를 넣으세요</div>
        <div className="row mt12">
          <button className="field grow" onClick={() => setPad('a')}><span className="k">한 칸</span><span className="v num">{ab[0] || '-'}</span></button>
          <button className="field grow" onClick={() => setPad('b')}><span className="k">다음 칸</span><span className="v num">{ab[1] || '-'}</span></button>
        </div>
        {step > 0 && <div className="hint mt12 num">… {preview.map(fmtNum).join(' · ')} … {u}<br />한 칸 = {fmtNum(step)}{u}</div>}
        <button className="btn pri mt12" disabled={!step} style={{ opacity: step ? 1 : .4 }} onClick={() => onPick(step, base)}>이 눈금으로 맞추기</button>
      </div>
      <div className="cap mt18">또는 간격만 고르기 {curBase ? `(지금: ${fmtNum(curBase % e.step || e.step)}부터 ${fmtNum(e.step)}${u} 간격)` : ''}</div>
      <div className="chips mt8">
        {opts.map(o => <button key={o} className={'chip' + (o === e.step && !curBase ? ' on' : '')} style={{ height: 44, padding: '0 16px' }} onClick={() => onPick(o, 0)}>{fmtW(o, e.unit)}</button>)}
        <button className="chip" style={{ height: 44, padding: '0 16px' }} onClick={() => setPad('step')}>직접 입력</button>
      </div>
    </Sheet>
  );
}

function RestSheet({ e, fixed, onPick, onClose }: { e: ActiveExercise; fixed: number; onPick: (v: number, all: boolean) => void; onClose: () => void }) {
  const [all, setAll] = useState(true);
  const opts = [30, 45, 60, 75, 90, 120, 150, 180];
  return (
    <Sheet onClose={onClose}>
      <div className="h2">휴식 시간</div>
      <div className="seg mt14">
        <button className={all ? 'on' : ''} onClick={() => setAll(true)}>모든 운동 같게</button>
        <button className={!all ? 'on' : ''} onClick={() => setAll(false)}>이 운동만</button>
      </div>
      <div className="sub mt8">{all ? '오늘부터 모든 운동이 같은 휴식 시간이에요. 설정에서 다시 "운동별 자동"으로 돌릴 수 있어요.' : '이 기구만 따로 정해요. 나머지 운동은 그대로예요.'}</div>
      <div className="chips mt14">
        {opts.map(o => <button key={o} className={'chip' + (o === e.rest ? ' on' : '')} style={{ height: 44, padding: '0 16px' }} onClick={() => onPick(o, all)}>{fmtClock(o)}</button>)}
      </div>
      {fixed > 0 && <div className="cap mt12">지금 전체 고정: {fmtClock(fixed)}</div>}
    </Sheet>
  );
}

function ExercisePicker({ title, first, category, onPick, onClose }: { title: string; first: string[]; category?: string; onPick: (id: string) => void; onClose: () => void }) {
  const [cat, setCat] = useState<string>(category ?? 'all');
  const excluded = useStore(s => s.excluded);
  const list = EXERCISES.filter(x => cat === 'all' || x.category === cat).filter(x => !excluded.includes(x.id))
    .sort((x, y) => (first.includes(y.id) ? 1 : 0) - (first.includes(x.id) ? 1 : 0));
  return (
    <Sheet onClose={onClose}>
      <div className="h2">{title}</div>
      <div className="chips scroll mt12">
        <button className={'chip' + (cat === 'all' ? ' on' : '')} onClick={() => setCat('all')}>전체</button>
        {Object.entries(CATEGORY_NAMES).map(([k, v]) => <button key={k} className={'chip' + (cat === k ? ' on' : '')} onClick={() => setCat(k)}>{v}</button>)}
      </div>
      <div className="mt8">
        {list.map(x => (
          <button key={x.id} className="list-item" style={{ width: '100%', textAlign: 'left' }} onClick={() => onPick(x.id)}>
            <MuscleSticker primary={x.primary} secondary={[]} height={52} only={x.primary.some(m => [5, 7, 8, 9, 11, 12, 15, 16].includes(m)) ? 'back' : 'front'} />
            <div className="grow"><div style={{ fontWeight: 700 }}>{x.name}{first.includes(x.id) ? <span className="acc" style={{ fontSize: 12, marginLeft: 6 }}>추천 대체</span> : null}</div>
              <div className="cap">{x.primary.map(m => MUSCLE_NAMES[m]).join(' · ')}</div></div>
          </button>
        ))}
      </div>
    </Sheet>
  );
}

function DoneScreen({ s, onClose }: { s: FinishSummary; onClose: () => void }) {
  const weight = useStore(d => d.profile.weight);
  const cheats = useStore(d => d.cheats);
  const cheat = s.cheat ? cheats.find(c => c.id === s.cheat!.id) ?? s.cheat : undefined;
  const sec = (s.session.endedAt - s.session.startedAt) / 1000;
  const sets = s.session.exercises.reduce((a, e) => a + e.sets.filter(x => !x.warmup).length, 0);
  return (
    <div className="wo" style={{ padding: 24, justifyContent: 'center', overflowY: 'auto' }}>
      <div style={{ fontSize: 56, textAlign: 'center' }}>{cheat ? '🍗' : '🎉'}</div>
      <div className="h1" style={{ textAlign: 'center' }}>오늘 운동 끝!</div>
      <div className="row mt24">
        <div className="stat"><div className="v num">{fmtDur(sec)}</div><div className="k">운동 시간</div></div>
        <div className="stat"><div className="v num">{sets}세트</div><div className="k">본세트</div></div>
        <div className="stat"><div className="v num">{sessionKcal(s.session, weight)}</div><div className="k">kcal (대략)</div></div>
      </div>
      {cheat && (
        <div className="cheat mt18">
          <div className="cap">출석 보상 · 치팅데이 당첨!</div>
          <div className="h2 mt4">{fmtMD(cheat.date)} · {cheat.menu}</div>
          <div className="cap mt4">{cheat.eventId ? '📅 캘린더에 넣어뒀어요' : '설정에서 캘린더를 고르면 자동으로 일정에 들어가요'}</div>
          {!cheat.rerolled && <button className="btn sec sm mt12" onClick={() => rerollCheat(cheat.id)}>🎲 메뉴 다시 뽑기 (1번)</button>}
        </div>
      )}
      <div className="col mt18">
        {!cheat && s.cheatLeft > 0 && <div className="g-tip">🍗 치팅데이까지 출석 {s.cheatLeft}번 남았어요</div>}
        {s.prs.length > 0 && <div className="hint">🏆 신기록: {s.prs.join(', ')}</div>}
        {s.ups.length > 0 && <div className="hint">🔺 다음엔 무게 UP: {s.ups.join(', ')}</div>}
        {s.learned.length > 0 && <div className="g-tip">⏱ 휴식 자동 조정: {s.learned.join(', ')}</div>}
      </div>
      <button className="btn pri mt24" onClick={onClose}><span style={{ width: 20, display: 'flex' }}><IcClose /></span>오늘 요약 보기</button>
    </div>
  );
}

/** 홈으로 나가면 뜨는 작은 화면 (PIP) */
export function PipView() {
  const a = useStore(s => s.active);
  const now = useNow(500);
  if (!a) return <div className="pip"><div className="pip-t">운동 끝</div></div>;
  const info = pipInfo(a);
  const left = a.restEndAt ? Math.ceil((a.restEndAt - now) / 1000) : 0;
  return (
    <div className={'pip' + (left > 0 && left <= 5 ? ' urgent' : '')}>
      {left > 0 ? (
        <>
          <div className="pip-k">휴식</div>
          <div className="pip-big num">{fmtClock(left)}</div>
          <div className="pip-bar"><i style={{ width: `${Math.max(0, Math.min(100, left / a.restTotal * 100))}%` }} /></div>
          <div className="pip-k ellipsis">다음 {info.title}</div>
          <div className="pip-line num">{info.line}</div>
        </>
      ) : (
        <>
          <div className="pip-k ellipsis">{info.set} · {fmtClock((now - a.startedAt) / 1000)}</div>
          <div className="pip-t ellipsis">{info.title}</div>
          <div className="pip-big num" style={{ fontSize: 26 }}>{info.line}</div>
          <div className="pip-k">아래 ✓ 버튼으로 세트 완료</div>
        </>
      )}
    </div>
  );
}
