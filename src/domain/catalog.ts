import type { Exercise } from './types';

/*
 * 근육 번호 (wger 근육 그림)
 * 1 이두 · 2 어깨(삼각근) · 3 앞톱니 · 4 가슴 · 5 삼두 · 6 복직근 · 7 종아리(비복근) · 8 엉덩이(대둔근)
 * 9 승모근 · 10 허벅지 앞(대퇴사두) · 11 허벅지 뒤(햄스트링) · 12 광배근 · 13 상완근 · 14 옆구리(복사근)
 * 15 가자미근 · 16 척추기립근
 */
export const MUSCLE_NAMES: Record<number, string> = {
  1: '이두', 2: '어깨', 3: '앞톱니근', 4: '가슴', 5: '삼두', 6: '복근', 7: '종아리', 8: '엉덩이',
  9: '승모근', 10: '허벅지 앞', 11: '허벅지 뒤', 12: '광배근(등)', 13: '상완근', 14: '옆구리', 15: '가자미근', 16: '허리(기립근)'
};

const E = (e: Exercise) => e;

export const EXERCISES: Exercise[] = [
  // ───────── 가슴 ─────────
  E({
    id: 'chest_press', name: '체스트 프레스', nameEn: 'Chest Press', category: 'chest', equipment: 'machine', kind: 'compound',
    primary: [4], secondary: [2, 5], repMin: 8, repMax: 12, sets: 3, stepKg: 5, ratioM: 0.4, ratioF: 0.22, caution: ['shoulder'],
    alts: ['dumbbell_press', 'pec_deck'],
    setup: ['의자 높이: 손잡이가 가슴 한가운데(젖꼭지 높이)에 오게', '시작 위치: 팔꿈치가 몸통보다 살짝 뒤에 있을 때 손잡이가 잡히게', '등·엉덩이를 등받이에 붙이고 발은 바닥에'],
    cues: ['날개뼈를 모아 가슴을 편 상태로 고정', '팔꿈치는 몸통에서 45도 정도 벌려서', '팔을 끝까지 잠그기 직전까지 밀기'],
    tips: ['손으로 미는 게 아니라 "가슴으로 손잡이를 모은다"는 느낌이면 가슴에 더 들어와요', '돌아올 때 2초 버티면 같은 무게로도 효과가 커요'],
    mistakes: ['밀 때 어깨가 앞으로 튀어나옴 → 날개뼈를 등받이에 붙이기', '엉덩이가 들리며 반동 사용'],
    warn: '어깨 앞쪽이 찌릿하면 의자를 한 칸 올리고 무게를 낮추세요',
    tempo: '밀기 1초 · 돌아오기 2초', breathing: '밀 때 후~ 내쉬기'
  }),
  E({
    id: 'incline_press', name: '인클라인 체스트 프레스', nameEn: 'Incline Chest Press', category: 'chest', equipment: 'machine', kind: 'compound',
    primary: [4], secondary: [2, 5], repMin: 8, repMax: 12, sets: 3, stepKg: 5, ratioM: 0.32, ratioF: 0.18, caution: ['shoulder'],
    alts: ['chest_press', 'cable_fly'],
    setup: ['의자 높이: 손잡이가 윗가슴(쇄골 아래)에 오게', '등받이에 엉덩이를 끝까지 넣고 앉기'],
    cues: ['턱은 살짝 당기고 시선은 정면', '손목을 세워 주먹과 팔뚝이 일직선', '위쪽 대각선(이마 앞)으로 밀기'],
    tips: ['윗가슴은 평평한 프레스보다 가벼운 무게로도 충분히 자극돼요', '어깨가 으쓱 올라가면 무게가 무겁다는 신호'],
    mistakes: ['허리를 과하게 띄워 평평한 프레스처럼 만듦', '팔꿈치를 너무 벌려 어깨에 부담'],
    tempo: '밀기 1초 · 돌아오기 2초', breathing: '밀 때 내쉬기'
  }),
  E({
    id: 'pec_deck', name: '펙덱 플라이', nameEn: 'Pec Deck', category: 'chest', equipment: 'machine', kind: 'isolation',
    primary: [4], secondary: [2], repMin: 10, repMax: 15, sets: 3, stepKg: 5, ratioM: 0.3, ratioF: 0.17, caution: [],
    alts: ['cable_fly', 'chest_press'],
    setup: ['의자 높이: 손잡이(팔꿈치 패드)가 어깨보다 살짝 낮게', '시작 각도: 팔을 벌렸을 때 가슴이 기분 좋게 늘어나는 정도까지만'],
    cues: ['팔꿈치를 살짝 구부린 채 고정', '큰 나무를 껴안듯 반원을 그리며 모으기', '모은 지점에서 1초 가슴 조이기'],
    tips: ['손이 아니라 팔꿈치로 모은다고 생각하면 팔 개입이 줄어요', '어깨가 불편하면 시작 각도를 좁히면 돼요'],
    mistakes: ['너무 넓게 벌려 어깨 앞이 당김', '반동으로 쾅 닫기'],
    tempo: '모으기 1초 · 멈춤 1초 · 벌리기 2초', breathing: '모을 때 내쉬기'
  }),
  E({
    id: 'cable_fly', name: '케이블 플라이', nameEn: 'Cable Fly', category: 'chest', equipment: 'cable', kind: 'isolation',
    primary: [4], secondary: [2], repMin: 12, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.08, ratioF: 0.05, caution: [],
    alts: ['pec_deck'],
    setup: ['도르래를 어깨 높이로, 양쪽 손잡이 연결', '한 발 앞으로 내딛고 상체를 살짝 숙여 고정'],
    cues: ['배꼽 앞으로 반원 그리며 모으기', '팔꿈치 각도는 끝까지 그대로', '허리가 꺾이지 않게 배에 힘'],
    tips: ['가벼운 무게로 가슴이 조이는 느낌에 집중하는 운동이에요'],
    mistakes: ['무게를 올리려고 팔꿈치를 굽혔다 폈다 하며 미는 동작이 됨'],
    tempo: '모으기 1초 · 돌아오기 2초', breathing: '모을 때 내쉬기'
  }),
  E({
    id: 'dumbbell_press', name: '덤벨 벤치 프레스 (11자 그립)', nameEn: 'DB Press', category: 'chest', equipment: 'dumbbell', kind: 'compound',
    primary: [4], secondary: [2, 5], repMin: 8, repMax: 12, sets: 3, stepKg: 2, ratioM: 0.14, ratioF: 0.07, caution: ['shoulder', 'wrist'],
    alts: ['chest_press'],
    setup: ['벤치에 누워 발을 바닥에 단단히', '손바닥이 서로 마주 보게(11자) 잡기 → 어깨·손목이 편해요'],
    cues: ['팔꿈치를 옆구리 쪽 45도로 내리기', '가슴 옆까지 내렸다가 위로 모으며 밀기'],
    tips: ['덤벨 무게 표기는 한 손 무게 기준으로 기록하세요'],
    mistakes: ['덤벨을 너무 깊게 내려 어깨가 늘어짐'],
    tempo: '밀기 1초 · 내리기 2초', breathing: '밀 때 내쉬기'
  }),

  // ───────── 등 ─────────
  E({
    id: 'lat_pulldown', name: '랫 풀다운', nameEn: 'Lat Pulldown', category: 'back', equipment: 'machine', kind: 'compound',
    primary: [12], secondary: [1, 2, 9], repMin: 8, repMax: 12, sets: 3, stepKg: 5, ratioM: 0.45, ratioF: 0.28, caution: [],
    alts: ['assisted_pullup', 'seated_row'],
    setup: ['무릎 패드: 허벅지를 꽉 눌러 몸이 들리지 않게', '일어서서 바를 어깨보다 조금 넓게 잡고 그대로 앉기'],
    cues: ['가슴을 천장 쪽으로 살짝 들기', '"팔꿈치를 옆구리 주머니에 넣는다"는 느낌으로 쇄골까지', '올라갈 때 등이 쭉 늘어나는 걸 느끼며 천천히'],
    tips: ['손은 갈고리처럼 걸기만 하고 꽉 쥐지 않으면 팔보다 등에 들어와요', '바를 목 뒤로 당기지 마세요'],
    mistakes: ['몸을 크게 뒤로 젖히며 반동', '어깨가 귀 쪽으로 올라간 채 당김'],
    tempo: '당기기 1초 · 올리기 2초', breathing: '당길 때 내쉬기'
  }),
  E({
    id: 'seated_row', name: '시티드 케이블 로우', nameEn: 'Seated Cable Row', category: 'back', equipment: 'cable', kind: 'compound',
    primary: [12, 9], secondary: [1, 2], repMin: 8, repMax: 12, sets: 3, stepKg: 5, ratioM: 0.45, ratioF: 0.28, caution: ['back'],
    alts: ['chest_row', 'lat_pulldown'],
    setup: ['발판에 발을 올리고 무릎은 살짝 굽히기', 'V자 손잡이(손바닥 마주 보기)가 손목·어깨에 편해요'],
    cues: ['허리를 세운 채 배꼽 쪽으로 당기기', '날개뼈를 등 가운데로 모으고 1초', '돌아갈 때 어깨가 앞으로 쭉 나가게 늘리기'],
    tips: ['상체는 거의 고정, 팔만 움직이는 느낌이면 등에 정확히 들어가요'],
    mistakes: ['상체를 앞뒤로 크게 흔드는 반동', '허리가 둥글게 말림'],
    warn: '허리가 불편하면 체스트 서포티드 로우로 바꾸세요',
    tempo: '당기기 1초 · 멈춤 1초 · 돌아오기 2초', breathing: '당길 때 내쉬기'
  }),
  E({
    id: 'chest_row', name: '체스트 서포티드 로우', nameEn: 'Chest Supported Row', category: 'back', equipment: 'machine', kind: 'compound',
    primary: [12, 9], secondary: [1, 2], repMin: 8, repMax: 12, sets: 3, stepKg: 5, ratioM: 0.4, ratioF: 0.25, caution: [],
    alts: ['seated_row'],
    setup: ['가슴 패드: 팔을 쭉 뻗었을 때 손잡이가 딱 닿는 위치', '의자 높이: 손잡이가 명치~가슴 아래 높이'],
    cues: ['가슴을 패드에 붙인 채 떼지 않기', '팔꿈치를 뒤로 쭉 빼며 등 조이기'],
    tips: ['허리 부담이 거의 없어서 등 운동 중 가장 안전해요', '세로 손잡이는 등 넓이, 가로 손잡이는 등 위쪽 두께'],
    mistakes: ['가슴을 패드에서 떼고 몸으로 당김'],
    tempo: '당기기 1초 · 멈춤 1초 · 돌아오기 2초', breathing: '당길 때 내쉬기'
  }),
  E({
    id: 'assisted_pullup', name: '어시스트 풀업', nameEn: 'Assisted Pull-up', category: 'back', equipment: 'machine', kind: 'compound',
    primary: [12], secondary: [1, 9], repMin: 6, repMax: 10, sets: 3, stepKg: 5, ratioM: 0.55, ratioF: 0.7, caution: ['shoulder'],
    alts: ['lat_pulldown'],
    setup: ['보조 무게: 숫자가 클수록 쉬워요 (내 체중의 50~60%로 시작)', '무릎(또는 발) 패드에 올라타고 바 잡기'],
    cues: ['어깨를 아래로 내린 상태에서 시작', '가슴이 바로 향하게 올라가기', '내려올 때 2초'],
    tips: ['이 운동만 기록이 반대예요: 보조 무게가 줄어야 실력이 는 거예요'],
    mistakes: ['반동으로 튕겨 올라가기'],
    tempo: '올라가기 1초 · 내려오기 2초', breathing: '올라갈 때 내쉬기'
  }),
  E({
    id: 'back_extension', name: '45도 백 익스텐션', nameEn: 'Back Extension', category: 'back', equipment: 'bodyweight', kind: 'isolation',
    primary: [16, 8], secondary: [11], repMin: 10, repMax: 15, sets: 2, stepKg: 0, ratioM: 0, ratioF: 0, caution: ['back'],
    alts: ['hip_thrust', 'dead_bug'],
    setup: ['패드 높이: 골반뼈가 패드 위 끝에 걸리게 (배가 눌리면 너무 높음)', '발목을 롤러 아래에 고정'],
    cues: ['팔짱 끼고 엉덩이를 축으로 숙이기', '엉덩이를 조이며 몸이 일직선이 될 때까지만'],
    tips: ['쉬워지면 원판을 가슴에 안고 하면 돼요'],
    mistakes: ['일직선 이상으로 허리를 젖힘'],
    tempo: '올라가기 1초 · 내려가기 2초', breathing: '올라갈 때 내쉬기'
  }),

  // ───────── 어깨 ─────────
  E({
    id: 'lateral_raise_machine', name: '레터럴 레이즈 머신', nameEn: 'Lateral Raise Machine', category: 'shoulder', equipment: 'machine', kind: 'isolation',
    primary: [2], secondary: [9], repMin: 12, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.12, ratioF: 0.07, caution: [],
    alts: ['db_lateral'],
    setup: ['의자 높이: 어깨 관절이 기계 회전축과 같은 높이', '패드는 팔꿈치 바로 위 바깥쪽에'],
    cues: ['손에 힘 빼고 팔꿈치로 패드를 옆으로 밀기', '어깨 높이까지만', '목이 따라 올라가지 않게'],
    tips: ['어깨 넓어 보이는 데 가장 효과 좋은 운동이에요. 가볍게 많이!'],
    mistakes: ['무게가 무거워 승모근(목)으로 들기'],
    tempo: '올리기 1초 · 내리기 2초', breathing: '올릴 때 내쉬기'
  }),
  E({
    id: 'db_lateral', name: '덤벨 사이드 레터럴 레이즈', nameEn: 'DB Lateral Raise', category: 'shoulder', equipment: 'dumbbell', kind: 'isolation',
    primary: [2], secondary: [9], repMin: 12, repMax: 15, sets: 3, stepKg: 1, ratioM: 0.05, ratioF: 0.03, caution: [],
    alts: ['lateral_raise_machine'],
    setup: ['양손 2~5kg 가벼운 덤벨', '상체를 10도 정도 앞으로 숙이기'],
    cues: ['팔꿈치를 살짝 굽혀 고정', '"물병을 옆으로 붓는다"는 느낌으로 어깨 높이까지'],
    tips: ['한 손 무게로 기록하세요'],
    mistakes: ['몸을 흔들어 반동으로 올림'],
    tempo: '올리기 1초 · 내리기 2초', breathing: '올릴 때 내쉬기'
  }),
  E({
    id: 'shoulder_press', name: '숄더 프레스', nameEn: 'Shoulder Press', category: 'shoulder', equipment: 'machine', kind: 'compound',
    primary: [2], secondary: [5, 9], repMin: 8, repMax: 12, sets: 3, stepKg: 5, ratioM: 0.3, ratioF: 0.16, caution: ['shoulder'],
    alts: ['lateral_raise_machine'],
    setup: ['의자 높이: 손잡이가 어깨~귀 높이에서 출발', '가능하면 11자(손바닥 마주 보는) 손잡이'],
    cues: ['허리를 등받이에 붙인 채', '팔꿈치가 몸보다 살짝 앞에 오게', '팔을 완전히 잠그기 직전까지'],
    tips: ['어깨 통증 있으면 이 운동 대신 레터럴 레이즈를 자동으로 넣어드려요'],
    mistakes: ['허리를 젖혀 가슴으로 미는 자세'],
    tempo: '밀기 1초 · 내리기 2초', breathing: '밀 때 내쉬기'
  }),
  E({
    id: 'face_pull', name: '케이블 페이스 풀', nameEn: 'Face Pull', category: 'shoulder', equipment: 'cable', kind: 'isolation',
    primary: [2, 9], secondary: [12], repMin: 12, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.15, ratioF: 0.09, caution: [],
    alts: ['reverse_pec_deck'],
    setup: ['도르래를 눈~이마 높이에, 로프 손잡이', '한 걸음 물러서서 몸 고정'],
    cues: ['로프를 양쪽으로 벌리며 귀 옆까지', '팔꿈치는 어깨보다 높게', '마지막에 날개뼈 모으기'],
    tips: ['거북목·말린 어깨 교정에 좋아요. 무게 욕심 금지'],
    mistakes: ['무거워서 몸을 뒤로 젖히며 당김'],
    tempo: '당기기 1초 · 멈춤 1초 · 돌아오기 2초', breathing: '당길 때 내쉬기'
  }),
  E({
    id: 'reverse_pec_deck', name: '리버스 펙덱 (후면 어깨)', nameEn: 'Reverse Pec Deck', category: 'shoulder', equipment: 'machine', kind: 'isolation',
    primary: [2], secondary: [9], repMin: 12, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.18, ratioF: 0.1, caution: [],
    alts: ['face_pull'],
    setup: ['가슴을 패드에 대고 앉기, 손잡이가 어깨 높이', '손잡이를 앞쪽 끝 위치로 조절'],
    cues: ['팔을 거의 편 채 옆으로 벌리기', '목이 솟지 않게 어깨를 내린 채'],
    tips: ['어깨 뒤쪽이 뻐근하면 정확한 거예요'],
    mistakes: ['팔꿈치를 굽혀 등으로 당기는 로우가 됨'],
    tempo: '벌리기 1초 · 돌아오기 2초', breathing: '벌릴 때 내쉬기'
  }),

  // ───────── 하체 ─────────
  E({
    id: 'leg_press', name: '레그 프레스', nameEn: 'Leg Press', category: 'legs', equipment: 'machine', kind: 'compound',
    primary: [10, 8], secondary: [11, 7], repMin: 10, repMax: 15, sets: 3, stepKg: 10, ratioM: 1.0, ratioF: 0.7, caution: ['knee', 'back'],
    alts: ['leg_extension', 'hip_thrust'],
    setup: ['등받이 각도: 내려왔을 때 엉덩이가 등판에서 뜨지 않게', '발: 어깨너비, 발판 가운데~약간 위', '안전 손잡이를 풀고 시작, 끝나면 꼭 다시 잠그기'],
    cues: ['무릎은 발끝과 같은 방향', '무릎이 90도 정도까지만 내리기', '다 펼 때 무릎을 잠그지 않기'],
    tips: ['발을 위쪽에 두면 엉덩이·뒷허벅지, 아래쪽에 두면 앞허벅지 위주예요', '하체는 근육이 커서 증량 칸이 커요 (10kg씩)'],
    mistakes: ['너무 깊게 내려 엉덩이가 말려 올라감 → 허리 부상 원인', '무릎이 안쪽으로 모임'],
    warn: '무릎을 완전히 펴서 잠그면 관절에 큰 부담이 가요',
    tempo: '밀기 1초 · 내리기 2초', breathing: '밀 때 내쉬기'
  }),
  E({
    id: 'leg_extension', name: '레그 익스텐션', nameEn: 'Leg Extension', category: 'legs', equipment: 'machine', kind: 'isolation',
    primary: [10], secondary: [], repMin: 12, repMax: 15, sets: 3, stepKg: 5, ratioM: 0.35, ratioF: 0.22, caution: ['knee'],
    alts: ['leg_press'],
    setup: ['등받이: 무릎 관절이 기계 회전축(빨간 점)과 일직선', '발목 패드: 발목 바로 위 정강이 앞'],
    cues: ['엉덩이를 붙이고 허벅지 앞 힘으로만', '다 폈을 때 1초 멈춤', '2초 동안 천천히 내리기'],
    tips: ['발끝을 몸 쪽으로 당기면 허벅지 앞이 더 강하게 조여요'],
    mistakes: ['다리를 휙 차올리는 반동'],
    warn: '무릎이 아프면 끝까지 펴지 말고 범위를 줄이세요',
    tempo: '펴기 1초 · 멈춤 1초 · 내리기 2초', breathing: '펼 때 내쉬기'
  }),
  E({
    id: 'leg_curl', name: '시티드 레그 컬', nameEn: 'Seated Leg Curl', category: 'legs', equipment: 'machine', kind: 'isolation',
    primary: [11], secondary: [7], repMin: 10, repMax: 15, sets: 3, stepKg: 5, ratioM: 0.3, ratioF: 0.2, caution: [],
    alts: ['hip_thrust'],
    setup: ['등받이: 무릎을 회전축과 맞추기', '허벅지 패드: 무릎 바로 위를 꽉 눌러 고정', '발목 패드: 아킬레스건 위 종아리 아래'],
    cues: ['발뒤꿈치를 엉덩이 쪽으로 강하게', '돌아갈 때 툭 풀지 말고 2초 버티기'],
    tips: ['허리·무릎 부담이 거의 없는 안전한 하체 운동이에요'],
    mistakes: ['엉덩이가 들리며 반동'],
    tempo: '당기기 1초 · 펴기 2초', breathing: '당길 때 내쉬기'
  }),
  E({
    id: 'hip_thrust', name: '힙 쓰러스트 머신', nameEn: 'Hip Thrust', category: 'legs', equipment: 'machine', kind: 'compound',
    primary: [8], secondary: [11], repMin: 10, repMax: 12, sets: 3, stepKg: 5, ratioM: 0.5, ratioF: 0.4, caution: [],
    alts: ['hip_abduction', 'leg_press'],
    setup: ['등받이에 날개뼈 아래를 걸치기', '패드(벨트)는 골반뼈 바로 위', '발: 올라갔을 때 정강이가 수직이 되는 위치'],
    cues: ['턱을 살짝 당기고 시선은 앞', '엉덩이로 밀어 올려 맨 위에서 1초 조이기', '갈비뼈를 내린 채 (허리 꺾지 않기)'],
    tips: ['엉덩이 근육은 몸에서 가장 큰 근육이라 칼로리 소모·체형에 효과가 커요'],
    mistakes: ['허리를 젖혀서 높이 올림'],
    tempo: '올리기 1초 · 멈춤 1초 · 내리기 2초', breathing: '올릴 때 내쉬기'
  }),
  E({
    id: 'hip_abduction', name: '힙 어브덕션', nameEn: 'Hip Abduction', category: 'legs', equipment: 'machine', kind: 'isolation',
    primary: [8], secondary: [], repMin: 12, repMax: 20, sets: 3, stepKg: 5, ratioM: 0.35, ratioF: 0.3, caution: [],
    alts: ['hip_thrust'],
    setup: ['다리를 모은 상태로 레버 맞추고 앉기', '패드는 무릎 바깥쪽'],
    cues: ['천천히 벌리고 버티며 모으기', '상체를 살짝 앞으로 숙이면 엉덩이 위쪽에 더 들어옴'],
    tips: ['골반·무릎 안정에 좋아서 하체 운동 전 워밍업으로도 좋아요'],
    mistakes: ['쾅쾅 닫히는 반동'],
    tempo: '벌리기 1초 · 모으기 2초', breathing: '벌릴 때 내쉬기'
  }),
  E({
    id: 'calf_raise', name: '카프 레이즈', nameEn: 'Calf Raise', category: 'legs', equipment: 'machine', kind: 'isolation',
    primary: [7, 15], secondary: [], repMin: 12, repMax: 20, sets: 3, stepKg: 5, ratioM: 0.5, ratioF: 0.35, caution: [],
    alts: ['leg_press'],
    setup: ['발판 끝에 발 앞꿈치만 올리기', '어깨 패드: 다리 펴고 섰을 때 딱 닿게'],
    cues: ['뒤꿈치를 아래로 충분히 내려 늘리기', '엄지발가락 쪽으로 밀며 최대한 높이', '맨 위에서 1초'],
    tips: ['종아리는 반동 없이 천천히 해야 자라요'],
    mistakes: ['무릎을 굽혔다 폈다 하며 튕기기'],
    tempo: '올리기 1초 · 멈춤 1초 · 내리기 2초', breathing: '올릴 때 내쉬기'
  }),

  // ───────── 팔 ─────────
  E({
    id: 'arm_curl', name: '암 컬 머신 (이두)', nameEn: 'Arm Curl Machine', category: 'arms', equipment: 'machine', kind: 'isolation',
    primary: [1], secondary: [13], repMin: 10, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.18, ratioF: 0.1, caution: ['wrist'],
    alts: ['hammer_curl'],
    setup: ['의자 높이: 겨드랑이가 패드 위 끝에 걸치게', '팔꿈치를 회전축과 맞추기'],
    cues: ['손목은 일자로', '다 펴지 말고 거의 펴진 곳에서 다시 올리기'],
    tips: ['내릴 때 천천히가 이두 성장의 핵심이에요'],
    mistakes: ['어깨를 들썩이며 당김'],
    tempo: '올리기 1초 · 내리기 2초', breathing: '올릴 때 내쉬기'
  }),
  E({
    id: 'hammer_curl', name: '케이블 로프 해머 컬', nameEn: 'Rope Hammer Curl', category: 'arms', equipment: 'cable', kind: 'isolation',
    primary: [1, 13], secondary: [], repMin: 10, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.18, ratioF: 0.1, caution: [],
    alts: ['arm_curl'],
    setup: ['도르래를 맨 아래로, 로프 손잡이', '엄지가 위를 보게 잡기'],
    cues: ['팔꿈치는 옆구리에 붙인 채', '아래팔만 위아래로'],
    tips: ['손목이 안 꺾이는 그립이라 손목 아픈 사람에게 좋아요'],
    mistakes: ['팔꿈치가 앞으로 나오며 어깨로 들기'],
    tempo: '올리기 1초 · 내리기 2초', breathing: '올릴 때 내쉬기'
  }),
  E({
    id: 'pushdown', name: '케이블 푸시다운 (삼두)', nameEn: 'Triceps Pushdown', category: 'arms', equipment: 'cable', kind: 'isolation',
    primary: [5], secondary: [], repMin: 10, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.2, ratioF: 0.12, caution: [],
    alts: ['overhead_tricep'],
    setup: ['도르래를 맨 위로, 로프 또는 바', '팔꿈치를 옆구리에 붙이고 상체 살짝 숙이기'],
    cues: ['팔꿈치는 고정, 아래팔만 펴기', '맨 아래에서 로프를 양옆으로 살짝 벌리기'],
    tips: ['팔 뒤쪽(삼두)이 팔 두께의 2/3예요'],
    mistakes: ['팔꿈치가 앞뒤로 움직이며 몸무게로 누름'],
    tempo: '펴기 1초 · 돌아오기 2초', breathing: '펼 때 내쉬기'
  }),
  E({
    id: 'overhead_tricep', name: '케이블 오버헤드 익스텐션', nameEn: 'Overhead Extension', category: 'arms', equipment: 'cable', kind: 'isolation',
    primary: [5], secondary: [], repMin: 10, repMax: 15, sets: 3, stepKg: 2.5, ratioM: 0.12, ratioF: 0.07, caution: ['shoulder'],
    alts: ['pushdown'],
    setup: ['도르래를 가슴~허리 높이, 로프', '등지고 서서 한 발 앞으로'],
    cues: ['팔꿈치는 귀 옆에 고정', '머리 위로 쭉 펴기'],
    tips: ['삼두의 긴 쪽(장두)을 늘려서 자극해 푸시다운과 같이 하면 좋아요'],
    mistakes: ['허리를 젖히며 밀기'],
    tempo: '펴기 1초 · 돌아오기 2초', breathing: '펼 때 내쉬기'
  }),

  // ───────── 코어 ─────────
  E({
    id: 'crunch_machine', name: '복부 크런치 머신', nameEn: 'Ab Crunch Machine', category: 'core', equipment: 'machine', kind: 'core',
    primary: [6], secondary: [14], repMin: 12, repMax: 20, sets: 2, stepKg: 5, ratioM: 0.3, ratioF: 0.2, caution: ['back'],
    alts: ['dead_bug', 'plank'],
    setup: ['의자 높이: 가슴 패드가 가슴 위쪽에 닿게', '발을 거치대에 걸어 고정'],
    cues: ['배꼽을 들여다보듯 등을 둥글게 말기', '팔로 당기지 않기'],
    tips: ['내려갈 때 숨을 길게 끝까지 내쉬면 복근이 훨씬 강하게 조여요'],
    mistakes: ['엉덩이를 접어 허리로 숙이기'],
    tempo: '말기 1초 · 돌아오기 2초', breathing: '말 때 길게 내쉬기'
  }),
  E({
    id: 'plank', name: '플랭크', nameEn: 'Plank', category: 'core', equipment: 'bodyweight', kind: 'core', timeUnit: 'sec',
    primary: [6], secondary: [14, 2], repMin: 30, repMax: 60, sets: 2, stepKg: 0, ratioM: 0, ratioF: 0, caution: [],
    alts: ['dead_bug'],
    setup: ['팔꿈치를 어깨 바로 아래, 아래팔을 매트에'],
    cues: ['머리~발뒤꿈치 일직선', '엉덩이를 살짝 조이고 배꼽을 등 쪽으로'],
    tips: ['허리가 아프면 무릎을 대고 해도 효과 충분해요'],
    mistakes: ['엉덩이가 처지거나 하늘로 솟음'],
    tempo: '자세 유지', breathing: '숨 참지 말고 천천히'
  }),
  E({
    id: 'dead_bug', name: '데드버그', nameEn: 'Dead Bug', category: 'core', equipment: 'bodyweight', kind: 'core',
    primary: [6], secondary: [14], repMin: 8, repMax: 12, sets: 2, stepKg: 0, ratioM: 0, ratioF: 0, caution: [],
    alts: ['plank'],
    setup: ['매트에 누워 팔은 천장, 무릎은 90도로 들기', '허리 아래 빈 공간을 바닥에 꾹 붙이기'],
    cues: ['반대쪽 팔·다리를 동시에 천천히 뻗기', '허리가 뜨기 직전까지만'],
    tips: ['허리 통증 있는 사람에게 가장 안전한 코어 운동이에요 (양쪽 1회 = 1회)'],
    mistakes: ['빨리 하느라 허리가 바닥에서 뜸'],
    tempo: '뻗기 3초 · 돌아오기', breathing: '뻗을 때 길게 내쉬기'
  }),

  // ───────── 유산소 ─────────
  E({
    id: 'incline_walk', name: '경사 걷기 (트레드밀)', nameEn: 'Incline Walk', category: 'cardio', equipment: 'cardio', kind: 'cardio', timeUnit: 'min',
    primary: [10, 7], secondary: [8, 11], repMin: 10, repMax: 30, sets: 1, stepKg: 0, ratioM: 0, ratioF: 0, caution: [],
    alts: ['bike'],
    setup: ['경사(INCLINE) 6~10%, 속도 4.5~5.5km/h'],
    cues: ['손잡이는 균형만 잡을 정도로 가볍게', '대화가 가능한 숨 가쁨 유지'],
    tips: ['근력 운동 뒤에 하면 지방 연소 효율이 좋아요', '무릎이 아프면 자전거로'],
    mistakes: ['손잡이에 매달려 걷기 → 효과 절반'],
    tempo: '일정한 속도', breathing: '코로 들이쉬고 입으로 내쉬기'
  }),
  E({
    id: 'bike', name: '실내 자전거', nameEn: 'Stationary Bike', category: 'cardio', equipment: 'cardio', kind: 'cardio', timeUnit: 'min',
    primary: [10], secondary: [7, 11], repMin: 10, repMax: 30, sets: 1, stepKg: 0, ratioM: 0, ratioF: 0, caution: [],
    alts: ['incline_walk'],
    setup: ['안장 높이: 페달이 가장 아래일 때 무릎이 살짝만 굽게'],
    cues: ['60~80 RPM으로 일정하게', '허리 펴고 상체 힘 빼기'],
    tips: ['무릎·허리 부담이 가장 적은 유산소예요'],
    mistakes: ['안장이 너무 낮아 무릎이 많이 굽음'],
    tempo: '일정한 속도', breathing: '편하게'
  })
];

export const BY_ID: Record<string, Exercise> = Object.fromEntries(EXERCISES.map(e => [e.id, e]));

export const CATEGORY_NAMES: Record<string, string> = {
  chest: '가슴', back: '등', shoulder: '어깨', legs: '하체', arms: '팔', core: '코어', cardio: '유산소'
};
export const EQUIP_NAMES: Record<string, string> = {
  machine: '머신', cable: '케이블', dumbbell: '덤벨', bodyweight: '맨몸', cardio: '유산소'
};
export const PAIN_NAMES: Record<string, string> = { shoulder: '어깨', knee: '무릎', back: '허리', wrist: '손목' };

/** 앞모습에서 보이는 근육 / 뒷모습에서 보이는 근육 */
export const FRONT_MUSCLES = [1, 2, 3, 4, 6, 10, 13, 14];
export const BACK_MUSCLES = [2, 5, 7, 8, 9, 11, 12, 15, 16];
