import { dayStart } from './engine';
import type { AppData, CheatDay } from './types';

const DAY = 86_400_000;

export const CHEAT_MENUS = [
  '치킨 (반반)', '피자 한 판', '삼겹살 + 볶음밥', '마라탕 + 꿔바로우', '떡볶이 + 튀김 + 순대', '수제버거 세트',
  '초밥 모둠', '족발 · 보쌈', '짜장면 + 탕수육', '곱창 · 막창', '돈가스 + 우동', '라멘 + 교자', '크림 파스타 + 피자',
  '양꼬치 + 꿔바로우', '닭갈비 + 볶음밥', '회 한 접시', '부대찌개 + 라면사리', '찜닭', '쌀국수 + 반미', '케이크 · 디저트 카페'
];

export const ymd = (t: number) => { const d = new Date(t); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`; };
export const fmtMD = (s: string) => { const d = new Date(s + 'T00:00'); return `${d.getMonth() + 1}/${d.getDate()}(${'일월화수목금토'[d.getDay()]})`; };

/** 운동한 날 수 (하루 여러 번 해도 1일) */
export function workoutDays(d: AppData): number {
  return new Set(d.sessions.map(s => dayStart(s.startedAt))).size;
}

/** 다음 치팅데이까지 */
export function cheatProgress(d: AppData): { have: number; need: number } {
  const every = d.profile.cheat.every || 5;
  const since = Math.max(0, workoutDays(d) - d.cheatBase);
  return { have: since - d.cheats.length * every, need: every };
}

export function upcomingCheat(d: AppData, now = Date.now()): CheatDay | undefined {
  const today = ymd(now);
  return d.cheats.filter(c => c.date >= today).sort((a, b) => a.date.localeCompare(b.date))[0];
}

/** 이번 주 남은 날 ~ 다음 주 일요일 사이 랜덤 (내일부터, 이미 잡힌 날 제외) */
export function randomCheatDate(d: AppData, now = Date.now(), rnd = Math.random): string {
  const start = dayStart(now) + DAY;
  const dt = new Date(dayStart(now));
  const toSun = (7 - dt.getDay()) % 7; // 이번 주 일요일까지
  const end = dayStart(now) + (toSun + 7) * DAY; // 다음 주 일요일
  const taken = new Set(d.cheats.map(c => c.date));
  const days: string[] = [];
  for (let t = start; t <= end; t += DAY) { const s = ymd(t); if (!taken.has(s)) days.push(s); }
  return days[Math.floor(rnd() * days.length)] ?? ymd(start);
}

export function randomMenu(except?: string, rnd = Math.random): string {
  const list = CHEAT_MENUS.filter(m => m !== except);
  return list[Math.floor(rnd() * list.length)];
}
