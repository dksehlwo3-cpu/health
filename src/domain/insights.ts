import type { AppData, Focus, Measure } from './types';
import { daysBetween } from './engine';

export interface Insight {
  id: string;
  tone: 'good' | 'warn' | 'info';
  title: string;
  body: string;
  action?: { label: string; fatMode?: boolean; focus?: Focus[] };
}

const DAY = 86_400_000;
const latest = (ms: Measure[], k: keyof Measure) => [...ms].reverse().find(m => m[k] !== undefined);
export const MEASURE_NAMES: Record<string, string> = { neck: '목', waist: '허리', hip: '엉덩이', chest: '가슴', shoulder: '어깨', arm: '팔', thigh: '허벅지' };

/** 7일 이동 평균 체중 */
export function weightTrend(d: AppData): { date: string; avg: number }[] {
  const b = d.body;
  return b.map((e, i) => {
    const t = new Date(e.date).getTime();
    const win = b.slice(0, i + 1).filter(x => t - new Date(x.date).getTime() < 7 * DAY);
    return { date: e.date, avg: win.reduce((a, x) => a + x.weight, 0) / win.length };
  });
}

/** 신체 기록 → 루틴 제안 (사용자가 눌러야 적용) */
export function insights(d: AppData, now = Date.now()): Insight[] {
  const out: Insight[] = [];
  const p = d.profile, ms = d.measures;
  const waist = latest(ms, 'waist')?.waist;
  const ratio = waist ? waist / p.height : null;
  if (ratio !== null) {
    if (ratio >= 0.5 && !p.fatMode) out.push({
      id: 'fat', tone: 'warn', title: `허리/키 비율 ${ratio.toFixed(2)} · 뱃살 관리가 필요해요`,
      body: '복근 운동만으로 배의 지방이 먼저 빠지지는 않아요. 유산소를 10분 늘리고 휴식을 줄여 전체 지방을 태우는 게 정답이에요. 허리둘레로 효과를 확인해요.',
      action: { label: '체지방 관리 모드 켜기', fatMode: true }
    });
    else if (ratio < 0.47 && p.fatMode) out.push({
      id: 'fat-off', tone: 'good', title: `허리/키 ${ratio.toFixed(2)} · 목표 범위 도달!`,
      body: '이제 유산소를 줄이고 근육 키우는 데 시간을 더 써도 돼요.', action: { label: '체지방 관리 모드 끄기', fatMode: false }
    });
  }
  const sh = latest(ms, 'shoulder')?.shoulder;
  if (sh && waist) {
    const r = sh / waist, target = p.gender === 'male' ? 1.4 : 1.25;
    if (r < target - 0.05 && !(p.focus.includes('shoulder') && p.focus.includes('back'))) out.push({
      id: 'v', tone: 'info', title: `어깨/허리 비율 ${r.toFixed(2)} (목표 ${target})`,
      body: '어깨 옆쪽과 등 넓이를 키우면 허리가 같아도 훨씬 날씬하고 넓어 보여요.',
      action: { label: '어깨 · 등 집중하기', focus: [...new Set([...p.focus, 'shoulder', 'back'] as Focus[])] }
    });
  }
  // 팔 · 허벅지 정체 (6주 이상, 0.3cm 이하 변화, 그동안 8회 이상 운동)
  for (const [k, f, name] of [['arm', 'arms', '팔'], ['thigh', 'legs', '허벅지']] as [keyof Measure, Focus, string][]) {
    const hist = ms.filter(m => m[k] !== undefined);
    if (hist.length < 2) continue;
    const last = hist[hist.length - 1];
    const old = [...hist].reverse().find(m => daysBetween(new Date(m.date).getTime(), new Date(last.date).getTime()) >= 42);
    if (!old) continue;
    const trained = d.sessions.filter(s => s.startedAt >= new Date(old.date).getTime()).length;
    if (trained >= 8 && (last[k] as number) - (old[k] as number) <= 0.3 && !p.focus.includes(f)) out.push({
      id: 'stall-' + k, tone: 'info', title: `${name}둘레가 6주째 그대로예요`,
      body: `${name} 운동을 앞으로 옮기고 세트를 1개씩 늘리면 정체를 뚫는 데 도움이 돼요.`,
      action: { label: `${name} 집중하기`, focus: [...p.focus, f] }
    });
  }
  // 측정 알림
  const lastM = ms[ms.length - 1];
  if (!lastM) out.push({ id: 'measure-first', tone: 'info', title: '신체 치수를 한 번 재볼까요?', body: '줄자로 목·허리만 재도 체지방률이 나오고 루틴 제안이 정확해져요. 2~4주에 한 번이면 충분해요.' });
  else if (daysBetween(new Date(lastM.date).getTime(), now) >= 21) out.push({ id: 'measure-again', tone: 'info', title: '치수 잴 때가 됐어요', body: `마지막 측정 ${daysBetween(new Date(lastM.date).getTime(), now)}일 전 · 아침 공복에 같은 위치로 재세요.` });
  // 체중 정체 (감량 목표)
  const tr = weightTrend(d);
  if ((p.goal === 'fatloss' || p.fatMode) && tr.length >= 10) {
    const lastT = tr[tr.length - 1];
    const twoWeeks = [...tr].reverse().find(x => daysBetween(new Date(x.date).getTime(), new Date(lastT.date).getTime()) >= 14);
    if (twoWeeks && lastT.avg >= twoWeeks.avg - 0.1) out.push({
      id: 'plateau', tone: 'warn', title: '2주째 체중 평균이 그대로예요',
      body: '운동은 잘하고 있어요. 하루 한 가지만 바꿔보세요: 저녁 밥 1/3 줄이기, 또는 음료를 물/제로로.'
    });
  }
  return out;
}
