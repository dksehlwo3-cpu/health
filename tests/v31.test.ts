import { describe, expect, it } from 'vitest';
import { BY_ID } from '../src/domain/catalog';
import { makeActive, nextProgress, restFor, snap } from '../src/domain/engine';
import { bmr, intake, navyFat, sessionKcal } from '../src/domain/body';
import { cheatProgress, randomCheatDate, ymd } from '../src/domain/cheat';
import { parseInbody, parseSizeTable, type OcrLine } from '../src/domain/ocr';
import { fromTable, koreanSize } from '../src/domain/sizing';
import type { AppData, Session } from '../src/domain/types';

const base = (): AppData => ({
  version: 1, onboarded: true, progress: {}, settings: {}, excluded: [], sessions: [], body: [], measures: [], active: null, cheats: [], cheatBase: 0,
  profile: { name: '', gender: 'male', age: 40, height: 175, weight: 80, goal: 'muscle', days: 3, pains: [], defaultUnit: 'kg',
    alertMode: 'voice', alertVolume: .9, preBeep: true, learnRest: true, keepAwake: true, warmup: true,
    reminder: { on: false, hour: 19, minute: 0 }, heartCare: false, focus: [], fatMode: false,
    restFixed: 0, alertRoute: 'media', voice: { name: '', rate: .85, pitch: 1.05 }, activity: 'desk', cheat: { on: true, every: 5, calendarId: '', calendarName: '' } }
});

describe('기구 눈금 (49.5 · 66 · 82.5 lb)', () => {
  it('snap이 기구 숫자에 맞춤', () => {
    expect(snap(70, 16.5, 0)).toBe(66);
    expect(snap(75, 16.5, 0)).toBe(82.5);
    expect(snap(52, 10, 2.5)).toBe(52.5);
  });
  it('기구 눈금으로 처방하고 다 하면 다음 칸으로', () => {
    const d = base();
    d.settings.chest_press = { unit: 'lb', step: 16.5, base: 0 };
    const a = makeActive(BY_ID.chest_press, d, { minutes: 50, deload: false });
    expect(a.unit).toBe('lb');
    expect((a.target / 16.5) % 1).toBeCloseTo(0);
    a.sets.forEach(s => { s.done = true; s.reps = a.repMax; s.weight = 66; });
    const np = nextProgress(a, undefined, Date.now())!;
    expect(np.nextWeight).toBe(82.5);
    a.feedback = 'heavy';
    expect(nextProgress(a, undefined, Date.now())!.nextWeight).toBe(49.5);
  });
});

describe('휴식 고정', () => {
  it('전체 고정이면 모든 운동 같은 시간, 이 운동만 지정한 건 그대로', () => {
    const d = base(); d.profile.restFixed = 45;
    expect(restFor(BY_ID.leg_press, d)).toBe(45);
    expect(restFor(BY_ID.lateral_raise_machine, d)).toBe(45);
    d.settings.leg_press = { rest: 90, restManual: true };
    expect(restFor(BY_ID.leg_press, d)).toBe(90);
    d.settings.chest_press = { rest: 105 }; // 자동 학습 값은 고정이 이김
    expect(restFor(BY_ID.chest_press, d)).toBe(45);
  });
});

describe('칼로리 · 체지방', () => {
  it('기초대사량 (Mifflin)', () => { expect(bmr(base().profile)).toBe(Math.round(800 + 1093.75 - 200 + 5)); });
  it('운동 1시간 ≈ 300kcal대 (80kg)', () => {
    const s: Session = { id: 'x', templateKey: 'FULL_A', title: '', startedAt: 0, endedAt: 3600_000, exercises: [], volumeKg: 0 };
    expect(sessionKcal(s, 80)).toBe(320);
  });
  it('감량 목표면 유지보다 500 낮게, 기초대사 아래로는 안 내려감', () => {
    const d = base(); d.profile.goal = 'fatloss';
    const it1 = intake(d);
    expect(it1.kcal).toBeGreaterThanOrEqual(bmr(d.profile));
    expect(it1.protein).toBe(160);
  });
  it('해군 공식: 남 175cm 허리 92 목 39 → 20%대', () => {
    const v = navyFat(base().profile, { waist: 92, neck: 39 })!;
    expect(v).toBeGreaterThan(18); expect(v).toBeLessThan(26);
    expect(navyFat(base().profile, { waist: 92 })).toBeNull();
  });
});

describe('치팅데이', () => {
  it('5번 출석마다 1번, 날짜는 내일~다음 주 일요일', () => {
    const d = base();
    const day = 86_400_000, t0 = new Date('2026-12-14T09:00').getTime(); // 월
    for (let i = 0; i < 5; i++) d.sessions.push({ id: String(i), templateKey: 'FULL_A', title: '', startedAt: t0 - i * day, endedAt: t0 - i * day + 3600_000, exercises: [], volumeKg: 0 });
    expect(cheatProgress(d)).toEqual({ have: 5, need: 5 });
    for (let k = 0; k < 30; k++) {
      const s = randomCheatDate(d, t0, Math.random);
      expect(s > ymd(t0)).toBe(true);
      expect(s <= '2026-12-27').toBe(true);
    }
    d.cheats.push({ id: 'a', date: '2026-12-20', menu: '치킨', earnedAt: t0 });
    expect(cheatProgress(d).have).toBe(0);
  });
});

const L = (text: string, l: number, t: number, r: number, b: number): OcrLine => ({
  text, box: { l, t, r, b }, words: text.split(' ').map((w, i, arr) => { const W = (r - l) / arr.length; return { text: w, box: { l: l + i * W, t, r: l + (i + 1) * W, b } }; })
});

describe('사진 글자 인식 해석', () => {
  it('인바디 결과지: 정상범위 숫자는 건너뜀', () => {
    const r = parseInbody([
      L('체성분분석', 10, 10, 200, 30), L('2026.12.10 08:30', 300, 10, 500, 30),
      L('체중 (kg)', 10, 100, 120, 120), L('55.3~74.9', 400, 100, 500, 120), L('78.4', 150, 100, 200, 120),
      L('골격근량 (kg)', 10, 140, 120, 160), L('34.1', 150, 140, 200, 160), L('29.1~35.5', 400, 140, 500, 160),
      L('체지방률 (%)', 10, 180, 120, 200), L('24.8', 150, 180, 200, 200)
    ]);
    expect(r).toEqual({ weight: 78.4, muscle: 34.1, fat: 24.8, date: '2026-12-10' });
  });
  it('사이즈표: 사이즈가 가로(열)', () => {
    const t = parseSizeTable([
      L('SIZE S M L XL', 0, 0, 400, 20),
      L('총장 68 70 72 74', 0, 30, 400, 50),
      L('가슴단면 52 55 58 61', 0, 60, 400, 80)
    ])!;
    expect(t.sizes).toEqual(['S', 'M', 'L', 'XL']);
    expect(t.rows.chest).toEqual([52, 55, 58, 61]);
  });
  it('사이즈표: 사이즈가 세로(행)', () => {
    const t = parseSizeTable([
      L('사이즈 총장 어깨너비 가슴단면', 0, 0, 400, 20),
      L('M 70 46 55', 0, 30, 400, 50), L('L 72 48 58', 0, 60, 400, 80), L('XL 74 50 61', 0, 90, 400, 110)
    ])!;
    expect(t.sizes).toEqual(['M', 'L', 'XL']);
    expect(t.rows.chest).toEqual([55, 58, 61]);
  });
  it('추천: 내피 정사이즈, 아우터 한 치수 크게', () => {
    const t = { sizes: ['S', 'M', 'L', 'XL'], rows: { chest: [50, 53, 56, 59] } };
    expect(fromTable(t, { chest: 100 }, 'top')!.size).toBe('M'); // 106-100=6
    expect(fromTable(t, { chest: 100 }, 'outer')!.size).toBe('L');
    expect(koreanSize(base().profile, { chest: 98 }, 'top')!.size).toBe('100 (L)');
    expect(koreanSize(base().profile, { chest: 98 }, 'outer')!.size).toBe('105 (XL)');
  });
});
