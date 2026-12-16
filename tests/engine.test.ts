import { describe, expect, it } from 'vitest';
import { BY_ID, EXERCISES } from '../src/domain/catalog';
import { buildPlan, convert, makeActive, nextProgress, recommendMinutes, restFor } from '../src/domain/engine';
import { insights } from '../src/domain/insights';
import { programFor, TEMPLATES } from '../src/domain/program';
import type { AppData } from '../src/domain/types';

const base = (): AppData => ({
  version: 1, onboarded: true, progress: {}, settings: {}, excluded: [], sessions: [], body: [], measures: [], active: null, cheats: [], cheatBase: 0,
  profile: { name: '', gender: 'male', age: 40, height: 175, weight: 80, goal: 'muscle', days: 3, pains: [], defaultUnit: 'kg',
    alertMode: 'voice', alertVolume: .9, preBeep: true, learnRest: true, keepAwake: true, warmup: true,
    reminder: { on: false, hour: 19, minute: 0 }, heartCare: false, focus: [], fatMode: false,
    restFixed: 0, alertRoute: 'media', voice: { name: '', rate: .85, pitch: 1.05 }, activity: 'desk', cheat: { on: true, every: 5, calendarId: '', calendarName: '' } }
});

describe('카탈로그 · 프로그램', () => {
  it('모든 템플릿 운동 id가 존재', () => {
    for (const t of Object.values(TEMPLATES)) for (const slot of t.slots) for (const id of slot) expect(BY_ID[id], id).toBeTruthy();
    for (const e of EXERCISES) for (const a of e.alts) expect(BY_ID[a], `${e.id}→${a}`).toBeTruthy();
  });
  it('모든 운동에 세팅·포인트·꿀팁·실수 내용과 근육이 있음', () => {
    for (const e of EXERCISES) {
      expect(e.primary.length).toBeGreaterThan(0);
      expect(e.setup.length && e.cues.length && e.tips.length && e.mistakes.length).toBeTruthy();
    }
  });
  it('주 2~6일 모든 날, 추천 시간 안에 들어오는 루틴', () => {
    for (let days = 2; days <= 6; days++) {
      const d = base(); d.profile.days = days;
      const { minutes } = recommendMinutes(d);
      programFor(days).keys.forEach((_, i) => {
        const p = buildPlan(d, i, minutes);
        expect(p.exercises.length).toBeGreaterThanOrEqual(4);
        expect(p.minutes).toBeLessThanOrEqual(minutes + 5);
      });
    }
  });
});

describe('안전 · 맞춤', () => {
  it('어깨 통증이면 어깨 주의 기구가 빠짐', () => {
    const d = base(); d.profile.pains = ['shoulder'];
    for (let i = 0; i < 3; i++) for (const e of buildPlan(d, i, 55).exercises) expect(BY_ID[e.exId].caution).not.toContain('shoulder');
  });
  it('헬스장에 없는 기구는 빠지고 대체됨', () => {
    const d = base(); d.excluded = ['leg_press'];
    const p = buildPlan(d, 0, 55);
    expect(p.exercises.map(e => e.exId)).not.toContain('leg_press');
  });
  it('집중 부위: 앞으로 오고 세트 +1', () => {
    const d = base(); d.profile.focus = ['shoulder'];
    const p = buildPlan(d, 0, 55);
    expect(BY_ID[p.exercises[0].exId].category).toBe('shoulder');
    const normal = makeActive(BY_ID.lateral_raise_machine, base(), { minutes: 55, deload: false });
    expect(p.exercises[0].sets.length).toBe(normal.sets.length + 1);
  });
  it('체지방 관리 모드: 유산소 +10분, 휴식 짧게', () => {
    const d = base(); const f = base(); f.profile.fatMode = true;
    const cardio = (x: AppData) => buildPlan(x, 0, 55).exercises.filter(e => BY_ID[e.exId].kind === 'cardio').reduce((a, e) => a + e.targetReps, 0);
    expect(cardio(f)).toBe(cardio(d) + 10);
    expect(restFor(BY_ID.pec_deck, f)).toBeLessThan(restFor(BY_ID.pec_deck, d));
  });
  it('7일 이상 쉬면 80% 무게 · 시간 줄임', () => {
    const d = base();
    d.progress.chest_press = { weight: 50, unit: 'kg', reps: 10, nextWeight: 50, nextReps: 10, fails: 0, trend: 'HOLD', at: 0 };
    d.sessions = [{ id: 'x', templateKey: 'FULL_C', title: '', startedAt: Date.now() - 9 * 86400000, endedAt: Date.now() - 9 * 86400000 + 3e6, exercises: [], volumeKg: 0 }];
    const p = buildPlan(d, 0, 55);
    expect(p.deload).toBe(true);
    expect(p.exercises.find(e => e.exId === 'chest_press')!.target).toBe(40);
    expect(recommendMinutes(d).minutes).toBeLessThanOrEqual(40);
  });
});

describe('자동 증량 (적힌 대로 하면 올라감)', () => {
  it('8회→12회 매번 +1, 12회 성공하면 무게 +1칸', () => {
    let d = base();
    const seen: string[] = [];
    for (let n = 0; n < 6; n++) {
      const a = makeActive(BY_ID.chest_press, d, { minutes: 55, deload: false });
      seen.push(`${a.target}x${a.targetReps}`);
      a.sets = a.sets.map(s => ({ ...s, done: true }));
      d = { ...d, progress: { ...d.progress, chest_press: nextProgress(a, d.progress.chest_press, n)! } };
    }
    expect(seen).toEqual(['30x8', '30x9', '30x10', '30x11', '30x12', '35x8']);
  });
  it('낮춰서 하면 낮춘 값이 다음 처방, 2번 연속 하한 미달이면 한 칸 다운', () => {
    const a = makeActive(BY_ID.leg_curl, base(), { minutes: 55, deload: false });
    a.sets = a.sets.map(s => ({ ...s, done: true, weight: a.target - 5 }));
    expect(nextProgress(a, undefined, 0)!.nextWeight).toBe(a.target - 5);
    const b = { ...a, sets: a.sets.map(s => ({ ...s, weight: 30, reps: 6 })) };
    const p1 = nextProgress(b, undefined, 0)!;
    expect(p1.trend).toBe('HOLD');
    const p2 = nextProgress(b, p1, 0)!;
    expect(p2.trend).toBe('DOWN');
    expect(p2.nextWeight).toBe(25);
  });
  it('관절 불편 → 바로 한 칸 다운', () => {
    const a = makeActive(BY_ID.leg_press, base(), { minutes: 55, deload: false });
    a.sets = a.sets.map(s => ({ ...s, done: true })); a.feedback = 'pain';
    expect(nextProgress(a, undefined, 0)!.nextWeight).toBe(a.target - 10);
  });
});

describe('단위', () => {
  it('kg↔lb 변환, 칸은 변환 불가', () => {
    expect(Math.round(convert(100, 'lb', 'kg')! * 10) / 10).toBe(45.4);
    expect(convert(5, 'stack', 'kg')).toBeNull();
  });
  it('lb 기구는 lb로 처방', () => {
    const d = base(); d.settings.chest_press = { unit: 'lb' };
    const a = makeActive(BY_ID.chest_press, d, { minutes: 55, deload: false });
    expect(a.unit).toBe('lb'); expect(a.step).toBe(10); expect(a.target % 10).toBe(0);
  });
});

describe('신체 치수 → 제안', () => {
  it('허리/키 0.5 이상이면 체지방 관리 모드 제안', () => {
    const d = base(); d.measures = [{ date: '2026-12-01', waist: 92 }];
    expect(insights(d).some(i => i.action?.fatMode === true)).toBe(true);
  });
  it('어깨/허리 비율 낮으면 어깨·등 집중 제안', () => {
    const d = base(); d.measures = [{ date: '2026-12-01', waist: 85, shoulder: 108 }];
    expect(insights(d).find(i => i.id === 'v')?.action?.focus).toEqual(['shoulder', 'back']);
  });
  it('팔둘레 6주 정체 + 8회 운동 → 팔 집중 제안', () => {
    const d = base();
    d.measures = [{ date: '2026-10-01', arm: 33 }, { date: '2026-11-20', arm: 33.1 }];
    d.sessions = Array.from({ length: 9 }, (_, i) => ({ id: 's' + i, templateKey: 'FULL_A', title: '', startedAt: new Date('2026-10-05').getTime() + i * 4 * 86400000, endedAt: 0, exercises: [], volumeKg: 0 }));
    expect(insights(d).some(i => i.id === 'stall-arm')).toBe(true);
  });
});
