import { useSyncExternalStore } from 'react';
import { BY_ID } from './catalog';
import {
  buildPlan, convert, defaultStep, e1rm, fmtNum, isWeighted, makeActive, nextDayIndex, nextProgress, recommendMinutes, roundTo, snap, volumeKg
} from './engine';
import type { ActiveExercise, ActiveWorkout, AppData, BodyEntry, CheatDay, Feedback, Measure, Profile, Session, Unit } from './types';
import { RestTimer } from '../native/restTimer';
import { Calendar } from '../native/device';
import { cheatProgress, fmtMD, randomCheatDate, randomMenu, workoutDays } from './cheat';
import { Storage } from '../native/storage';

export const defaultProfile = (): Profile => ({
  name: '', gender: 'male', age: 35, height: 175, weight: 75, goal: 'muscle', days: 3, pains: [],
  defaultUnit: 'kg', alertMode: 'voice', alertVolume: 0.9, preBeep: true, learnRest: true, keepAwake: true, warmup: true,
  reminder: { on: false, hour: 19, minute: 0 }, heartCare: false, focus: [], fatMode: false,
  restFixed: 0, alertRoute: 'media', voice: { name: '', rate: 0.85, pitch: 1.05 }, activity: 'desk',
  cheat: { on: true, every: 5, calendarId: '', calendarName: '' }
});

export const emptyData = (): AppData => ({
  version: 1, onboarded: false, profile: defaultProfile(), progress: {}, settings: {}, excluded: [], sessions: [], body: [], measures: [], active: null,
  cheats: [], cheatBase: 0
});

let state: AppData = emptyData();
let loaded = false;
const listeners = new Set<() => void>();
let saveTimer: ReturnType<typeof setTimeout> | null = null;
export let lastMessage: { text: string; at: number } | null = null;

function emit() { listeners.forEach(l => l()); }
function persist() {
  if (saveTimer) clearTimeout(saveTimer);
  saveTimer = setTimeout(() => { Storage.save(JSON.stringify(state)); }, 150);
}
function set(next: AppData) { state = next; persist(); emit(); }
export function toast(text: string) { lastMessage = { text, at: Date.now() }; emit(); }

export async function loadStore() {
  const raw = await Storage.load();
  if (raw) {
    try {
      const d = JSON.parse(raw) as AppData;
      const dp = defaultProfile();
      state = { ...emptyData(), ...d, profile: { ...dp, ...d.profile, voice: { ...dp.voice, ...d.profile?.voice }, cheat: { ...dp.cheat, ...d.profile?.cheat } } };
      // 3.0에서 올라온 경우: 이전 운동으로 치팅데이가 몰려 쌓이지 않게 지금부터 셈
      if (!Array.isArray(d.cheats)) state = { ...state, cheats: [], cheatBase: workoutDays(state) };
    } catch { /* 손상 시 새로 시작 */ }
  }
  loaded = true;
  if (state.active) syncTimer();
  emit();
}

export function useStore<T>(sel: (d: AppData) => T): T {
  return useSyncExternalStore(cb => { listeners.add(cb); return () => listeners.delete(cb); }, () => sel(state));
}
export const useLoaded = () => useSyncExternalStore(cb => { listeners.add(cb); return () => listeners.delete(cb); }, () => loaded);
export const useToast = () => useSyncExternalStore(cb => { listeners.add(cb); return () => listeners.delete(cb); }, () => lastMessage);
export const getState = () => state;

// ───────── 설정 · 프로필 ─────────
export function saveProfile(p: Profile, onboarded = true) {
  set({ ...state, profile: p, onboarded });
  RestTimer.scheduleReminder(p.reminder.on, p.reminder.hour, p.reminder.minute);
}
export function toggleExcluded(id: string) {
  const ex = state.excluded.includes(id) ? state.excluded.filter(x => x !== id) : [...state.excluded, id];
  set({ ...state, excluded: ex });
}

// ───────── 운동 ─────────
function exName(a: ActiveExercise) { return BY_ID[a.exId]?.name ?? a.exId; }

function syncTimer() {
  const a = state.active;
  if (!a) { RestTimer.stopWorkout(); return; }
  const p = state.profile;
  const pip = pipInfo(a);
  RestTimer.sync({
    workoutStart: a.startedAt, title: a.plan.short, restEndAt: a.restEndAt, restTotal: a.restTotal, label: a.restLabel,
    next: nextLabel(a), mode: p.alertMode, volume: p.alertVolume, preBeep: p.preBeep, keepAwake: p.keepAwake,
    route: p.alertRoute, voice: p.voice.name, rate: p.voice.rate, pitch: p.voice.pitch, pipTitle: pip.title, pipLine: pip.line
  });
}

/** 작은 화면(PIP)·알림에 보여줄 현재 세트 */
export function pipInfo(a: ActiveWorkout): { title: string; line: string; set: string; done: boolean } {
  const e = a.plan.exercises[a.current];
  if (!e) return { title: a.plan.short, line: '', set: '', done: true };
  const ex = BY_ID[e.exId];
  const k = e.sets.findIndex(s => !s.done);
  const work = e.sets.filter(s => !s.warmup).length;
  if (k < 0) return { title: ex.name, line: '모든 세트 완료', set: `${work}/${work}`, done: true };
  const s = e.sets[k];
  const no = e.sets.slice(0, k + 1).filter(x => !x.warmup).length;
  const u = ex.timeUnit === 'sec' ? '초' : ex.timeUnit === 'min' ? '분' : '회';
  const w = isWeighted(ex) ? `${fmtNum(s.weight)}${e.unit === 'stack' ? '칸' : e.unit} × ` : '';
  return { title: ex.name, line: `${w}${s.reps}${u}`, set: s.warmup ? '워밍업' : `${no}/${work}세트`, done: false };
}
/** 작은 화면의 ✓ 버튼: 지금 운동의 다음 세트 완료 */
export function completeNextSet() {
  const a = state.active; if (!a) return;
  const e = a.plan.exercises[a.current]; if (!e) return;
  const k = e.sets.findIndex(s => !s.done);
  if (k >= 0) toggleSet(a.current, k);
}

function setActive(a: ActiveWorkout | null, timer = false) {
  set({ ...state, active: a });
  if (timer) syncTimer();
}

function mutateEx(i: number, fn: (e: ActiveExercise) => ActiveExercise) {
  const a = state.active; if (!a) return;
  const list = a.plan.exercises.slice();
  if (!list[i]) return;
  list[i] = fn(list[i]);
  setActive({ ...a, plan: { ...a.plan, exercises: list } });
}

export function startWorkout(minutes?: number, dayIndex?: number) {
  if (state.active) return;
  const m = minutes ?? recommendMinutes(state).minutes;
  const plan = buildPlan(state, dayIndex ?? nextDayIndex(state), m);
  setActive({ plan, startedAt: Date.now(), current: 0, restEndAt: 0, restTotal: 0, restLabel: '' }, true);
}

export function previewPlan(minutes?: number, dayIndex?: number) {
  return buildPlan(state, dayIndex ?? nextDayIndex(state), minutes ?? recommendMinutes(state).minutes);
}

export function setCurrent(i: number) { const a = state.active; if (a) setActive({ ...a, current: Math.max(0, Math.min(a.plan.exercises.length - 1, i)) }); }

function nextLabel(a: ActiveWorkout): string {
  const list = a.plan.exercises;
  for (let i = a.current; i < list.length; i++) {
    const e = list[i];
    const k = e.sets.findIndex(s => !s.done);
    if (k >= 0) {
      const s = e.sets[k];
      const no = e.sets.slice(0, k + 1).filter(x => !x.warmup).length;
      const ex = BY_ID[e.exId];
      const w = isWeighted(ex) ? ` ${roundTo(s.weight, 0.01)}${e.unit === 'kg' ? '킬로' : e.unit === 'lb' ? '파운드' : '칸'}` : '';
      return s.warmup ? `${ex.name} 워밍업` : i === a.current ? `${ex.name} ${no}세트${w}` : `다음 운동 ${ex.name}`;
    }
  }
  return '';
}

export function toggleSet(ei: number, si: number) {
  const a = state.active; if (!a) return;
  const e = a.plan.exercises[ei]; const s = e?.sets[si]; if (!s) return;
  const done = !s.done;
  const sets = e.sets.map((x, i) => (i === si ? { ...x, done, doneAt: done ? Date.now() : undefined } : x));
  const list = a.plan.exercises.slice(); list[ei] = { ...e, sets };
  let next: ActiveWorkout = { ...a, plan: { ...a.plan, exercises: list } };
  if (done) {
    const allDone = list.every(x => x.sets.every(y => y.done));
    const exDone = sets.every(y => y.done);
    if (exDone && ei === a.current && ei < list.length - 1) next.current = ei + 1;
    const ex = BY_ID[e.exId];
    if (!allDone && ex.kind !== 'cardio') {
      const rest = s.warmup ? 45 : e.rest;
      const no = sets.slice(0, si + 1).filter(x => !x.warmup).length;
      next = { ...next, restEndAt: Date.now() + rest * 1000, restTotal: rest, restLabel: `${ex.name} ${s.warmup ? '워밍업' : no + '세트'} 완료` };
    } else if (allDone) {
      next = { ...next, restEndAt: 0 };
      toast('모든 세트 완료! 오른쪽 위 [완료]로 기록하세요');
    }
  }
  setActive(next, true);
}

/** 본세트 무게를 바꾸면 아래쪽 아직 안 한 본세트도 같은 무게로 */
export function setWeight(ei: number, si: number, w: number) {
  mutateEx(ei, e => {
    const t = e.sets[si]; if (!t) return e;
    const v = Math.max(0, Math.min(2000, w));
    return { ...e, sets: e.sets.map((s, i) => (i === si || (!t.warmup && i > si && !s.done && !s.warmup) ? { ...s, weight: v } : s)) };
  });
}
export function stepWeight(ei: number, si: number, dir: number) {
  const e = state.active?.plan.exercises[ei]; const s = e?.sets[si]; if (!e || !s) return;
  setWeight(ei, si, Math.max(0, snap(s.weight + dir * (e.step || 1), e.step || 1, e.base ?? 0)));
}
export function setReps(ei: number, si: number, r: number) {
  mutateEx(ei, e => ({ ...e, sets: e.sets.map((s, i) => (i === si ? { ...s, reps: Math.max(1, Math.min(999, Math.round(r))) } : s)) }));
}
export function addSet(ei: number) {
  mutateEx(ei, e => { const last = [...e.sets].reverse().find(s => !s.warmup); return { ...e, sets: [...e.sets, { weight: last?.weight ?? e.target, reps: last?.reps ?? e.targetReps, done: false }] }; });
}
export function removeSet(ei: number) {
  mutateEx(ei, e => { const k = e.sets.map(s => !s.done).lastIndexOf(true); return k < 0 || e.sets.length <= 1 ? e : { ...e, sets: e.sets.filter((_, i) => i !== k) }; });
}
export function setFeedback(ei: number, f: Feedback) {
  mutateEx(ei, e => ({ ...e, feedback: e.feedback === f ? undefined : f }));
}

function saveSetting(id: string, patch: Partial<AppData['settings'][string]>) {
  set({ ...state, settings: { ...state.settings, [id]: { ...state.settings[id], ...patch } } });
}
export function changeUnit(ei: number, u: Unit) {
  const e = state.active?.plan.exercises[ei]; if (!e || e.unit === u) return;
  const ex = BY_ID[e.exId]; const step = defaultStep(ex, u);
  saveSetting(e.exId, { unit: u, step: undefined, base: undefined });
  const conv = (w: number) => { const c = convert(w, e.unit, u); return c === null ? w : roundTo(c, step); };
  mutateEx(ei, x => ({ ...x, unit: u, step, base: 0, target: conv(x.target), sets: x.sets.map(s => ({ ...s, weight: conv(s.weight) })) }));
}
/** 눈금 간격(+기준점). 기준점이 있으면 지금 적힌 무게도 기구 눈금으로 맞춤 */
export function changeStep(ei: number, step: number, base = 0) {
  const e = state.active?.plan.exercises[ei]; if (!e || step <= 0) return;
  saveSetting(e.exId, { unit: e.unit, step, base });
  const fit = (w: number) => (w > 0 ? Math.max(snap(base > 0 ? base : step, step, base), snap(w, step, base)) : w);
  mutateEx(ei, x => ({ ...x, step, base, target: fit(x.target), sets: x.sets.map(s => (s.done ? s : { ...s, weight: fit(s.weight) })) }));
}
/** all = 모든 운동 같은 휴식으로 고정 */
export function changeRest(ei: number, sec: number, all = false) {
  const e = state.active?.plan.exercises[ei]; if (!e) return;
  const v = Math.max(15, Math.min(600, Math.round(sec)));
  if (all) { setRestFixed(v); return; }
  saveSetting(e.exId, { rest: v, restManual: true });
  mutateEx(ei, x => ({ ...x, rest: v }));
}
/** 전체 휴식 고정 (0 = 끄기 → 운동별 자동) */
export function setRestFixed(v: number) {
  const settings = Object.fromEntries(Object.entries(state.settings).map(([k, x]) => [k, { ...x, restManual: v > 0 ? false : x.restManual }]));
  state = { ...state, settings, profile: { ...state.profile, restFixed: v } };
  const a = state.active;
  if (a) {
    const list = a.plan.exercises.map(x => (BY_ID[x.exId].kind === 'cardio' ? x : { ...x, rest: v > 0 ? v : restDefault(x) }));
    state = { ...state, active: { ...a, plan: { ...a.plan, exercises: list } } };
  }
  set(state);
}
function restDefault(x: ActiveExercise) { return makeActive(BY_ID[x.exId], state, { minutes: 50, deload: false }).rest; }
export function swapExercise(ei: number, newId: string) {
  const a = state.active; const e = a?.plan.exercises[ei]; if (!a || !e) return;
  const n = makeActive(BY_ID[newId], state, { minutes: a.plan.minutes, deload: a.plan.deload, swappedFrom: exName(e) });
  mutateEx(ei, () => n);
}
export function addExercise(id: string) {
  const a = state.active; if (!a) return;
  const n = makeActive(BY_ID[id], state, { minutes: a.plan.minutes, deload: a.plan.deload });
  setActive({ ...a, plan: { ...a.plan, exercises: [...a.plan.exercises, n] }, current: a.plan.exercises.length });
}
export function removeExercise(ei: number) {
  const a = state.active; if (!a) return;
  const e = a.plan.exercises[ei];
  if (!e || e.sets.some(s => s.done)) { toast('이미 한 세트는 기록에 남겨둘게요'); return; }
  const list = a.plan.exercises.filter((_, i) => i !== ei);
  setActive({ ...a, plan: { ...a.plan, exercises: list }, current: Math.min(a.current, Math.max(0, list.length - 1)) });
}
export function moveExercise(ei: number, d: number) {
  const a = state.active; if (!a) return;
  const to = ei + d; const list = a.plan.exercises.slice();
  if (to < 0 || to >= list.length) return;
  const [it] = list.splice(ei, 1); list.splice(to, 0, it);
  setActive({ ...a, plan: { ...a.plan, exercises: list }, current: to });
}

// ───────── 휴식 ─────────
export function adjustRest(sec: number) {
  const a = state.active; if (!a || !a.restEndAt) return;
  const end = a.restEndAt + sec * 1000;
  if (end <= Date.now() + 1000) { skipRest(); return; }
  setActive({ ...a, restEndAt: end, restTotal: Math.max(1, a.restTotal + sec) }, true);
}
export function skipRest() { const a = state.active; if (a) setActive({ ...a, restEndAt: 0 }, true); }
/** 네이티브 알림 버튼(+15초/건너뛰기) 반영 */
export function restFromNative(endAt: number) { const a = state.active; if (a && a.restEndAt !== endAt) setActive({ ...a, restEndAt: endAt }); }

// ───────── 완료 ─────────
export interface FinishSummary { session: Session; prs: string[]; learned: string[]; ups: string[]; cheat?: CheatDay; cheatLeft: number }

export function finishWorkout(): FinishSummary | null {
  const a = state.active; if (!a) return null;
  const now = Date.now();
  const exercises = a.plan.exercises.filter(e => e.sets.some(s => s.done))
    .map(e => ({ exId: e.exId, unit: e.unit, sets: e.sets.filter(s => s.done).map(({ doneAt: _d, ...s }) => s), volumeKg: volumeKg(e) }));
  if (!exercises.length) { cancelWorkout(); toast('완료한 세트가 없어 기록하지 않았어요'); return null; }
  const session: Session = {
    id: Math.random().toString(36).slice(2, 10), templateKey: a.plan.templateKey, title: a.plan.title,
    startedAt: a.startedAt, endedAt: now, exercises, volumeKg: exercises.reduce((v, e) => v + e.volumeKg, 0)
  };
  const progress = { ...state.progress };
  const ups: string[] = [];
  for (const e of a.plan.exercises) {
    const np = nextProgress(e, state.progress[e.exId], now);
    if (np) { progress[e.exId] = np; if (np.trend === 'UP_WEIGHT') ups.push(BY_ID[e.exId].name); }
  }
  const prs: string[] = [];
  for (const e of exercises) {
    const ex = BY_ID[e.exId]; if (!isWeighted(ex) || e.unit === 'stack') continue;
    const today = Math.max(0, ...e.sets.filter(s => !s.warmup).map(s => e1rm(s, e.unit)));
    const prev = Math.max(0, ...state.sessions.flatMap(s => s.exercises.filter(x => x.exId === e.exId && x.unit !== 'stack').flatMap(x => x.sets.filter(s => !s.warmup).map(s => e1rm(s, x.unit)))));
    if (prev > 0 && today > prev + 0.4) prs.push(ex.name);
  }
  // 휴식 자동 학습: 세트 완료 간격 - 수행시간
  const learned: string[] = [];
  const settings = { ...state.settings };
  if (state.profile.learnRest && !state.profile.restFixed) {
    for (const e of a.plan.exercises) {
      const ex = BY_ID[e.exId];
      if (ex.kind === 'cardio' || settings[e.exId]?.restManual) continue;
      const times = e.sets.filter(s => s.done && !s.warmup && s.doneAt).map(s => s.doneAt!).sort((x, y) => x - y);
      const gaps = times.slice(1).map((t, i) => Math.round((t - times[i]) / 1000) - 35).filter(g => g >= 20 && g <= 400);
      if (gaps.length < 2) continue;
      const med = gaps.sort((x, y) => x - y)[Math.floor(gaps.length / 2)];
      // 한 번에 최대 30초씩만 실제 쉰 시간 쪽으로 이동 (하루 급하게 한 날 때문에 확 바뀌지 않게)
      const floor = ex.kind === 'compound' ? 60 : ex.kind === 'isolation' ? 45 : 30;
      const moved = e.rest + Math.max(-30, Math.min(30, med - e.rest));
      const r = Math.max(floor, Math.min(300, Math.round(moved / 15) * 15));
      if (Math.abs(r - e.rest) >= 15) { settings[e.exId] = { ...settings[e.exId], rest: r }; learned.push(`${ex.name} ${e.rest}→${r}초`); }
    }
  }
  set({ ...state, sessions: [...state.sessions, session], progress, settings, active: null });
  RestTimer.stopWorkout();
  // 치팅데이 보상
  let cheat: CheatDay | undefined;
  const cp = cheatProgress(state);
  if (state.profile.cheat.on && cp.have >= cp.need) {
    cheat = { id: Math.random().toString(36).slice(2, 10), date: randomCheatDate(state, now), menu: randomMenu(), earnedAt: now };
    set({ ...state, cheats: [...state.cheats, cheat] });
    void addCheatToCalendar(cheat.id);
  }
  const after = cheatProgress(state);
  return { session, prs, learned, ups, cheat, cheatLeft: Math.max(0, after.need - after.have) };
}

// ───────── 치팅데이 ─────────
function cheatText(c: CheatDay) { return { title: `🍗 치팅데이 · ${c.menu}`, desc: `상기s 헬스: 운동 ${state.profile.cheat.every}회 출석 보상! 오늘은 ${c.menu} 맛있게 먹어요.` }; }
export async function addCheatToCalendar(id: string): Promise<boolean> {
  const c = state.cheats.find(x => x.id === id); const cal = state.profile.cheat.calendarId;
  if (!c || !cal) return false;
  const t = cheatText(c);
  const eventId = await Calendar.insert(cal, c.date, t.title, t.desc);
  if (!eventId) return false;
  set({ ...state, cheats: state.cheats.map(x => (x.id === id ? { ...x, eventId } : x)) });
  return true;
}
/** 메뉴 다시 뽑기 (한 번만) */
export async function rerollCheat(id: string) {
  const c = state.cheats.find(x => x.id === id); if (!c || c.rerolled) return;
  if (c.eventId) await Calendar.remove(c.eventId);
  set({ ...state, cheats: state.cheats.map(x => (x.id === id ? { ...x, menu: randomMenu(c.menu), rerolled: true, eventId: undefined } : x)) });
  await addCheatToCalendar(id);
  const n = state.cheats.find(x => x.id === id)!;
  toast(`새 메뉴: ${n.menu} · ${fmtMD(n.date)}`);
}
export function setCheat(patch: Partial<Profile['cheat']>) {
  const was = state.profile.cheat.on;
  const cheat = { ...state.profile.cheat, ...patch };
  // 다시 켜면 지금부터 셈
  const base = !was && cheat.on ? workoutDays(state) - state.cheats.length * cheat.every : state.cheatBase;
  set({ ...state, cheatBase: base, profile: { ...state.profile, cheat } });
}

export function cancelWorkout() { set({ ...state, active: null }); RestTimer.stopWorkout(); }
export function deleteSession(id: string) { set({ ...state, sessions: state.sessions.filter(s => s.id !== id) }); }

// ───────── 몸 기록 ─────────
export function addBody(b: BodyEntry) {
  const body = [...state.body.filter(x => x.date !== b.date), b].sort((x, y) => x.date.localeCompare(y.date));
  const profile = { ...state.profile, weight: b.weight };
  set({ ...state, body, profile });
}
export function addMeasure(m: Measure) {
  const measures = [...state.measures.filter(x => x.date !== m.date), m].sort((x, y) => x.date.localeCompare(y.date));
  set({ ...state, measures });
}
export function deleteMeasure(date: string) { set({ ...state, measures: state.measures.filter(m => m.date !== date) }); }
export function updateProfile(patch: Partial<Profile>) { saveProfile({ ...state.profile, ...patch }); }

export function deleteBody(date: string) { set({ ...state, body: state.body.filter(b => b.date !== date) }); }

export function exportData() { return JSON.stringify(state); }
export function importData(json: string): boolean {
  try {
    const d = JSON.parse(json) as AppData; if (!d.profile || !Array.isArray(d.sessions)) return false;
    const dp = defaultProfile();
    set({ ...emptyData(), ...d, profile: { ...dp, ...d.profile, voice: { ...dp.voice, ...d.profile.voice }, cheat: { ...dp.cheat, ...d.profile.cheat } }, active: null, cheats: d.cheats ?? [], cheatBase: d.cheatBase ?? 0 });
    return true;
  } catch { return false; }
}
export function resetAll() { RestTimer.stopWorkout(); set(emptyData()); }
