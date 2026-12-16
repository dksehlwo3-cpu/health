/** 사진 글자 인식 결과 (폰 안의 ML Kit) */
export interface Box { l: number; t: number; r: number; b: number }
export interface OcrWord { text: string; box: Box }
export interface OcrLine { text: string; box: Box; words: OcrWord[] }

const cy = (b: Box) => (b.t + b.b) / 2;
const NUM = /(\d{1,3}(?:[.,]\d{1,2})?)/g;
const num = (s: string) => Number(s.replace(',', '.'));

// ───────── 인바디 결과지 · 인바디 앱 화면 ─────────
export interface InbodyResult { weight?: number; muscle?: number; fat?: number; date?: string }

const LABELS: { k: keyof InbodyResult; re: RegExp; min: number; max: number }[] = [
  { k: 'weight', re: /(체\s*중(?!\s*조절)|^weight\b|\bweight\s*\(?kg)/i, min: 30, max: 200 },
  { k: 'muscle', re: /(골격근\s*량|골격근|skeletal\s*muscle|\bSMM\b)/i, min: 10, max: 70 },
  { k: 'fat', re: /(체지방\s*률|percent\s*body\s*fat|\bPBF\b)/i, min: 3, max: 60 }
];

/** 범위(55.3~74.9)나 괄호 안 숫자는 정상범위 표시라 건너뜀 */
function valuesIn(text: string): number[] {
  const clean = text.replace(/\(?\s*\d{1,3}(?:[.,]\d)?\s*[~\-–]\s*\d{1,3}(?:[.,]\d)?\s*\)?/g, ' ');
  return [...clean.matchAll(NUM)].map(m => num(m[1]));
}

export function parseInbody(lines: OcrLine[]): InbodyResult {
  const out: InbodyResult = {};
  for (const L of LABELS) {
    for (const line of lines) {
      const m = line.text.match(L.re);
      if (!m) continue;
      // 1) 같은 줄, 라벨 뒤 숫자
      const after = line.text.slice((m.index ?? 0) + m[0].length);
      let v = valuesIn(after).find(x => x >= L.min && x <= L.max);
      // 2) 같은 높이, 오른쪽에 있는 다른 줄 (표 형태)
      if (v === undefined) {
        const h = Math.max(8, line.box.b - line.box.t);
        const right = lines.filter(o => o !== line && o.box.l > line.box.l && Math.abs(cy(o.box) - cy(line.box)) < h * 0.7)
          .sort((a, b) => a.box.l - b.box.l);
        for (const o of right) { v = valuesIn(o.text).find(x => x >= L.min && x <= L.max); if (v !== undefined) break; }
      }
      // 3) 바로 아래 줄 (앱 화면: 라벨 아래 큰 숫자)
      if (v === undefined) {
        const below = lines.filter(o => o.box.t >= line.box.b - 2 && o.box.t - line.box.b < (line.box.b - line.box.t) * 2.5
          && o.box.l < line.box.r + 40 && o.box.r > line.box.l - 40).sort((a, b) => a.box.t - b.box.t);
        for (const o of below) { v = valuesIn(o.text).find(x => x >= L.min && x <= L.max); if (v !== undefined) break; }
      }
      if (v !== undefined) { out[L.k] = v as never; break; }
    }
  }
  const all = lines.map(l => l.text).join(' ');
  const dm = all.match(/(20\d{2})\s*[.\-/년]\s*(\d{1,2})\s*[.\-/월]\s*(\d{1,2})/);
  if (dm) out.date = `${dm[1]}-${dm[2].padStart(2, '0')}-${dm[3].padStart(2, '0')}`;
  return out;
}

// ───────── 쇼핑몰 사이즈표 ─────────
export type Part = 'length' | 'shoulder' | 'chest' | 'sleeve' | 'waist' | 'hip' | 'thigh' | 'rise' | 'hem';
export const PART_NAMES: Record<Part, string> = {
  length: '총장', shoulder: '어깨너비', chest: '가슴단면', sleeve: '소매길이', waist: '허리단면', hip: '엉덩이단면', thigh: '허벅지단면', rise: '밑위', hem: '밑단단면'
};
const PART_RE: [Part, RegExp][] = [
  ['length', /(총\s*장|총\s*기장|기장|length)/i], ['shoulder', /(어깨|shoulder)/i], ['chest', /(가슴|chest|bust|품)/i],
  ['sleeve', /(소매|팔\s*길이|sleeve)/i], ['waist', /(허리|waist)/i], ['hip', /(엉덩이|힙|hip)/i], ['thigh', /(허벅지|thigh)/i],
  ['rise', /(밑\s*위|rise)/i], ['hem', /(밑\s*단|hem)/i]
];
const SIZE_RE = /^(XXS|XS|S|M|L|XL|XXL|XXXL|[2-5]XL|FREE|F|OS|\d{2,3})$/i;
const ALPHA = /^(XXS|XS|S|M|L|XL|XXL|XXXL|[2-5]XL|FREE|F|OS)$/i;

export interface SizeTable { sizes: string[]; rows: Partial<Record<Part, (number | null)[]>> }

/** 단어 위치로 표를 다시 짬. 사이즈가 가로(열)든 세로(행)든 처리 */
export function parseSizeTable(lines: OcrLine[]): SizeTable | null {
  const words = lines.flatMap(l => (l.words.length ? l.words : [{ text: l.text, box: l.box }]))
    .map(w => ({ ...w, text: w.text.trim().replace(/[|:]/g, '') })).filter(w => w.text);
  const sizeWords = words.filter(w => ALPHA.test(w.text));
  // 사이즈 라벨이 2개 이상 같은 줄(가로)에 있으면 열 방향, 같은 세로줄이면 행 방향
  const groupBy = (arr: typeof words, key: (w: typeof words[number]) => number, tol: number) => {
    const gs: (typeof words)[] = [];
    for (const w of [...arr].sort((a, b) => key(a) - key(b))) {
      const g = gs.find(g => Math.abs(key(g[0]) - key(w)) < tol);
      if (g) g.push(w); else gs.push([w]);
    }
    return gs;
  };
  const h = (w: typeof words[number]) => Math.max(6, w.box.b - w.box.t);
  const avgH = words.length ? words.reduce((a, w) => a + h(w), 0) / words.length : 10;
  let sizes: typeof words = [];
  let horizontal = true;
  const rowsG = groupBy(sizeWords, w => cy(w.box), avgH * 0.6).sort((a, b) => b.length - a.length);
  const colsG = groupBy(sizeWords, w => (w.box.l + w.box.r) / 2, avgH * 1.2).sort((a, b) => b.length - a.length);
  if ((rowsG[0]?.length ?? 0) >= 2 && (rowsG[0].length >= (colsG[0]?.length ?? 0))) sizes = rowsG[0].sort((a, b) => a.box.l - b.box.l);
  else if ((colsG[0]?.length ?? 0) >= 2) { sizes = colsG[0].sort((a, b) => a.box.t - b.box.t); horizontal = false; }
  else {
    // 숫자 사이즈 (90 95 100 105 …): 5 간격으로 늘어나는 85~130 숫자 줄
    const numeric = words.filter(w => /^\d{2,3}$/.test(w.text) && +w.text >= 80 && +w.text <= 130 && +w.text % 5 === 0);
    const g = groupBy(numeric, w => cy(w.box), avgH * 0.6).sort((a, b) => b.length - a.length)[0];
    if (!g || g.length < 2) return null;
    sizes = g.sort((a, b) => a.box.l - b.box.l);
  }
  const partWords = words.filter(w => PART_RE.some(([, re]) => re.test(w.text)) && !SIZE_RE.test(w.text));
  const rows: SizeTable['rows'] = {};
  const isVal = (t: string) => /^\d{1,3}([.,]\d)?$/.test(t);
  for (const pw of partWords) {
    const part = PART_RE.find(([, re]) => re.test(pw.text))![0];
    if (rows[part]) continue;
    const vals = sizes.map(sz => {
      // 열 방향: 라벨과 같은 높이 + 사이즈와 같은 세로줄 / 행 방향: 라벨과 같은 세로줄 + 사이즈와 같은 높이
      const cand = words.filter(w => isVal(w.text) && w !== sz && (horizontal
        ? Math.abs(cy(w.box) - cy(pw.box)) < avgH * 0.7 && Math.abs((w.box.l + w.box.r) / 2 - (sz.box.l + sz.box.r) / 2) < Math.max(avgH * 2.2, (sz.box.r - sz.box.l) * 1.5)
        : Math.abs(cy(w.box) - cy(sz.box)) < avgH * 0.7 && Math.abs((w.box.l + w.box.r) / 2 - (pw.box.l + pw.box.r) / 2) < Math.max(avgH * 2.2, (pw.box.r - pw.box.l) * 0.9)));
      const mid = (w: typeof words[number]) => (w.box.l + w.box.r) / 2;
      const dist = (w: typeof words[number]) => horizontal ? Math.abs(mid(w) - mid(sz)) : Math.abs(cy(w.box) - cy(sz.box)) + Math.abs(mid(w) - mid(pw)) * 0.01;
      cand.sort((x, y) => dist(x) - dist(y));
      const v = cand[0] ? num(cand[0].text) : null;
      return v !== null && v > 5 && v < 200 ? v : null;
    });
    if (vals.filter(v => v !== null).length >= Math.min(2, sizes.length)) rows[part] = vals;
  }
  if (!Object.keys(rows).length) return null;
  return { sizes: sizes.map(s => s.text.toUpperCase()), rows };
}
