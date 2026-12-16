import { BY_ID, EXERCISES } from './catalog';
import { programFor, TEMPLATES } from './program';
import type { ActiveExercise, AppData, Exercise, Plan, Progress, Session, SetLog, Trend, Unit } from './types';

export const LB_PER_KG = 2.20462;
const DAY = 86_400_000;

// ───────── 단위 ─────────
export const isWeighted = (ex: Exercise) => ex.stepKg > 0 && ex.kind !== 'cardio';
export const toKg = (w: number, u: Unit) => (u === 'kg' ? w : u === 'lb' ? w / LB_PER_KG : 0);
export function convert(w: number, from: Unit, to: Unit): number | null {
  if (from === to) return w;
  if (from === 'stack' || to === 'stack') return null;
  const kg = toKg(w, from);
  return to === 'kg' ? kg : kg * LB_PER_KG;
}
export const roundTo = (v: number, step: number) => (step > 0 ? Math.round(v / step) * step : v);
/** 기구 눈금에 맞춤: base + k·step (예: 16.5lb 간격 → 49.5, 66, 82.5) */
export function snap(v: number, step: number, base = 0): number {
  if (step <= 0) return v;
  const b = ((base % step) + step) % step;
  return Math.round((Math.round((v - b) / step) * step + b) * 1000) / 1000;
}
/** 가장 가벼운 눈금 (0보다 큰) */
export function minW(step: number, base = 0): number {
  const b = step > 0 ? ((base % step) + step) % step : 0;
  return b > 0.0001 ? b : step;
}
export const unitLabel = (u: Unit) => (u === 'stack' ? '칸' : u);
export const fmtNum = (v: number) => (Math.abs(v - Math.round(v)) < 0.001 ? String(Math.round(v)) : String(Math.round(v * 100) / 100));
export const fmtW = (w: number, u: Unit) => `${fmtNum(w)}${unitLabel(u)}`;

export function defaultStep(ex: Exercise, u: Unit): number {
  if (u === 'kg') return ex.stepKg || 2.5;
  if (u === 'lb') return ex.equipment === 'dumbbell' ? 5 : ex.stepKg >= 5 ? 10 : 5;
  return 1;
}
export function unitFor(ex: Exercise, d: AppData): Unit { return d.settings[ex.id]?.unit ?? d.profile.defaultUnit; }
export function stepFor(ex: Exercise, d: AppData, u: Unit): number {
  const s = d.settings[ex.id];
  const same = (s?.unit ?? d.profile.defaultUnit) === u;
  return s?.step && same ? s.step : defaultStep(ex, u);
}
export function baseFor(ex: Exercise, d: AppData, u: Unit): number {
  const s = d.settings[ex.id];
  const same = (s?.unit ?? d.profile.defaultUnit) === u;
  return s?.step && same ? (s.base ?? 0) : 0;
}

// ───────── 날짜 ─────────
export const dayStart = (t: number) => { const d = new Date(t); d.setHours(0, 0, 0, 0); return d.getTime(); };
export const daysBetween = (a: number, b: number) => Math.round((dayStart(b) - dayStart(a)) / DAY);
export function lastSession(d: AppData): Session | undefined {
  return d.sessions.reduce<Session | undefined>((m, s) => (!m || s.startedAt > m.startedAt ? s : m), undefined);
}
export function daysSinceLast(d: AppData, now = Date.now()): number | null {
  const l = lastSession(d);
  return l ? daysBetween(l.startedAt, now) : null;
}
export function weekStart(t: number) {
  const d = new Date(dayStart(t));
  const dow = (d.getDay() + 6) % 7; // 월=0
  return d.getTime() - dow * DAY;
}
export function sessionsThisWeek(d: AppData, now = Date.now()) {
  const ws = weekStart(now);
  return d.sessions.filter(s => s.startedAt >= ws);
}

// ───────── 추천 ─────────
export function nextDayIndex(d: AppData): number {
  const keys = programFor(d.profile.days).keys;
  const l = lastSession(d);
  if (!l) return 0;
  const i = keys.indexOf(l.templateKey);
  return i < 0 ? 0 : (i + 1) % keys.length;
}

/** 오늘 운동 시간 추천 (사용자가 고르지 않아도 되게) */
export function recommendMinutes(d: AppData, now = Date.now()): { minutes: number; reason: string } {
  const p = d.profile;
  const base = ({ 2: 60, 3: 55, 4: 50, 5: 45, 6: 40 } as Record<number, number>)[Math.min(6, Math.max(2, p.days))];
  let minutes = base + (p.goal === 'fatloss' ? 5 : 0);
  let reason = `주 ${p.days}일 프로그램 기준`;
  const gap = daysSinceLast(d, now);
  if (gap === null) { minutes = Math.min(minutes, 45); reason = '첫 운동이라 무게를 맞춰보는 날'; }
  else if (gap >= 7) { minutes = Math.min(minutes, 40); reason = `${gap}일 만이라 가볍게 복귀`; }
  return { minutes, reason };
}

// ───────── 처방 ─────────
function repRange(ex: Exercise, d: AppData): [number, number] {
  if (ex.kind === 'cardio' || ex.timeUnit || !isWeighted(ex)) return [ex.repMin, ex.repMax];
  const g = d.profile.goal;
  if (g === 'strength' && ex.kind === 'compound') return [6, 10];
  if (g === 'fatloss') return ex.kind === 'compound' ? [10, 15] : [12, 15];
  return [ex.repMin, ex.repMax];
}

export function restFor(ex: Exercise, d: AppData): number {
  if (ex.kind === 'cardio') return 0;
  const s = d.settings[ex.id];
  if (s?.rest && s.restManual) return s.rest; // 이 운동만 따로 정한 값
  if (d.profile.restFixed > 0) return d.profile.restFixed; // 전체 고정
  if (s?.rest) return s.rest; // 자동 학습 값
  let r = ex.kind === 'compound' ? (ex.category === 'legs' ? 150 : 120) : ex.kind === 'isolation' ? 75 : ex.kind === 'core' ? 45 : 0;
  if (d.profile.goal === 'fatloss' && r) r = Math.max(45, r - 15);
  if (d.profile.goal === 'strength' && ex.kind === 'compound') r += 30;
  if (d.profile.fatMode && r && d.profile.goal !== 'fatloss') r = Math.max(45, r - 15);
  if (d.profile.heartCare && r) r += 15;
  return r;
}

function startWeightKg(ex: Exercise, d: AppData): number {
  const p = d.profile;
  const ratio = p.gender === 'male' ? ex.ratioM : ex.ratioF;
  const age = p.age >= 55 ? 0.8 : p.age >= 45 ? 0.9 : 1;
  return p.weight * ratio * age;
}

const FOCUS_CATS: Record<string, string[]> = { chest: ['chest'], back: ['back'], shoulder: ['shoulder'], arms: ['arms'], legs: ['legs'] };
export function isFocused(ex: Exercise, d: AppData) {
  return ex.kind !== 'cardio' && ex.kind !== 'core' && d.profile.focus.some(f => FOCUS_CATS[f]?.includes(ex.category));
}

export function makeActive(ex: Exercise, d: AppData, opts: { minutes: number; deload: boolean; warmup?: boolean; swappedFrom?: string }): ActiveExercise {
  const [repMin, repMax] = repRange(ex, d);
  const unit: Unit = isWeighted(ex) ? unitFor(ex, d) : 'kg';
  const step = isWeighted(ex) ? stepFor(ex, d, unit) : 0;
  const base = isWeighted(ex) ? baseFor(ex, d, unit) : 0;
  const lo = minW(step, base);
  const pr: Progress | undefined = d.progress[ex.id];
  let target = 0, targetReps = repMin, trend: Trend = '', hint = '';
  const focusBonus = isFocused(ex, d) ? 1 : 0;
  const sets = ex.kind === 'cardio' ? 1 : (opts.minutes <= 30 ? 2 : opts.minutes >= 60 ? Math.min(4, ex.sets + 1) : ex.sets) + focusBonus;

  if (ex.kind === 'cardio') {
    targetReps = opts.minutes >= 55 ? 20 : opts.minutes >= 45 ? 15 : 10;
    if (d.profile.goal === 'fatloss') targetReps += 5;
    hint = '대화가 가능한 정도의 숨 가쁨으로';
  } else if (!isWeighted(ex)) {
    if (pr?.nextReps) { targetReps = Math.min(repMax, Math.max(repMin, pr.nextReps)); trend = pr.trend; }
    hint = trend === 'UP_REPS' ? `지난번 성공 → 오늘 ${targetReps}${ex.timeUnit === 'sec' ? '초' : '회'}` : '적힌 횟수/시간대로';
  } else if (pr && pr.nextWeight > 0 && convert(pr.nextWeight, pr.unit, unit) !== null) {
    const nw = Math.max(lo, snap(pr.unit === unit ? pr.nextWeight : convert(pr.nextWeight, pr.unit, unit)!, step, base));
    target = opts.deload ? Math.max(lo, snap(nw * 0.8, step, base)) : nw;
    targetReps = opts.deload ? repMin : Math.min(repMax, Math.max(repMin, pr.nextReps));
    trend = opts.deload ? 'DOWN' : pr.trend;
    const w = fmtW(target, unit);
    hint = opts.deload ? '오랜만이라 80% 무게로 감 찾기'
      : trend === 'UP_WEIGHT' ? `지난번 ${repMax}회 성공! 무게 UP → ${w}`
      : trend === 'UP_REPS' ? `지난번 다 성공 → 1회 더 (${targetReps}회)`
      : trend === 'DOWN' ? `최근 힘들었음 → 한 칸 낮춤`
      : `지난번과 같게 · 다 해내면 다음에 올라가요`;
  } else if (unit === 'stack') {
    target = 3;
    hint = '칸(핀) 번호는 기구마다 달라요. 첫 세트에서 맞춰주세요';
  } else {
    const kg = startWeightKg(ex, d) * (opts.deload ? 0.8 : 1);
    target = Math.max(lo, snap(unit === 'lb' ? kg * LB_PER_KG : kg, step, base));
    hint = '첫 기록용 추천 무게 · 10회가 너무 쉽거나 힘들면 바로 바꾸세요';
  }

  const work: SetLog[] = Array.from({ length: sets }, () => ({ weight: target, reps: targetReps, done: false }));
  const warm: SetLog[] = opts.warmup && target > 0
    ? [{ weight: Math.max(unit === 'stack' ? 1 : lo, snap(target * 0.5, step, base)), reps: 10, done: false, warmup: true }] : [];
  return {
    exId: ex.id, unit, step, base, target, targetReps, repMin, repMax, rest: restFor(ex, d), hint, trend,
    sets: [...warm, ...work], swappedFrom: opts.swappedFrom
  };
}

export function estimateMin(a: ActiveExercise): number {
  const ex = BY_ID[a.exId];
  if (ex.kind === 'cardio') return a.targetReps;
  const work = a.sets.filter(s => !s.warmup).length, warm = a.sets.length - work;
  const perSet = ex.timeUnit === 'sec' ? a.targetReps / 60 + 0.2 : 0.67;
  return work * perSet + Math.max(0, work - 1) * a.rest / 60 + warm * 1.4 + 1;
}

export function buildPlan(d: AppData, dayIndex: number, minutes: number, now = Date.now()): Plan {
  const p = d.profile;
  const prog = programFor(p.days);
  const idx = ((dayIndex % prog.keys.length) + prog.keys.length) % prog.keys.length;
  const tpl = TEMPLATES[prog.keys[idx]];
  const gap = daysSinceLast(d, now);
  const deload = gap !== null && gap >= 7;
  const notes: string[] = [];
  const chosen: Exercise[] = [];
  const ok = (e: Exercise) => !e.caution.some(c => p.pains.includes(c)) && !d.excluded.includes(e.id) && !chosen.some(c => c.id === e.id);

  for (const slot of tpl.slots) {
    const cands = slot.map(id => BY_ID[id]).filter(Boolean);
    let pick = cands.find(ok);
    if (!pick) pick = cands.flatMap(c => c.alts.map(a => BY_ID[a])).find(e => e && ok(e));
    if (!pick) continue;
    if (pick.id !== cands[0].id) {
      const first = cands[0];
      const why = first.caution.some(c => p.pains.includes(c)) ? '관절 보호' : d.excluded.includes(first.id) ? '헬스장에 없음' : '중복';
      if (why !== '중복') notes.push(`${first.name} → ${pick.name} (${why})`);
    }
    chosen.push(pick);
  }

  // 집중 부위는 힘이 있을 때 하도록 앞으로 (우선순위 원칙)
  if (p.focus.length) {
    const f = chosen.filter(e => isFocused(e, d)), rest = chosen.filter(e => !isFocused(e, d));
    if (f.length) { chosen.splice(0, chosen.length, ...f, ...rest); notes.push(`집중 부위: ${f.map(e => e.name).join(', ')} 먼저 · 세트 +1`); }
  }
  let cardioMin = p.goal === 'fatloss' ? (minutes >= 45 ? 15 : minutes >= 30 ? 10 : 0) : (minutes >= 50 ? 10 : 0);
  if (p.fatMode && minutes > 25) { cardioMin += 10; notes.push(`체지방 관리 모드: 마무리 유산소 ${cardioMin}분`); }
  const budget = Math.max(15, minutes - cardioMin);
  const out: ActiveExercise[] = [];
  let used = 0, warmups = 0;
  for (const ex of chosen) {
    const warm = p.warmup && !deload && warmups < 2 && isWeighted(ex) && ex.kind === 'compound' && minutes > 30;
    const a = makeActive(ex, d, { minutes, deload, warmup: warm });
    const cost = estimateMin(a);
    if (out.length >= 2 && used + cost > budget) break;
    out.push(a); used += cost;
    if (warm) warmups++;
  }
  if (cardioMin > 0 && !d.excluded.includes(tpl.cardio)) {
    const c = makeActive(BY_ID[tpl.cardio], d, { minutes, deload });
    c.targetReps = cardioMin; c.sets = [{ weight: 0, reps: cardioMin, done: false }];
    out.push(c); used += cardioMin;
  }
  if (deload) notes.unshift(`${gap}일 만이라 부상 방지용 80% 무게예요`);
  return {
    templateKey: tpl.key, title: tpl.title, short: tpl.short, dayIndex: idx, dayCount: prog.keys.length,
    minutes: Math.round(used), deload, notes, exercises: out
  };
}

/** 오늘 결과 → 다음 처방 (앱에 적힌 대로 하면 자동으로 올라감) */
export function nextProgress(a: ActiveExercise, prev: Progress | undefined, now: number): Progress | null {
  const ex = BY_ID[a.exId];
  if (!ex || ex.kind === 'cardio') return null;
  const work = a.sets.filter(s => s.done && !s.warmup);
  if (!work.length) return null;
  const planned = a.sets.filter(s => !s.warmup).length;
  const all = work.length >= planned;
  const weighted = isWeighted(ex);
  const step = a.step || 1;
  const lo = minW(step, a.base ?? 0);
  const topW = weighted ? Math.max(...work.map(s => s.weight)) : 0;
  const minReps = Math.min(...(weighted ? work.filter(s => s.weight === topW) : work).map(s => s.reps));
  let nextW = topW, nextR = a.repMin, trend: Trend = 'HOLD', fails = 0;
  if (a.feedback === 'pain' || a.feedback === 'heavy') {
    nextW = weighted ? Math.max(lo, topW - step) : 0;
    nextR = a.feedback === 'pain' ? a.repMin : Math.min(a.repMax, Math.max(a.repMin, minReps));
    trend = 'DOWN';
  } else if (minReps < a.repMin) {
    fails = (prev?.fails ?? 0) + 1;
    if (fails >= 2 && weighted) { nextW = Math.max(lo, topW - step); trend = 'DOWN'; fails = 0; }
    nextR = a.repMin;
  } else if (all && minReps >= a.repMax && weighted) {
    nextW = snap(topW + step, step, a.base ?? 0); nextR = a.repMin; trend = 'UP_WEIGHT';
  } else if (all) {
    nextR = Math.min(a.repMax, minReps + 1); trend = nextR > minReps ? 'UP_REPS' : 'HOLD';
  } else {
    nextR = Math.min(a.repMax, Math.max(a.repMin, minReps));
  }
  return { weight: topW, unit: a.unit, reps: minReps, nextWeight: nextW, nextReps: nextR, fails, trend, at: now };
}

export function e1rm(s: SetLog, u: Unit) {
  const kg = toKg(s.weight, u);
  return kg > 0 && s.reps > 0 ? kg * (1 + Math.min(20, s.reps) / 30) : 0;
}

export function volumeKg(a: { exId: string; unit: Unit; sets: SetLog[] }) {
  const ex = BY_ID[a.exId];
  if (!ex || !isWeighted(ex)) return 0;
  return a.sets.filter(s => s.done && !s.warmup).reduce((v, s) => v + toKg(s.weight, a.unit) * s.reps, 0);
}

export function weeklySets(d: AppData, now = Date.now()) {
  const out: Record<string, number> = {};
  for (const s of d.sessions.filter(x => x.startedAt >= now - 7 * DAY)) {
    for (const e of s.exercises) {
      const ex = BY_ID[e.exId];
      if (!ex) continue;
      out[ex.category] = (out[ex.category] ?? 0) + e.sets.filter(x => x.done && !x.warmup).length;
    }
  }
  return out;
}

export function lastSetsFor(d: AppData, exId: string): { sets: SetLog[]; unit: Unit } | null {
  const ss = [...d.sessions].sort((a, b) => b.startedAt - a.startedAt);
  for (const s of ss) {
    const e = s.exercises.find(x => x.exId === exId);
    if (e) return { sets: e.sets.filter(x => !x.warmup && x.done), unit: e.unit };
  }
  return null;
}

export const ALL_EXERCISES = EXERCISES;
export const fmtClock = (sec: number) => {
  const s = Math.max(0, Math.round(sec)), h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60), r = s % 60;
  return h ? `${h}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}` : `${m}:${String(r).padStart(2, '0')}`;
};
export const fmtDur = (sec: number) => {
  const m = Math.round(sec / 60);
  return m >= 60 ? `${Math.floor(m / 60)}시간 ${m % 60}분` : `${m}분`;
};
