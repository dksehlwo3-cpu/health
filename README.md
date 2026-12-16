# 상기s 헬스 3.0

헬스장에서 **앱이 정해주는 대로만 따라 하면** 무게·횟수가 자동으로 올라가는 개인용 운동 앱.

## 주요 기능
- 오늘 루틴 · 시간 자동 추천 (주 2~6일 프로그램, 부위마다 주 2회)
- 자동 증량: 적힌 대로 다 하면 +1회 → 상한 도달 시 무게 +1칸. 낮춰서 하면 그 값이 다음 처방
- 기구별 kg / lb / 칸(핀 번호), 한 칸 눈금, 큰 숫자패드, 1세트 무게 바꾸면 아래 세트도 같이
- 휴식 타이머 자동 시작 · 운동별 자동 학습 · 이어폰으로 소리+음성 · 화면 꺼져도 동작 (안드로이드 포그라운드 서비스)
- 실제 근육 그림(빨강=주동근, 주황=보조근) + 기구 세팅 · 동작 포인트 · 꿀팁 · 주의점 (30종)
- 기록: 캘린더, 부위별 주간 세트, 운동별 근력 성장 그래프
- 몸: 체중 7일 평균, 인바디 숫자, 신체치수 6곳 → 체지방 관리 모드 / 집중 부위 제안
- 아픈 곳 · 헬스장에 없는 기구 자동 대체, 매일 알림, 백업

## 빌드 (GitHub Actions)
1. 이 폴더 전체를 GitHub 저장소에 올리기 (node_modules 제외)
2. Actions 탭 → `Build APK` 실행 (push하면 자동)
3. 완료되면 Artifacts의 `sanggi-health-apk` 다운로드 → 폰에 설치
- 개인용 고정 서명 키(`android/app/sanggi-personal.jks`)라 다음 버전은 지우지 않고 덮어 설치돼요
- 패키지명이 `com.sanggi.health`라 예전 앱(`com.sanggi.shealth`)과 따로 설치돼요. 예전 앱은 지워도 돼요

## 개발
```
npm install
npm run dev      # 브라우저 미리보기
npm test         # 로직 테스트 (16개)
npm run build && npx cap sync android
```

## 구조
- `src/domain` 로직: catalog(운동 30종) · program(주간 프로그램) · engine(처방·증량·단위) · insights(신체 → 제안) · store(상태·저장)
- `src/ui` 화면 (React)
- `src/native` 저장소 · 휴식 타이머 연결
- `android/app/src/main/java/com/sanggi/health` 안드로이드 휴식 타이머 서비스 · 이어폰 알림음/음성

근육 그림: wger 프로젝트 (CC BY-SA 3.0) · 글꼴: Pretendard (SIL OFL)
