import { useEffect, useState, type ReactNode } from 'react';
import { CATEGORY_NAMES, EXERCISES, PAIN_NAMES } from '../../domain/catalog';
import { programFor } from '../../domain/program';
import { exportData, importData, resetAll, setCheat, setRestFixed, toast, toggleExcluded, updateProfile, useStore } from '../../domain/store';
import type { Activity, AlertMode, AlertRoute, Focus, Goal, Pain, Profile, Unit } from '../../domain/types';
import { RestTimer, type AlarmHealth, type Voice } from '../../native/restTimer';
import { Calendar, isNative } from '../../native/device';
import { ACTIVITY } from '../../domain/body';
import { fmtClock } from '../../domain/engine';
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
  const [sheet, setSheet] = useState<null | 'equip' | 'backup' | 'reset' | 'about' | 'voice' | 'check' | 'calendar'>(null);
  const vo = { mode: p.alertMode, volume: p.alertVolume, route: p.alertRoute, voice: p.voice.name, rate: p.voice.rate, pitch: p.voice.pitch };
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
        <div style={{ padding: '12px 0', borderTop: '1px solid var(--line)' }}>
          <div style={{ fontWeight: 650 }}>운동 말고 평소 활동량</div>
          <div className="cap mt4">하루 소모 칼로리 계산에 써요</div>
          <div className="chips mt8">{(Object.keys(ACTIVITY) as Activity[]).map(k =>
            <button key={k} className={'chip' + (p.activity === k ? ' on' : '')} onClick={() => updateProfile({ activity: k })}>{ACTIVITY[k].name}</button>)}</div>
          <div className="cap mt8">{ACTIVITY[p.activity].desc}</div>
        </div>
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
        <div style={{ padding: '12px 0' , borderTop: '1px solid var(--line)' }}>
          <div className="row between"><div style={{ fontWeight: 650 }}>휴식 시간 하나로 고정</div><Toggle on={p.restFixed > 0} onChange={v => setRestFixed(v ? 60 : 0)} /></div>
          <div className="cap mt4">{p.restFixed > 0 ? '모든 운동이 같은 휴식 시간이에요' : '끄면 운동마다 자동 (큰 운동 길게, 작은 운동 짧게)'}</div>
          {p.restFixed > 0 && <div className="chips mt8">{[30, 45, 60, 75, 90, 120].map(v =>
            <button key={v} className={'chip' + (p.restFixed === v ? ' on' : '')} onClick={() => setRestFixed(v)}>{fmtClock(v)}</button>)}</div>}
        </div>
        {!p.restFixed && <Item label="휴식 시간 자동 학습" desc="실제로 쉰 시간을 보고 운동마다 알아서 맞춰요" right={<Toggle on={p.learnRest} onChange={v => updateProfile({ learnRest: v })} />} />}
        <div style={{ padding: '12px 0', borderTop: '1px solid var(--line)' }}>
          <div style={{ fontWeight: 650 }}>휴식 끝 알림</div>
          <div className="chips mt8">{([['voice', '소리 + 음성'], ['sound', '소리만'], ['vibrate', '진동만']] as [AlertMode, string][]).map(([k, t]) =>
            <button key={k} className={'chip' + (p.alertMode === k ? ' on' : '')} onClick={() => updateProfile({ alertMode: k })}>{t}</button>)}</div>
          <div className="row mt12">
            <span className="cap" style={{ width: 54 }}>음량 {Math.round(p.alertVolume * 100)}%</span>
            <input type="range" min={20} max={100} value={Math.round(p.alertVolume * 100)} className="grow" style={{ accentColor: 'var(--acc)' }}
              onChange={e => updateProfile({ alertVolume: Number(e.target.value) / 100 })} />
          </div>
          <div style={{ fontWeight: 650, marginTop: 14 }}>소리 나가는 곳</div>
          <div className="chips mt8">{([['media', '이어폰 (미디어 음량)'], ['alarm', '확실하게 (알람 음량)']] as [AlertRoute, string][]).map(([k, t]) =>
            <button key={k} className={'chip' + (p.alertRoute === k ? ' on' : '')} onClick={() => updateProfile({ alertRoute: k })}>{t}</button>)}</div>
          <div className="cap mt8">{p.alertRoute === 'media' ? '유튜브·음악 소리가 잠깐 작아지고 이어폰으로 알려줘요' : '알람 음량으로 울려요. 이어폰과 폰 스피커 둘 다에서 날 수 있어요'}</div>
          <div className="row gap6 mt12">
            <button className="btn sec sm grow" onClick={() => RestTimer.test(vo)}>🎧 지금 들어보기</button>
            <button className="btn sec sm grow" onClick={() => setSheet('check')}>🔧 알람 점검</button>
          </div>
        </div>
        {p.alertMode === 'voice' && <Item label="목소리 · 말 빠르기" desc={`${p.voice.name ? voiceLabel(p.voice.name) : '기본 목소리'} · 빠르기 ${Math.round(p.voice.rate * 100)}%`} onClick={() => setSheet('voice')} right={<span className="cap">›</span>} />}
        <Item label="끝나기 3초 전 틱 소리" right={<Toggle on={p.preBeep} onChange={v => updateProfile({ preBeep: v })} />} />
        <Item label="운동 중 화면 켜두기" right={<Toggle on={p.keepAwake} onChange={v => updateProfile({ keepAwake: v })} />} />
      </Group>

      <Group title="알림">
        <Item label="매일 운동 알림" desc={p.reminder.on ? `매일 ${p.reminder.hour}시 ${String(p.reminder.minute).padStart(2, '0')}분` : '꺼짐'}
          right={<Toggle on={p.reminder.on} onChange={v => updateProfile({ reminder: { ...p.reminder, on: v } })} />} />
        {p.reminder.on && <Item label="알림 시간 바꾸기" onClick={() => setPad('hour')} right={<span className="num" style={{ fontWeight: 750 }}>{p.reminder.hour}:{String(p.reminder.minute).padStart(2, '0')}</span>} />}
      </Group>

      <Group title="보상">
        <Item label="🍗 치팅데이" desc={`운동 ${p.cheat.every}번 출석하면 이번 주~다음 주 중 랜덤한 날 + 랜덤 메뉴`} right={<Toggle on={p.cheat.on} onChange={v => setCheat({ on: v })} />} />
        {p.cheat.on && <>
          <div style={{ padding: '12px 0', borderTop: '1px solid var(--line)' }}>
            <div style={{ fontWeight: 650 }}>몇 번 출석마다</div>
            <div className="chips mt8">{[3, 4, 5, 6, 7, 10].map(n => <button key={n} className={'chip' + (p.cheat.every === n ? ' on' : '')} onClick={() => setCheat({ every: n })}>{n}번</button>)}</div>
          </div>
          <Item label="캘린더에 자동으로 넣기" desc={p.cheat.calendarId ? `${p.cheat.calendarName}` : '삼성 캘린더 등 폰 캘린더를 고르세요'} onClick={() => setSheet('calendar')} right={<span className="cap">›</span>} />
        </>}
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

      {sheet === 'voice' && <VoiceSheet p={p} onClose={() => setSheet(null)} />}
      {sheet === 'check' && <CheckSheet vo={vo} onClose={() => setSheet(null)} />}
      {sheet === 'calendar' && <CalendarSheet p={p} onClose={() => setSheet(null)} />}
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
          <div className="h2">상기s 헬스 3.1</div>
          <div className="sub mt8" style={{ lineHeight: 1.7 }}>
            근육 그림: wger 프로젝트 (CC BY-SA 3.0)<br />글꼴: Pretendard (SIL OFL)<br />
            운동 정보는 일반적인 안내예요. 통증이 계속되면 운동을 멈추고 전문가와 상담하세요.
          </div>
        </Sheet>
      )}
    </div>
  );
}

/** 구글 음성 이름 → 보기 좋은 이름 */
function voiceLabel(name: string) {
  const m = name.match(/ko-kr-x-(\w{3})-(local|network)/i);
  const g: Record<string, string> = { ism: '여성 A', kob: '여성 B', koc: '남성 A', kod: '남성 B' };
  if (m) return `${g[m[1].toLowerCase()] ?? m[1]}${m[2] === 'network' ? ' (인터넷)' : ''}`;
  return name.replace(/^ko[-_]KR[-_]?/i, '').replace(/[-_]/g, ' ') || name;
}

function VoiceSheet({ p, onClose }: { p: Profile; onClose: () => void }) {
  const [list, setList] = useState<Voice[] | null>(null);
  const [engine, setEngine] = useState('');
  useEffect(() => { RestTimer.voices().then(r => { setList(r.voices.sort((a, b) => Number(a.network) - Number(b.network) || a.name.localeCompare(b.name))); setEngine(r.engine); }); }, []);
  const base = { mode: 'voice' as AlertMode, volume: p.alertVolume, route: p.alertRoute, rate: p.voice.rate, pitch: p.voice.pitch };
  const setV = (patch: Partial<Profile['voice']>) => updateProfile({ voice: { ...p.voice, ...patch } });
  return (
    <Sheet onClose={onClose}>
      <div className="h2">목소리 · 말 빠르기</div>
      <div className="sub mt4">▶를 눌러 들어보고 마음에 드는 목소리를 고르세요.</div>
      <div className="mt12">
        <div className="row"><span className="cap" style={{ width: 88 }}>빠르기 {Math.round(p.voice.rate * 100)}%</span>
          <input type="range" min={60} max={120} step={5} value={Math.round(p.voice.rate * 100)} className="grow" style={{ accentColor: 'var(--acc)' }} onChange={e => setV({ rate: Number(e.target.value) / 100 })} /></div>
        <div className="row mt8"><span className="cap" style={{ width: 88 }}>톤 {Math.round(p.voice.pitch * 100)}%</span>
          <input type="range" min={80} max={130} step={5} value={Math.round(p.voice.pitch * 100)} className="grow" style={{ accentColor: 'var(--acc)' }} onChange={e => setV({ pitch: Number(e.target.value) / 100 })} /></div>
        <div className="cap mt4">또박또박 들리려면 80~90%를 추천해요. 톤을 조금 올리면 더 밝은 목소리가 돼요.</div>
      </div>
      <div className="mt12">
        {[{ name: '', network: false, quality: 0 }, ...(list ?? [])].map(v => (
          <div key={v.name || 'default'} className="list-item">
            <button className="grow" style={{ textAlign: 'left' }} onClick={() => setV({ name: v.name })}>
              <div style={{ fontWeight: p.voice.name === v.name ? 800 : 600, color: p.voice.name === v.name ? 'var(--acc)' : undefined }}>{v.name ? voiceLabel(v.name) : '기본 목소리'}{p.voice.name === v.name ? ' ✓' : ''}</div>
              {v.name && <div className="cap">{v.name}</div>}
            </button>
            <button className="chip" onClick={() => RestTimer.test({ ...base, voice: v.name })}>▶ 듣기</button>
          </div>
        ))}
        {list && !list.length && <div className="cap mt8">{isNative ? '한국어 목소리 목록을 못 찾았어요. 아래에서 음성 데이터를 설치해 주세요.' : '브라우저에서는 목록이 다를 수 있어요.'}</div>}
      </div>
      <div className="g-tip mt12">💡 더 자연스러운 여성 목소리: 아래 버튼 → 기본 엔진을 "Google 음성 인식 및 합성" 또는 "삼성 TTS"로 → 한국어 음성 데이터 설치 후 다시 들어오세요.{engine ? ` (지금 엔진: ${engine})` : ''}</div>
      <button className="btn sec mt12" onClick={() => RestTimer.openTtsSettings()}>음성 엔진 설정 열기</button>
    </Sheet>
  );
}

function CheckSheet({ vo, onClose }: { vo: { mode: AlertMode; volume: number; route: AlertRoute; voice: string; rate: number; pitch: number }; onClose: () => void }) {
  const [h, setH] = useState<AlarmHealth | null>(null);
  const [left, setLeft] = useState(0);
  const load = () => RestTimer.health().then(setH);
  useEffect(() => { load(); const i = setInterval(load, 2000); return () => clearInterval(i); }, []);
  useEffect(() => { if (left <= 0) return; const t = setTimeout(() => setLeft(left - 1), 1000); return () => clearTimeout(t); }, [left]);
  const Row = ({ ok, t, d, fix }: { ok: boolean; t: string; d: string; fix?: ReactNode }) => (
    <div className="list-item" style={{ alignItems: 'flex-start' }}>
      <span style={{ fontSize: 18, width: 26 }}>{ok ? '✅' : '⚠️'}</span>
      <div className="grow"><div style={{ fontWeight: 650 }}>{t}</div><div className="cap mt4">{d}</div>{!ok && fix}</div>
    </div>
  );
  return (
    <Sheet onClose={onClose}>
      <div className="h2">휴식 알람 점검</div>
      <div className="sub mt4">다른 앱을 볼 때 알람이 안 울리면 대부분 아래 둘 중 하나예요.</div>
      {h && <div className="mt12">
        <Row ok={h.notifications} t="알림 허용" d="꺼져 있으면 휴식 타이머가 백그라운드에서 멈출 수 있어요"
          fix={<button className="btn sec sm mt8" onClick={() => RestTimer.fixBattery()}>앱 설정 열기 → 알림 켜기</button>} />
        <Row ok={h.battery} t="배터리 최적화 제외" d="삼성폰은 절전 때문에 다른 앱을 쓰는 동안 타이머를 멈추기도 해요"
          fix={<button className="btn pri sm mt8" onClick={() => RestTimer.fixBattery()}>제외하기 (허용 누르기)</button>} />
        <Row ok={h.exact} t="정확한 알람" d="예비 알람이 제시간에 울리도록" />
      </div>}
      <div className="card tight mt14" style={{ background: 'var(--s2)' }}>
        <div style={{ fontWeight: 700 }}>실전 테스트</div>
        <div className="cap mt4">버튼을 누르고 홈 화면으로 나가서 유튜브를 틀어보세요. 15초 뒤에 지금 설정대로 울려요.</div>
        <button className="btn pri mt12" disabled={left > 0} onClick={() => { RestTimer.testBackground(vo, 15); setLeft(15); }}>{left > 0 ? `${left}초 뒤 울려요 · 지금 앱을 나가세요` : '15초 테스트 시작'}</button>
        <div className="cap mt8">그래도 안 들리면: 위 "소리 나가는 곳"을 "확실하게 (알람 음량)"으로 바꾸고 폰의 알람 음량을 올려보세요.</div>
      </div>
    </Sheet>
  );
}

function CalendarSheet({ p, onClose }: { p: Profile; onClose: () => void }) {
  const [res, setRes] = useState<Awaited<ReturnType<typeof Calendar.list>> | null>(null);
  useEffect(() => { Calendar.list().then(setRes); }, []);
  return (
    <Sheet onClose={onClose}>
      <div className="h2">치팅데이를 넣을 캘린더</div>
      <div className="sub mt4">폰 캘린더에 넣으면 삼성 캘린더 · 구글 캘린더 등 같은 캘린더를 쓰는 앱에 다 보여요.</div>
      {!isNative && <div className="hint down mt12">폰 앱에서만 설정할 수 있어요</div>}
      {res && !res.granted && isNative && <div className="hint down mt12">캘린더 권한이 없어요. 다시 열고 "허용"을 눌러주세요.</div>}
      <div className="mt12">
        {res?.list.map(c => (
          <button key={c.id} className={'ob-opt' + (p.cheat.calendarId === c.id ? ' on' : '')} style={{ marginBottom: 8 }}
            onClick={() => { setCheat({ calendarId: c.id, calendarName: c.name }); toast(`${c.name}에 넣을게요`); onClose(); }}>
            <div className="row" style={{ gap: 10 }}><span style={{ width: 12, height: 12, borderRadius: 6, background: `#${((c.color >>> 0) & 0xffffff).toString(16).padStart(6, '0')}` }} />
              <div><div className="t">{c.name}</div><div className="d">{c.account}</div></div></div>
          </button>
        ))}
      </div>
      {p.cheat.calendarId && <button className="btn ghost mt8" onClick={() => { setCheat({ calendarId: '', calendarName: '' }); onClose(); }}>캘린더에 넣지 않기</button>}
    </Sheet>
  );
}
