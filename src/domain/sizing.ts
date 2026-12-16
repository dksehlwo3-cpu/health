import type { SizeTable } from './ocr';
import type { Profile } from './types';

export type Garment = 'outer' | 'top' | 'bottom';
export const GARMENT_NAMES: Record<Garment, { name: string; desc: string; rule: string }> = {
  outer: { name: '아우터', desc: '패딩 · 코트 · 점퍼 · 자켓', rule: '정사이즈보다 한 치수 크게' },
  top: { name: '상의 · 내피', desc: '티셔츠 · 셔츠 · 니트 · 맨투맨', rule: '정사이즈' },
  bottom: { name: '하의', desc: '바지 · 청바지 · 슬랙스', rule: '정사이즈' }
};

/** 국내 남녀 상의 호칭 (가슴둘레 기준) */
const KR_TOP: [number, string][] = [[85, 'XS'], [90, 'S'], [95, 'M'], [100, 'L'], [105, 'XL'], [110, 'XXL'], [115, '3XL'], [120, '4XL']];
const KR_TOP_F: [number, string][] = [[80, 'XS'], [85, 'S'], [90, 'M'], [95, 'L'], [100, 'XL'], [105, 'XXL']];

export interface Body { chest?: number; waist?: number; hip?: number; thigh?: number }
export interface SizeAdvice { size: string; base: string; lines: string[]; uncertain: boolean }

/** 사이즈표 없이 몸 치수만으로 (국내 호칭) */
export function koreanSize(p: Profile, b: Body, g: Garment): SizeAdvice | null {
  if (g === 'bottom') {
    if (!b.waist) return null;
    const inch = Math.round(b.waist / 2.54);
    return { size: `${inch}인치`, base: `${inch}인치`, uncertain: true, lines: [`허리 ${b.waist}cm ≈ ${inch}인치`, '바지 허리는 배꼽보다 조금 아래라 1인치 작게 맞는 경우도 있어요'] };
  }
  if (!b.chest) return null;
  const table = p.gender === 'male' ? KR_TOP : KR_TOP_F;
  let i = table.findIndex(([c]) => c >= b.chest! - 1);
  if (i < 0) i = table.length - 1;
  const base = table[i];
  const pick = g === 'outer' ? table[Math.min(table.length - 1, i + 1)] : base;
  return {
    size: `${pick[0]} (${pick[1]})`, base: `${base[0]} (${base[1]})`, uncertain: true,
    lines: [`가슴둘레 ${b.chest}cm → 정사이즈 ${base[0]} (${base[1]})`, g === 'outer' ? '아우터는 안에 껴입으니 한 치수 크게' : '브랜드마다 차이가 있어 사이즈표를 올리면 더 정확해요']
  };
}

/**
 * 사이즈표(단면 cm) + 내 둘레 → 추천
 * 상의: 옷 가슴둘레(단면×2) - 내 가슴둘레 = 여유분. 6cm 이상인 가장 작은 사이즈가 정사이즈
 * 하의: 옷 허리(단면×2) ≥ 내 허리 - 2cm, 엉덩이(단면×2) ≥ 내 엉덩이 + 2cm 인 가장 작은 사이즈
 */
export function fromTable(t: SizeTable, b: Body, g: Garment): SizeAdvice | null {
  const n = t.sizes.length;
  const ok: boolean[] = Array(n).fill(true);
  const lines: string[] = [];
  let used = false;
  const check = (part: keyof SizeTable['rows'], body: number | undefined, need: (garment: number) => boolean, label: string) => {
    const row = t.rows[part]; if (!row || !body) return;
    used = true;
    row.forEach((v, i) => { if (v === null || !need(v)) ok[i] = false; });
    lines.push(label);
  };
  if (g === 'bottom') {
    check('waist', b.waist, v => v * 2 >= b.waist! - 2, `허리: 내 ${b.waist}cm, 옷 단면×2와 비교`);
    check('hip', b.hip, v => v * 2 >= b.hip! + 2, `엉덩이: 내 ${b.hip}cm + 여유 2cm`);
    check('thigh', b.thigh, v => v * 2 >= b.thigh! + 2, `허벅지: 내 ${b.thigh}cm + 여유 2cm`);
  } else {
    check('chest', b.chest, v => v * 2 - b.chest! >= 6, `가슴: 내 ${b.chest}cm + 여유 6cm 이상`);
  }
  if (!used) return null;
  const i = ok.findIndex(Boolean);
  if (i < 0) return { size: `${t.sizes[n - 1]} 이상`, base: t.sizes[n - 1], uncertain: true, lines: [...lines, '표의 가장 큰 사이즈도 작을 수 있어요'] };
  const j = g === 'outer' ? Math.min(n - 1, i + 1) : i;
  if (g === 'outer') lines.push(j > i ? `정사이즈 ${t.sizes[i]} → 아우터라 한 치수 크게` : `정사이즈 ${t.sizes[i]} (더 큰 사이즈가 표에 없음)`);
  const chest = t.rows.chest?.[j];
  if (g !== 'bottom' && chest && b.chest) lines.push(`${t.sizes[j]} 옷 가슴둘레 ${chest * 2}cm · 여유 ${Math.round(chest * 2 - b.chest)}cm`);
  return { size: t.sizes[j], base: t.sizes[i], lines, uncertain: false };
}
