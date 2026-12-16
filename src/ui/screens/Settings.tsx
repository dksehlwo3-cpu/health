import { useState, type ReactNode } from 'react';
import { CATEGORY_NAMES, EXERCISES, PAIN_NAMES } from '../../domain/catalog';
import { programFor } from '../../domain/program';
import { exportData, importData, resetAll, toast, toggleExcluded, updateProfile, useStore } from '../../domain/store';
import type { AlertMode, Focus, Goal, Pain, Unit } from '../../domain/types';
import { RestTimer } from '../../native/restTimer';
import { NumPad } from '../components/NumPad';
import { Sheet, Toggle } from '../components/Sheet';

function Group({ title, children }: { title: string; children: ReactNode }) {
  return <div style={{ marginTop: 22 }}><div className="g-title">{title}</div><div className="card" style={{ padding: '4px 16px' }}>{children}</div></div>;
}
function Item({ label, desc, right, onClick }: { label: string; desc?: string; right?: ReactNode; onClick?: () => void }) {
  const C = onClick ? 'button' : 'div';
  return (
    <C className="list-item" style={{ width: '100%', textAlign: 'left' }} onClick={onClick}>
      <div className="grow"><div style={{ fontWeight: 650 }}>{label}</div>{desc && <div className="cap mt4">{desc}</div>}</div>
      {right}
    </C>
  );
}

const FOCUS_NAMES: Record<Focus, string> = { chest: '가슴', back: '등', shoulder: '어깨', arms: '팔', legs: '하체·엉덩이' };

export function Settings() {
  const p = useStore(s => s.profile);
  const excluded = useStore(s => s.excluded);
  const [pad, setPad] = useState<null | 'age' | 'height' | 'weight' | 'hour'>(null);
  const [sheet, setSheet] = useState<null | 'equip' | 'backup' | 'reset' | 'about'>(null);
  const [importTxt, setImportTxt] = useState('');

  return (
    <div className="page">
      <div className="h1">설정</div>

      <Group title="내 몸">
        <div className="seg mt8" style={{ marginBottom: 6 }}>
          <button className={p.gender === 'male' ? 'on' : ''} onClick={() => updateProfile({ gender: 'male' })}>남성</button>
          <button className={p.gender === 'female' ? 'on' : ''} onClick={() => updateProfile({ gender: 'female' })}>여성</button>
        </div>
        <Item label="나이" right={<span className="num" style={{ fontWeight: 750 }}>{p.age}세</span>} onClick={() => setPad('age')} />
        <Item label="키" right={<span className="num" style={{ fontWeight: 750 }}>{p.height}cm</span>} onClick={() => setPad('height')} />
        <Item label="몸무게" desc="몸 탭에서 기록하면 자동으로 바뀌어요" right={<span className="num" style={{ fontWeight: 750 }}>{p.weight}kg</span>} onClick={() => setPad('weight')} />
      </Group>

      <Group title="루틴">
        <div style={{ padding: '12px 0' }}>
          <div style={{ fontWeight: 650 }}>목표</div>
          <div className="chips mt8">
            {([['muscle', '근육 키우기'], ['fatloss', '살 빼기'], ['strength', '힘']] as [Goal, string][]).map(([k, t]) =>
              <button key={k} className={'chip' + (p.goal === k ? ' on' : '')} onClick={() => updateProfile({ goal: k })}>{t}</button>)}
          </div>
        </div>
        <div style={{ padding: '12px 0', borderTop: '1px solid var(--line)' }}>
          <div style={{ fontWeight: 650 }}>주 며칠</div>
          <div className="chips mt8">{[2, 3, 4, 5, 6].map(n => <button key={n} className={'chip' + (p.days === n ? ' on' : '')} onClick={() => updateProfile({ days: n })}>{n}일</button>)}</div>
          <div className="cap mt8">{programFor(p.days).name} · {programFor(p.days).desc}</div>
        </div>
        <div style={{ padding: '12px 0', borderTop: '1px solid var(--line)' }}>
          <div style={{ fontWeight: 650 }}>집중해서 키울 부위</div>
          <div className="cap mt4">고르면 그 부위 운동이 앞으로 오고 세트가 1개씩 늘어요</div>
          <div className="chips mt8">{(Object.keys(FOCUS_NAMES) as Focus[]).map(f =>
            <button key={f} className={'chip' + (p.focus.includes(f) ? ' on' : '')} onClick={() => updateProfile({ focus: p.focus.includes(f) ? p.focus.filter(x => x !== f) : [...p.focus, f] })}>{FOCUS_NAMES[f]}</button>)}</div>
        </div>
        <Item label="체지방 관리 모드" desc="유산소 +10분, 휴식 조금 짧게. 뱃살은 전체 지방을 태워야 빠져요" right={<Toggle on={p.fatMode} onChange={v => updateProfile({ fatMode: v })} />} />
        <div style={{ padding: '12px 0', borderTop: '1px solid var(--line)' }}>
          <div style={{ fontWeight: 650 }}>조심할 곳</div>
          <div className="chips mt8">{(Object.keys(PAIN_NAMES) as Pain[]).map(k =>
            <button key={k} className={'chip' + (p.pains.includes(k) ? ' on' : '')} onClick={() => updateProfile({ pains: p.pains.includes(k) ? p.pains.filter(x => x !== k) : [...p.pains, k] })}>{PAIN_NAMES[k]}</button>)}</div>
        </div>
        <Item label="심장 · 혈압 주의" desc="휴식 +15초" right={<Toggle on={p.heartCare} onChange={v => updateProfile({ heartCare: v })} />} />
        <Item label="첫 두 종목 워밍업 세트" right={<Toggle on={p.warmup} onChange={v => updateProfile({ warmup: v })} />} />
        <Item label="헬스장에 없는 기구" desc={excluded.length ? `${excluded.length}개 제외 중` : '없는 기구를 빼면 다른 기구로 짜드려요'} onClick={() => setSheet('equip')} right={<span className="cap">›</span>} />
      </Group>

      <Group title="무게 · 휴식">
        <div style={{ padding: '12px 0' }}>
          <div style={{ fontWeight: 650 }}>기본 무게 단위</div>
          <div className="cap mt4">기구마다 운동 화면에서 따로 바꿀 수 있어요</div>
          <div className="chips mt8">{([['kg', 'kg'], ['lb', 'lb (파운드)'], ['stack', '칸 (핀 번호)']] as [Unit, string][]).map(([k, t]) =>
            <button key={k} className={'chip' + (p.defaultUnit === k ? ' on' : '')} onClick={() => updateProfile({ defaultUnit: k })}>{t}</button>)}</div>
        </div>
        <Item label="휴식 시간 자동 학습" desc="실제로 쉰 시간을 보고 운동마다 알아서 맞춰요" right={<Toggle on={p.learnRest} onChange={v => updateProfile({ learnRest: v })} />} />
        <div style={{ padding: '12px 0', borderTop: '1px solid var(--line)' }}>
          <div style={{ fontWeight: 650 }}>휴식 끝 알림</div>
          <div className="chips mt8">{([['voice', '소리 + 음성'], ['sound', '소리만'], ['vibrate', '진동만']] as [AlertMode, string][]).map(([k, t]) =>
            <button key={k} className={'chip' + (p.alertMode === k ? ' on' : '')} onClick={() => updateProfile({ alertMode: k })}>{t}</button>)}</div>
          <div className="row mt12">
            <span className="cap" style={{ width: 54 }}>음량 {Math.round(p.alertVolume * 100)}%</span>
            <input type="range" min={20} max={100} value={Math.round(p.alertVolume * 100)} className="grow" style={{ accentColor: 'var(--acc)' }}
              onChange={e => updateProfile({ alertVolume: Number(e.target.value) / 100 })} />
          </div>
          <button className="btn sec sm mt8" onClick={() => RestTimer.test(p.alertMode, p.alertVolume)}>🎧 이어폰 끼고 테스트</button>
        </div>
        <Item label="끝나기 3초 전 틱 소리" right={<Toggle on={p.preBeep} onChange={v => updateProfile({ preBeep: v })} />} />
        <Item label="운동 중 화면 켜두기" right={<Toggle on={p.keepAwake} onChange={v => updateProfile({ keepAwake: v })} />} />
      </Group>

      <Group title="알림">
        <Item label="매일 운동 알림" desc={p.reminder.on ? `매일 ${p.reminder.hour}시 ${String(p.reminder.minute).padStart(2, '0')}분` : '꺼짐'}
          right={<Toggle on={p.reminder.on} onChange={v => updateProfile({ reminder: { ...p.reminder, on: v } })} />} />
        {p.reminder.on && <Item label="알림 시간 바꾸기" onClick={() => setPad('hour')} right={<span className="num" style={{ fontWeight: 750 }}>{p.reminder.hour}:{String(p.reminder.minute).padStart(2, '0')}</span>} />}
      </Group>

      <Group title="데이터">
        <Item label="백업 / 옮기기" desc="휴대폰 바꿀 때 기록 그대로 옮기기" onClick={() => setSheet('backup')} right={<span className="cap">›</span>} />
        <Item label="모든 기록 초기화" onClick={() => setSheet('reset')} right={<span className="cap">›</span>} />
        <Item label="앱 정보" onClick={() => setSheet('about')} right={<span className="cap">›</span>} />
      </Group>

      {pad && pad !== 'hour' && <NumPad title={{ age: '나이', height: '키', weight: '몸무게' }[pad]} unit={{ age: '세', height: 'cm', weight: 'kg' }[pad]}
        initial={p[pad]} decimal={pad === 'weight'} onClose={() => setPad(null)} onDone={v => { if (v > 0) updateProfile({ [pad]: v }); setPad(null); }} />}
      {pad === 'hour' && <NumPad title="알림 시각 (예: 1930 = 19시 30분)" unit="" initial={p.reminder.hour * 100 + p.reminder.minute} decimal={false}
        quick={[700, 1200, 1830, 1930, 2100]} onClose={() => setPad(null)}
        onDone={v => { const h = Math.min(23, Math.floor(v / 100)), mi = Math.min(59, Math.round(v % 100)); updateProfile({ reminder: { on: true, hour: h, minute: mi } }); setPad(null); }} />}

      {sheet === 'equip' && (
        <Sheet onClose={() => setSheet(null)}>
          <div className="h2">헬스장에 없는 기구</div>
          <div className="sub mt4">꺼두면 루틴에서 빠지고 비슷한 다른 기구로 바뀌어요.</div>
          {Object.entries(CATEGORY_NAMES).map(([c, name]) => (
            <div key={c} className="mt12">
              <div className="g-title">{name}</div>
              {EXERCISES.filter(e => e.category === c).map(e => (
                <div key={e.id} className="list-item"><span className="grow">{e.name}</span><Toggle on={!excluded.includes(e.id)} onChange={() => toggleExcluded(e.id)} /></div>
              ))}
            </div>
          ))}
        </Sheet>
      )}
      {sheet === 'backup' && (
        <Sheet onClose={() => setSheet(null)}>
          <div className="h2">백업 / 옮기기</div>
          <div className="sub mt4">1) 복사해서 카톡 '나에게 보내기' 등에 저장 → 2) 새 폰에서 붙여넣기</div>
          <button className="btn pri mt18" onClick={async () => { try { await navigator.clipboard.writeText(exportData()); toast('백업 내용을 복사했어요'); } catch { toast('복사에 실패했어요'); } }}>백업 복사하기</button>
          <textarea value={importTxt} onChange={e => setImportTxt(e.target.value)} placeholder="여기에 백업 내용을 붙여넣기"
            style={{ width: '100%', height: 90, marginTop: 14, background: 'var(--s2)', border: 0, borderRadius: 12, padding: 12, color: 'var(--tx)', userSelect: 'text' }} />
          <button className="btn sec mt8" disabled={!importTxt} onClick={() => { if (importData(importTxt)) { toast('기록을 불러왔어요'); setSheet(null); } else toast('백업 형식이 맞지 않아요'); }}>붙여넣은 백업 불러오기</button>
        </Sheet>
      )}
      {sheet === 'reset' && (
        <Sheet onClose={() => setSheet(null)}>
          <div className="h2">모든 기록을 지울까요?</div>
          <div className="sub mt8">운동 기록, 몸 기록, 설정이 모두 사라지고 처음 화면으로 돌아가요. 되돌릴 수 없어요.</div>
          <button className="btn danger mt18" onClick={() => { resetAll(); setSheet(null); }}>전부 지우기</button>
          <button className="btn ghost mt8" onClick={() => setSheet(null)}>취소</button>
        </Sheet>
      )}
      {sheet === 'about' && (
        <Sheet onClose={() => setSheet(null)}>
          <div className="h2">상기s 헬스 3.0</div>
          <div className="sub mt8" style={{ lineHeight: 1.7 }}>
            근육 그림: wger 프로젝트 (CC BY-SA 3.0)<br />글꼴: Pretendard (SIL OFL)<br />
            운동 정보는 일반적인 안내예요. 통증이 계속되면 운동을 멈추고 전문가와 상담하세요.
          </div>
        </Sheet>
      )}
    </div>
  );
}
