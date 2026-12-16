import { BY_ID, CATEGORY_NAMES, EQUIP_NAMES, MUSCLE_NAMES } from '../../domain/catalog';
import { MuscleSticker } from '../components/MuscleSticker';
import { Sheet } from '../components/Sheet';
import { openUrl } from '../../native/device';


export function GuideSheet({ exId, onClose }: { exId: string; onClose: () => void }) {
  const ex = BY_ID[exId];
  if (!ex) return null;
  const yt = `https://www.youtube.com/results?search_query=${encodeURIComponent(ex.name + ' 머신 자세')}`;
  return (
    <Sheet onClose={onClose}>
      <div className="cap">{CATEGORY_NAMES[ex.category]} · {EQUIP_NAMES[ex.equipment]}</div>
      <div className="h2 mt4">{ex.name}</div>
      <div className="mt12"><MuscleSticker primary={ex.primary} secondary={ex.secondary} height={230} /></div>
      <div className="chips mt12">
        {ex.primary.map(m => <span key={m} className="tag-m p">● {MUSCLE_NAMES[m]}</span>)}
        {ex.secondary.filter(m => !ex.primary.includes(m)).map(m => <span key={m} className="tag-m s">● {MUSCLE_NAMES[m]}</span>)}
      </div>

      <div className="g-sec">
        <div className="g-title">기구 세팅</div>
        {ex.setup.map((s, i) => <div className="g-step" key={i}><span className="k" style={{ background: 'rgba(90,176,255,.16)', color: 'var(--blue)' }}>{i + 1}</span><span>{s}</span></div>)}
      </div>
      <div className="g-sec">
        <div className="g-title">동작 포인트 · {ex.tempo}</div>
        {ex.cues.map((s, i) => <div className="g-step" key={i}><span className="k">{i + 1}</span><span>{s}</span></div>)}
        <div className="cap mt4">호흡: {ex.breathing}</div>
      </div>
      <div className="g-sec col gap6">
        <div className="g-title">꿀팁</div>
        {ex.tips.map((t, i) => <div className="g-tip" key={i}>💡 {t}</div>)}
      </div>
      <div className="g-sec col gap6">
        <div className="g-title">이렇게 하면 안 돼요</div>
        {ex.mistakes.map((t, i) => <div className="g-warn" key={i}>✕ {t}</div>)}
        {ex.warn && <div className="g-warn">⚠️ {ex.warn}</div>}
      </div>
      <button className="btn sec mt18" onClick={() => openUrl(yt)}>▶ 유튜브에서 자세 영상 보기</button>
      <div className="cap mt4" style={{ textAlign: 'center' }}>앱 안에서 열려요 · 왼쪽 위 ✕ 누르면 바로 돌아와요</div>
      <button className="btn ghost mt8" onClick={onClose}>닫기</button>
    </Sheet>
  );
}
