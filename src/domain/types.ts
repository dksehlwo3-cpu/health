export type Gender = 'male' | 'female';
export type Goal = 'muscle' | 'fatloss' | 'strength';
export type Pain = 'shoulder' | 'knee' | 'back' | 'wrist';
export type Unit = 'kg' | 'lb' | 'stack';
export type AlertMode = 'voice' | 'sound' | 'vibrate';
export type Category = 'chest' | 'back' | 'shoulder' | 'legs' | 'arms' | 'core' | 'cardio';
export type Equipment = 'machine' | 'cable' | 'dumbbell' | 'bodyweight' | 'cardio';
export type Kind = 'compound' | 'isolation' | 'core' | 'cardio';
export type Feedback = 'good' | 'heavy' | 'pain';
export type Trend = 'UP_REPS' | 'UP_WEIGHT' | 'HOLD' | 'DOWN' | '';

export interface Exercise {
  id: string;
  name: string;
  nameEn: string;
  category: Category;
  equipment: Equipment;
  kind: Kind;
  /** wger 근육 번호: 주동근 / 보조근 */
  primary: number[];
  secondary: number[];
  repMin: number;
  repMax: number;
  sets: number;
  stepKg: number; // 0 = 맨몸/유산소
  ratioM: number; // 체중 대비 시작 무게
  ratioF: number;
  caution: Pain[];
  alts: string[];
  setup: string[];
  cues: string[];
  tips: string[];
  mistakes: string[];
  warn?: string;
  tempo: string;
  breathing: string;
  timeUnit?: 'sec' | 'min'; // 플랭크=초, 유산소=분
}

export interface SetLog {
  weight: number;
  reps: number;
  done: boolean;
  warmup?: boolean;
  doneAt?: number;
}

export interface ActiveExercise {
  exId: string;
  unit: Unit;
  step: number;
  target: number; // 처방 무게
  targetReps: number;
  repMin: number;
  repMax: number;
  rest: number;
  hint: string;
  trend: Trend;
  sets: SetLog[];
  feedback?: Feedback;
  swappedFrom?: string;
}

export interface Plan {
  templateKey: string;
  title: string;
  short: string;
  dayIndex: number;
  dayCount: number;
  minutes: number;
  deload: boolean;
  notes: string[];
  exercises: ActiveExercise[];
}

export interface ActiveWorkout {
  plan: Plan;
  startedAt: number;
  current: number;
  restEndAt: number;
  restTotal: number;
  restLabel: string;
}

export interface Progress {
  weight: number;
  unit: Unit;
  reps: number;
  nextWeight: number;
  nextReps: number;
  fails: number;
  trend: Trend;
  at: number;
}

export interface ExerciseSetting {
  unit?: Unit;
  step?: number;
  rest?: number;
  restManual?: boolean;
}

export interface SessionExercise {
  exId: string;
  unit: Unit;
  sets: SetLog[];
  volumeKg: number;
}

export interface Session {
  id: string;
  templateKey: string;
  title: string;
  startedAt: number;
  endedAt: number;
  exercises: SessionExercise[];
  volumeKg: number;
}

export interface BodyEntry {
  date: string; // yyyy-mm-dd
  weight: number;
  fat?: number;
  muscle?: number;
}

export interface Measure {
  date: string;
  waist?: number;
  hip?: number;
  chest?: number;
  shoulder?: number;
  arm?: number;
  thigh?: number;
}
export type Focus = 'chest' | 'back' | 'shoulder' | 'arms' | 'legs';

export interface Profile {
  name: string;
  gender: Gender;
  age: number;
  height: number;
  weight: number;
  goal: Goal;
  days: number; // 주 2~6일
  pains: Pain[];
  defaultUnit: Unit;
  alertMode: AlertMode;
  alertVolume: number;
  preBeep: boolean;
  learnRest: boolean;
  keepAwake: boolean;
  warmup: boolean;
  reminder: { on: boolean; hour: number; minute: number };
  heartCare: boolean; // 심장/혈압 주의: 휴식 길게, 숨 참지 않기 안내
  focus: Focus[]; // 집중해서 키울 부위
  fatMode: boolean; // 체지방 관리 모드
}

export interface AppData {
  version: 1;
  onboarded: boolean;
  profile: Profile;
  progress: Record<string, Progress>;
  settings: Record<string, ExerciseSetting>;
  excluded: string[]; // 헬스장에 없는 기구
  sessions: Session[];
  body: BodyEntry[];
  measures: Measure[];
  active: ActiveWorkout | null;
}
