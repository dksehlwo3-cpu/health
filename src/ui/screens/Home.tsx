import { useMemo, useState } from 'react';
import { BY_ID, CATEGORY_NAMES } from '../../domain/catalog';
import { dayStart, daysSinceLast, fmtDur, nextDayIndex, recommendMinutes, sessionsThisWeek, weekStart } from '../../domain/engine';
import { programFor, TEMPLATES } from '../../domain/program';
import { getState, previewPlan, startWorkout, useStore } from '../../domain/store';
import { MuscleSticker } from '../components/MuscleSticker';
import { Sheet } from '../components/Sheet';
import { IcPlay } from '../components/Icons';
import { InsightCard } from '../components/InsightCard';
import { insights, weightTrend } from '../../domain/insights';
import { bmi, bodyFat, dayKcal, fatLevel, intake, sessionKcal } from '../../domain/body';
import { cheatProgress, fmtMD, upcomingCheat } from '../../domain/cheat';

const DOW = ['월', '화', '수', '목', '금', '토', '일'];

export function Home({ openWorkout, goBody }: { openWorkout: () => void; goBody: () => void }) {
  const d = useStore(s => s);
  const [minutes, setMinutes] = useState<number | null>(null);
  const [dayIdx, setDayIdx] = useState<number | null>(null);
  const [pickDay, setPickDay] = useState(false);
  const [expand, setExpand] = useState(false);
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

  const todaySessions = d.sessions.filter(s => s.startedAt >= dayStart(now));
  const todaySec = todaySessions.reduce((a, s) => a + (s.endedAt - s.startedAt) / 1000, 0);
  const todaySets = todaySessions.reduce((a, s) => a + s.exercises.reduce((b, e) => b + e.sets.filter(x => !x.warmup).length, 0), 0);
  const todayKcal = todaySessions.reduce((a, s) => a + sessionKcal(s, d.profile.weight), 0);
  const kc = dayKcal(d, now), it = intake(d, now);
  const fat = bodyFat(d, now);
  const tr = weightTrend(d);
  const wAvg = tr.length ? Math.round(tr[tr.length - 1].avg * 10) / 10 : d.profile.weight;
  const cp = cheatProgress(d), up = upcomingCheat(d, now);
  const hello = doneToday ? '오늘 운동 끝! 잘했어요 👏'
    : gap === null ? '첫 운동, 가볍게 시작해봐요'
    : gap >= 3 ? `${gap}일 쉬었어요. 오늘 20분이라도!`
    : '오늘도 해볼까요?';

  return (
    <div className="page">
      <div className="h1">{hello}</div>
      {doneToday && (
        <div className="card mt18 done-card">
          <div className="row between"><span className="h3">오늘 운동</span><span style={{ background: 'rgba(212,255,58,.14)', color: 'var(--acc)', padding: '4px 10px', borderRadius: 8, fontSize: 13, fontWeight: 800 }}>완료 ✓</span></div>
          <div className="row mt12">
            <div className="stat flat"><div className="v num">{fmtDur(todaySec)}</div><div className="k">운동 시간</div></div>
            <div className="stat flat"><div className="v num">{todaySets}세트</div><div className="k">본세트</div></div>
            <div className="stat flat"><div className="v num">{todayKcal}</div><div className="k">운동 kcal</div></div>
          </div>
        </div>
      )}
      <div className="card tight mt18" style={doneToday ? { marginTop: 14 } : undefined}>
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
      ) : doneToday && !expand ? (
        <button className="card" style={{ marginTop: 14, width: '100%', textAlign: 'left', display: 'block' }} onClick={() => setExpand(true)}>
          <div className="row between"><span className="h3">다음 운동</span><span className="cap">루틴 보기 ›</span></div>
          <div className="sub mt4">{di + 1}일차 {plan.short} · {plan.minutes}분 · {plan.exercises.length}종목</div>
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

      <div className="card" style={{ marginTop: 14 }}>
        <div className="row between"><span className="h3">오늘 칼로리</span><span className="cap">대략치 · 추세로 보세요</span></div>
        <div className="kcal-bar mt12">
          <i style={{ flex: kc.bmr, background: '#3a4250' }} /><i style={{ flex: Math.max(1, kc.daily), background: '#5ab0ff' }} /><i style={{ flex: Math.max(1, kc.workout), background: 'var(--acc)' }} />
        </div>
        <div className="row between mt8 cap num">
          <span>기초대사 {kc.bmr}</span><span style={{ color: 'var(--blue)' }}>활동 {kc.daily}</span><span className="acc">운동 {kc.workout}</span>
        </div>
        <div className="row mt12">
          <div className="stat flat"><div className="v num">{kc.total.toLocaleString()}</div><div className="k">오늘 소모 kcal</div></div>
          <div className="stat flat"><div className="v num acc">{it.kcal.toLocaleString()}</div><div className="k">권장 섭취</div></div>
          <div className="stat flat"><div className="v num">{it.protein}g</div><div className="k">단백질 목표</div></div>
        </div>
        <div className="cap mt8">목표 {it.label} · {it.kcal < kc.total ? `권장대로 먹으면 오늘 약 ${kc.total - it.kcal}kcal 적자` : `근육을 키우려면 약간 넉넉하게 (+${it.kcal - kc.total}kcal)`} · 단백질은 끼니마다 손바닥 크기 고기·생선·두부</div>
      </div>

      <button className="card" style={{ marginTop: 14, width: '100%', textAlign: 'left', display: 'block' }} onClick={goBody}>
        <div className="row between"><span className="h3">내 몸</span><span className="cap">몸 탭 ›</span></div>
        <div className="row mt12">
          <div className="stat flat"><div className="v num">{wAvg}<small>kg</small></div><div className="k">체중 7일 평균</div></div>
          <div className="stat flat">
            <div className="v num">{fat ? <>{fat.value}<small>%</small></> : '–'}</div>
            <div className="k">{fat ? <>체지방률 · <span style={{ color: fatLevel(d.profile.gender, fat.value).tone === 'warn' ? 'var(--orange)' : 'var(--green)' }}>{fatLevel(d.profile.gender, fat.value).label}</span></> : '목·허리 재면 계산'}</div>
          </div>
          <div className="stat flat"><div className="v num">{bmi(d.profile, wAvg).toFixed(1)}</div><div className="k">BMI</div></div>
        </div>
        {fat && <div className="cap mt8">{fat.source === 'inbody' ? `인바디 ${fat.date}` : `둘레로 추정 (오차 ±3~4%) · ${fat.date}`}</div>}
      </button>

      {d.profile.cheat.on && (
        <div className="card cheat-card" style={{ marginTop: 14 }}>
          <div className="row between"><span className="h3">🍗 치팅데이</span><span className="cap num">출석 {cp.have} / {cp.need}</span></div>
          <div className="cheat-dots mt12">{Array.from({ length: cp.need }, (_, i) => <i key={i} className={i < cp.have ? 'on' : ''} />)}</div>
          <div className="sub mt8">{up ? <>다음 치팅데이 <b className="acc">{fmtMD(up.date)}</b> · {up.menu}</> : `${cp.need - cp.have}번 더 오면 랜덤한 날 치팅데이가 잡혀요`}</div>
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
