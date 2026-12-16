import { BY_ID } from './catalog';
import { dayStart } from './engine';
import type { Activity, AppData, Measure, Profile, Session } from './types';

const DAY = 86_400_000;
const latest = (ms: Measure[], k: keyof Measure) => [...ms].reverse().find(m => m[k] !== undefined)?.[k] as number | undefined;

export const ACTIVITY: Record<Activity, { name: string; desc: string; f: number }> = {
  desk: { name: '주로 앉아서', desc: '사무직 · 운전', f: 1.2 },
  light: { name: '자주 움직임', desc: '서서 일함 · 매장 · 걷는 일 많음', f: 1.35 },
  active: { name: '몸 쓰는 일', desc: '현장 · 배달 · 물류', f: 1.5 }
};

/** 기초대사량 (Mifflin-St Jeor) */
export function bmr(p: Profile, weight = p.weight): number {
  return Math.round(10 * weight + 6.25 * p.height - 5 * p.age + (p.gender === 'male' ? 5 : -161));
}

export const bmi = (p: Profile, weight = p.weight) => weight / Math.pow(p.height / 100, 2);

/**
 * 운동 소모 칼로리 (기초대사 제외한 '추가' 소모, 대략치)
 * 근력운동: 세트+휴식을 포함한 시간 × MET 5 (ACSM 중강도 저항운동 3.5~6 사이)
 * 유산소: 경사 걷기 MET 6, 실내 자전거 MET 6.8
 */
export function sessionKcal(s: Session, weightKg: number): number {
  let cardioMin = 0, cardioKcal = 0;
  for (const e of s.exercises) {
    const ex = BY_ID[e.exId];
    if (ex?.kind !== 'cardio') continue;
    const min = e.sets.reduce((a, x) => a + x.reps, 0);
    const met = ex.id === 'bike' ? 6.8 : 6;
    cardioMin += min; cardioKcal += (met - 1) * weightKg * min / 60;
  }
  const totalMin = Math.max(0, (s.endedAt - s.startedAt) / 60000);
  const liftMin = Math.max(0, Math.min(150, totalMin - cardioMin));
  return Math.round((5 - 1) * weightKg * liftMin / 60 + cardioKcal);
}

export function dayKcal(d: AppData, t = Date.now()): { bmr: number; daily: number; workout: number; total: number } {
  const p = d.profile, b = bmr(p);
  const daily = Math.round(b * ACTIVITY[p.activity ?? 'desk'].f) - b;
  const s0 = dayStart(t);
  const workout = d.sessions.filter(s => s.startedAt >= s0 && s.startedAt < s0 + DAY).reduce((a, s) => a + sessionKcal(s, p.weight), 0);
  return { bmr: b, daily, workout, total: b + daily + workout };
}

/** 하루 권장 섭취 (최근 7일 평균 운동 소모로 계산해 날마다 크게 흔들리지 않게) */
export function intake(d: AppData, now = Date.now()): { kcal: number; protein: number; tdee: number; label: string } {
  const p = d.profile, b = bmr(p);
  const week = d.sessions.filter(s => s.startedAt >= now - 7 * DAY).reduce((a, s) => a + sessionKcal(s, p.weight), 0) / 7;
  const tdee = Math.round(b * ACTIVITY[p.activity ?? 'desk'].f + week);
  let kcal = tdee, label = '유지';
  if (p.goal === 'fatloss') { kcal = tdee - 500; label = '감량 (주 0.5kg)'; }
  else if (p.fatMode) { kcal = tdee - 300; label = '체지방 관리'; }
  else if (p.goal === 'muscle' || p.goal === 'strength') { kcal = tdee + 200; label = '근육 증가'; }
  kcal = Math.max(kcal, Math.round(b * 1.05), p.gender === 'male' ? 1500 : 1200);
  const protein = Math.round(p.weight * (p.goal === 'fatloss' || p.fatMode ? 2.0 : 1.6));
  return { kcal: Math.round(kcal / 10) * 10, protein, tdee, label };
}

/** 미 해군 둘레 공식 체지방률 (오차 ±3~4%p). 키·허리·목(여성은 엉덩이도) 필요 */
export function navyFat(p: Profile, m: { waist?: number; neck?: number; hip?: number }): number | null {
  const { waist, neck, hip } = m;
  if (!waist || !neck || waist <= neck) return null;
  const inch = (c: number) => c / 2.54, h = inch(p.height);
  let v: number;
  if (p.gender === 'male') v = 86.010 * Math.log10(inch(waist - neck)) - 70.041 * Math.log10(h) + 36.76;
  else { if (!hip) return null; v = 163.205 * Math.log10(inch(waist + hip - neck)) - 97.684 * Math.log10(h) - 78.387; }
  return v > 2 && v < 65 ? Math.round(v * 10) / 10 : null;
}

export interface FatInfo { value: number; source: 'inbody' | 'navy'; date: string }
/** 최근 30일 안의 인바디 값이 있으면 그걸, 없으면 둘레 공식 */
export function bodyFat(d: AppData, now = Date.now()): FatInfo | null {
  const ib = [...d.body].reverse().find(b => b.fat);
  if (ib && now - new Date(ib.date).getTime() < 30 * DAY) return { value: ib.fat!, source: 'inbody', date: ib.date };
  const ms = d.measures;
  const waist = latest(ms, 'waist'), neck = latest(ms, 'neck'), hip = latest(ms, 'hip');
  const v = navyFat(d.profile, { waist, neck, hip });
  const date = [...ms].reverse().find(m => m.waist !== undefined)?.date ?? '';
  return v === null ? (ib ? { value: ib.fat!, source: 'inbody', date: ib.date } : null) : { value: v, source: 'navy', date };
}

export function fatLevel(gender: Profile['gender'], v: number): { label: string; tone: 'good' | 'info' | 'warn' } {
  const [a, b, c] = gender === 'male' ? [14, 20, 25] : [21, 28, 33];
  return v < a ? { label: '탄탄', tone: 'good' } : v < b ? { label: '좋음', tone: 'good' } : v < c ? { label: '보통', tone: 'info' } : { label: '관리 필요', tone: 'warn' };
}
