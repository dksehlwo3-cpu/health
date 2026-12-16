export interface DayTemplate {
  key: string;
  title: string;
  short: string;
  slots: string[][]; // 앞쪽 후보가 우선, 큰 근육 → 작은 근육 순
  cardio: string;
}

const T = (key: string, title: string, short: string, slots: string[][], cardio: string): DayTemplate => ({ key, title, short, slots, cardio });

export const TEMPLATES: Record<string, DayTemplate> = Object.fromEntries([
  T('FULL_A', '전신 A · 가슴 · 등 · 하체', '전신 A', [
    ['chest_press', 'dumbbell_press'], ['lat_pulldown', 'assisted_pullup', 'seated_row'], ['leg_press'],
    ['lateral_raise_machine', 'db_lateral'], ['leg_curl'], ['dead_bug', 'plank']
  ], 'incline_walk'),
  T('FULL_B', '전신 B · 윗가슴 · 등 · 엉덩이', '전신 B', [
    ['incline_press', 'pec_deck'], ['seated_row', 'chest_row'], ['hip_thrust', 'leg_press'],
    ['face_pull', 'reverse_pec_deck'], ['leg_extension'], ['pushdown'], ['crunch_machine', 'dead_bug']
  ], 'bike'),
  T('FULL_C', '전신 C · 어깨 · 등 · 하체 · 팔', '전신 C', [
    ['shoulder_press', 'lateral_raise_machine'], ['chest_row', 'lat_pulldown'], ['leg_press'],
    ['pec_deck', 'cable_fly'], ['leg_curl'], ['hammer_curl', 'arm_curl'], ['plank', 'dead_bug']
  ], 'incline_walk'),
  T('UPPER_A', '상체 A · 가슴 · 등 · 어깨 · 팔', '상체 A', [
    ['chest_press', 'dumbbell_press'], ['lat_pulldown', 'assisted_pullup'], ['lateral_raise_machine', 'db_lateral'],
    ['seated_row', 'chest_row'], ['pushdown'], ['hammer_curl', 'arm_curl'], ['crunch_machine', 'dead_bug']
  ], 'incline_walk'),
  T('UPPER_B', '상체 B · 윗가슴 · 등 두께 · 후면어깨', '상체 B', [
    ['incline_press', 'pec_deck'], ['chest_row', 'seated_row'], ['shoulder_press', 'lateral_raise_machine'],
    ['assisted_pullup', 'lat_pulldown'], ['face_pull', 'reverse_pec_deck'], ['overhead_tricep', 'pushdown'], ['arm_curl', 'hammer_curl']
  ], 'bike'),
  T('LOWER_A', '하체 A · 허벅지 · 코어', '하체 A', [
    ['leg_press'], ['leg_curl'], ['hip_thrust', 'hip_abduction'], ['leg_extension'], ['calf_raise'], ['plank', 'dead_bug']
  ], 'bike'),
  T('LOWER_B', '하체 B · 엉덩이 · 종아리', '하체 B', [
    ['hip_thrust', 'leg_press'], ['leg_press'], ['leg_curl'], ['hip_abduction'], ['leg_extension'], ['calf_raise'], ['crunch_machine', 'dead_bug']
  ], 'incline_walk'),
  T('PUSH_A', '밀기 A · 가슴 · 어깨 · 삼두', '밀기 A', [
    ['chest_press', 'dumbbell_press'], ['incline_press', 'pec_deck'], ['lateral_raise_machine', 'db_lateral'],
    ['pec_deck', 'cable_fly'], ['pushdown'], ['overhead_tricep'], ['crunch_machine', 'dead_bug']
  ], 'incline_walk'),
  T('PUSH_B', '밀기 B · 윗가슴 · 어깨 · 삼두', '밀기 B', [
    ['incline_press', 'chest_press'], ['shoulder_press', 'lateral_raise_machine'], ['cable_fly', 'pec_deck'],
    ['db_lateral', 'lateral_raise_machine'], ['overhead_tricep', 'pushdown'], ['dead_bug', 'plank']
  ], 'incline_walk'),
  T('PULL_A', '당기기 A · 등 넓이 · 후면어깨 · 이두', '당기기 A', [
    ['lat_pulldown', 'assisted_pullup'], ['seated_row', 'chest_row'], ['face_pull', 'reverse_pec_deck'],
    ['chest_row', 'seated_row'], ['hammer_curl', 'arm_curl'], ['back_extension'], ['dead_bug', 'plank']
  ], 'bike'),
  T('PULL_B', '당기기 B · 등 두께 · 후면어깨 · 이두', '당기기 B', [
    ['assisted_pullup', 'lat_pulldown'], ['chest_row', 'seated_row'], ['reverse_pec_deck', 'face_pull'],
    ['seated_row', 'lat_pulldown'], ['arm_curl', 'hammer_curl'], ['back_extension', 'dead_bug']
  ], 'bike'),
  T('LEGS_A', '하체 A · 허벅지 앞뒤', '하체 A', [
    ['leg_press'], ['leg_curl'], ['hip_thrust', 'hip_abduction'], ['leg_extension'], ['calf_raise'], ['plank', 'dead_bug']
  ], 'bike'),
  T('LEGS_B', '하체 B · 엉덩이 · 종아리', '하체 B', [
    ['hip_thrust', 'leg_press'], ['leg_press'], ['leg_curl'], ['hip_abduction'], ['leg_extension'], ['calf_raise'], ['crunch_machine', 'dead_bug']
  ], 'incline_walk')
].map(t => [t.key, t]));

export interface Program { days: number; name: string; desc: string; keys: string[] }

export function programFor(days: number): Program {
  const d = Math.min(6, Math.max(2, Math.round(days)));
  switch (d) {
    case 2: return { days: 2, name: '주 2일 · 전신 A/B', desc: '한 번에 온몸, 부위마다 주 2회', keys: ['FULL_A', 'FULL_B'] };
    case 3: return { days: 3, name: '주 3일 · 전신 A/B/C', desc: '초보 근성장에 가장 효율적인 전신 3회', keys: ['FULL_A', 'FULL_B', 'FULL_C'] };
    case 4: return { days: 4, name: '주 4일 · 상체/하체', desc: '상·하체 번갈아, 부위마다 주 2회', keys: ['UPPER_A', 'LOWER_A', 'UPPER_B', 'LOWER_B'] };
    case 5: return { days: 5, name: '주 5일 · 밀기/당기기/하체 + 상체/하체', desc: 'PPL 3일 + 상하체 2일', keys: ['PUSH_A', 'PULL_A', 'LEGS_A', 'UPPER_B', 'LOWER_B'] };
    default: return { days: 6, name: '주 6일 · 밀기/당기기/하체 ×2', desc: '하루는 짧게, 부위마다 주 2회', keys: ['PUSH_A', 'PULL_A', 'LEGS_A', 'PUSH_B', 'PULL_B', 'LEGS_B'] };
  }
}
