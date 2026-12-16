import { useMemo, useState } from 'react';
import { BY_ID, CATEGORY_NAMES } from '../../domain/catalog';
import { dayStart, daysSinceLast, fmtDur, nextDayIndex, recommendMinutes, sessionsThisWeek, weekStart } from '../../domain/engine';
import { programFor, TEMPLATES } from '../../domain/program';
import { getState, previewPlan, startWorkout, useStore } from '../../domain/store';
import { MuscleSticker } from '../components/MuscleSticker';
import { Sheet } from '../components/Sheet';
import { IcPlay } from '../components/Icons';
import { InsightCard } from '../components/InsightCard';
import { insights } from '../../domain/insights';

const DOW = ['월', '화', '수', '목', '금', '토', '일'];

export function Home({ openWorkout }: { openWorkout: () => void }) {
  const d = useStore(s => s);
  const [minutes, setMinutes] = useState<number | null>(null);
  const [dayIdx, setDayIdx] = useState<number | null>(null);
  const [pickDay, setPickDay] = useState(false);
  const rec = recommendMinutes(d);
  const m = minutes ?? rec.minutes;
  const di = dayIdx ?? nextDayIndex(d);
  const plan = useMemo(() => previewPlan(m, di), [d, m, di]); // eslint-disable-line react-hooks/exhaustive-deps
  const prog = programFor(d.profile.days);

  const now = Date.now();
  const ws = weekStart(now);
  const doneDays = new Set(sessionsThisWeek(d, now).map(s => Math.round((dayStart(s.startedAt) - ws) / 86400000)));
  const todayIdx = Math.round((dayStart(now) - ws) / 86400000);
  const weekSec = sessionsThisWeek(d, now).reduce((a, s) => a + (s.endedAt - s.startedAt) / 1000, 0);
  const weekSets = sessionsThisWeek(d, now).reduce((a, s) => a + s.exercises.reduce((b, e) => b + e.sets.filter(x => !x.warmup).length, 0), 0);
  const gap = daysSinceLast(d, now);
  const doneToday = doneDays.has(todayIdx);
  const allPrimary = [...new Set(plan.exercises.flatMap(e => BY_ID[e.exId].kind === 'cardio' ? [] : BY_ID[e.exId].primary))];

  const hello = doneToday ? '오늘 운동 끝! 잘했어요 👏'
    : gap === null ? '첫 운동, 가볍게 시작해봐요'
    : gap >= 3 ? `${gap}일 쉬었어요. 오늘 20분이라도!`
    : '오늘도 해볼까요?';

  return (
    <div className="page">
      <div className="h1">{hello}</div>
      <div className="card tight mt18">
        <div className="row between"><span className="h3">이번 주</span><span className="cap num">{doneDays.size} / {d.profile.days}일</span></div>
        <div className="week mt12">
          {DOW.map((w, i) => (
            <div className="d" key={w}>
              <div className={'dot' + (doneDays.has(i) ? ' done' : '') + (i === todayIdx && !doneDays.has(i) ? ' today' : '')}>{doneDays.has(i) ? '✓' : ''}</div>{w}
            </div>
          ))}
        </div>
      </div>

      {d.active ? (
        <button className="today mt14" style={{ display: 'block', width: '100%', textAlign: 'left', marginTop: 14 }} onClick={openWorkout}>
          <span className="tag">운동 중</span>
          <div className="h2 mt8">{d.active.plan.title}</div>
          <div className="sub mt4">눌러서 이어하기</div>
        </button>
      ) : (
        <div className="today" style={{ marginTop: 14 }}>
          <div className="row between">
            <span className="tag">{doneToday ? '다음 운동' : '오늘'} · {di + 1}일차 {plan.short}</span>
            <button className="cap" onClick={() => setPickDay(true)}>다른 날 ›</button>
          </div>
          <div className="row mt12" style={{ alignItems: 'flex-end', gap: 14 }}>
            <div className="grow">
              <div className="big num">{plan.minutes}<span style={{ fontSize: 20, marginLeft: 4, color: 'var(--tx2)' }}>분</span></div>
              <div className="sub mt8">{plan.exercises.length}종목 · {minutes ? '직접 조정함' : rec.reason}</div>
            </div>
            <div style={{ transform: 'scale(.9)', transformOrigin: 'right bottom' }}>
              <MuscleSticker primary={allPrimary} secondary={[]} height={110} />
            </div>
          </div>
          {plan.notes.length > 0 && <div className="hint down mt12">{plan.notes.join('\n')}</div>}
          <div className="mt12">
            {plan.exercises.map((e, i) => {
              const ex = BY_ID[e.exId];
              return (
                <div className="ex-line" key={e.exId}>
                  <span className="n num">{i + 1}</span>
                  <span className="grow ellipsis" style={{ fontWeight: 650 }}>{ex.name}</span>
                  <span className="cap num">{ex.kind === 'cardio' ? `${e.targetReps}분` : `${e.sets.filter(s => !s.warmup).length}×${e.targetReps}`}</span>
                </div>
              );
            })}
          </div>
          <button className="btn pri mt18" onClick={() => { startWorkout(m, di); openWorkout(); }}><span style={{ width: 20, height: 20, display: 'inline-flex' }}><IcPlay /></span>운동 시작</button>
          <div className="chips mt12" style={{ justifyContent: 'center' }}>
            <button className={'chip' + (minutes === 25 ? ' on' : '')} onClick={() => setMinutes(minutes === 25 ? null : 25)}>바쁜 날 25분</button>
            <button className={'chip' + (minutes === null ? ' on' : '')} onClick={() => setMinutes(null)}>추천 {rec.minutes}분</button>
            <button className={'chip' + (minutes === rec.minutes + 15 ? ' on' : '')} onClick={() => setMinutes(minutes === rec.minutes + 15 ? null : rec.minutes + 15)}>여유 {rec.minutes + 15}분</button>
          </div>
        </div>
      )}

      {(() => { const top = insights(d).filter(i => i.action)[0]; return top ? <div style={{ marginTop: 14 }}><InsightCard i={top} /></div> : null; })()}

      <div className="row mt14" style={{ marginTop: 14 }}>
        <div className="stat"><div className="v num">{fmtDur(weekSec)}</div><div className="k">이번 주 운동 시간</div></div>
        <div className="stat"><div className="v num">{weekSets}세트</div><div className="k">이번 주 본세트</div></div>
      </div>

      {pickDay && (
        <Sheet onClose={() => setPickDay(false)}>
          <div className="h2">어떤 날 루틴으로 할까요?</div>
          <div className="sub mt4">{prog.name} · 순서대로 하면 부위가 골고루 돌아가요</div>
          <div className="col mt18">
            {prog.keys.map((k, i) => (
              <button key={k} className={'ob-opt' + (i === di ? ' on' : '')} onClick={() => { setDayIdx(i === nextDayIndex(getState()) ? null : i); setPickDay(false); }}>
                <div><div className="t">{i + 1}일차 · {TEMPLATES[k].short}{i === nextDayIndex(d) ? ' (추천)' : ''}</div>
                  <div className="d">{TEMPLATES[k].title.split('·').slice(1).join('·').trim() || CATEGORY_NAMES.chest}</div></div>
              </button>
            ))}
          </div>
        </Sheet>
      )}
    </div>
  );
}
