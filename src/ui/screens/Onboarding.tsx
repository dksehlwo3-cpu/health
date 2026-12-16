import { useState } from 'react';
import { PAIN_NAMES } from '../../domain/catalog';
import { programFor } from '../../domain/program';
import { defaultProfile, saveProfile } from '../../domain/store';
import type { Goal, Pain, Profile } from '../../domain/types';
import { NumPad } from '../components/NumPad';

const GOALS: { k: Goal; t: string; d: string }[] = [
  { k: 'muscle', t: '근육 키우기', d: '8~12회 · 몸이 커지고 탄탄하게' },
  { k: 'fatloss', t: '살 빼면서 근육 지키기', d: '12~15회 · 휴식 짧게 · 마무리 유산소' },
  { k: 'strength', t: '힘 세지기', d: '큰 운동 6~10회 · 휴식 길게' }
];

export function Onboarding() {
  const [p, setP] = useState<Profile>(defaultProfile());
  const [step, setStep] = useState(0);
  const [pad, setPad] = useState<null | 'age' | 'height' | 'weight'>(null);
  const up = (patch: Partial<Profile>) => setP(x => ({ ...x, ...patch }));
  const last = 3;
  const next = () => (step < last ? setStep(step + 1) : saveProfile(p));

  return (
    <div className="page no-nav" style={{ display: 'flex', flexDirection: 'column' }}>
      <div className="progress-dots">{[0, 1, 2, 3].map(i => <i key={i} className={i <= step ? 'on' : ''} />)}</div>
      <div style={{ flex: 1 }}>
        {step === 0 && <>
          <div className="h1 mt24">반가워요!<br />몸 정보부터 알려주세요</div>
          <div className="sub mt8">처음 무게를 정하는 데만 써요. 대충 넣어도 첫날 바로 맞춰져요.</div>
          <div className="seg mt24">
            <button className={p.gender === 'male' ? 'on' : ''} onClick={() => up({ gender: 'male' })}>남성</button>
            <button className={p.gender === 'female' ? 'on' : ''} onClick={() => up({ gender: 'female' })}>여성</button>
          </div>
          <div className="col mt12">
            <button className="field" onClick={() => setPad('age')}><span className="k">나이</span><span className="v num">{p.age}세</span></button>
            <button className="field" onClick={() => setPad('height')}><span className="k">키</span><span className="v num">{p.height}cm</span></button>
            <button className="field" onClick={() => setPad('weight')}><span className="k">몸무게</span><span className="v num">{p.weight}kg</span></button>
          </div>
        </>}
        {step === 1 && <>
          <div className="h1 mt24">목표가 뭐예요?</div>
          <div className="col mt24">
            {GOALS.map(g => (
              <button key={g.k} className={'ob-opt' + (p.goal === g.k ? ' on' : '')} onClick={() => up({ goal: g.k })}>
                <div><div className="t">{g.t}</div><div className="d">{g.d}</div></div>
              </button>
            ))}
          </div>
        </>}
        {step === 2 && <>
          <div className="h1 mt24">일주일에 며칠<br />갈 수 있어요?</div>
          <div className="sub mt8">부위마다 주 2번 운동되게 루틴을 짜드려요. 나중에 바꿀 수 있어요.</div>
          <div className="chips mt24">
            {[2, 3, 4, 5, 6].map(d => <button key={d} className={'chip' + (p.days === d ? ' on' : '')} style={{ height: 48, padding: '0 20px', fontSize: 16 }} onClick={() => up({ days: d })}>주 {d}일</button>)}
          </div>
          <div className="card mt18">
            <div className="h3">{programFor(p.days).name}</div>
            <div className="sub mt4">{programFor(p.days).desc}</div>
          </div>
        </>}
        {step === 3 && <>
          <div className="h1 mt24">조심해야 할 곳이<br />있나요?</div>
          <div className="sub mt8">고르면 그 부위에 부담 가는 기구는 빼고 안전한 걸로 바꿔드려요.</div>
          <div className="chips mt24">
            {(Object.keys(PAIN_NAMES) as Pain[]).map(k => (
              <button key={k} className={'chip' + (p.pains.includes(k) ? ' on' : '')} style={{ height: 46, padding: '0 18px', fontSize: 15 }}
                onClick={() => up({ pains: p.pains.includes(k) ? p.pains.filter(x => x !== k) : [...p.pains, k] })}>{PAIN_NAMES[k]}</button>
            ))}
          </div>
          <button className={'ob-opt mt18' + (p.heartCare ? ' on' : '')} onClick={() => up({ heartCare: !p.heartCare })}>
            <div><div className="t">심장 · 혈압 주의</div><div className="d">휴식을 조금 길게, 숨 참지 않기 안내</div></div>
          </button>
        </>}
      </div>
      <div className="col mt24">
        <button className="btn pri" onClick={next}>{step < last ? '다음' : '내 루틴 만들기'}</button>
        {step > 0 && <button className="btn ghost" onClick={() => setStep(step - 1)}>이전</button>}
      </div>
      {pad && <NumPad title={{ age: '나이', height: '키', weight: '몸무게' }[pad]} unit={{ age: '세', height: 'cm', weight: 'kg' }[pad]}
        initial={p[pad]} decimal={pad === 'weight'} onClose={() => setPad(null)} onDone={v => { if (v > 0) up({ [pad]: v } as Partial<Profile>); setPad(null); }} />}
    </div>
  );
}
