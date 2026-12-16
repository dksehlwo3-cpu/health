import { BACK_MUSCLES, FRONT_MUSCLES } from '../../domain/catalog';

/** 기구에 붙은 스티커처럼: 실제 근육 그림 위에 주동근(빨강) · 보조근(주황) */
export function MuscleSticker({ primary, secondary, height = 150, only }: { primary: number[]; secondary: number[]; height?: number; only?: 'front' | 'back' }) {
  const w = Math.round(height * 200 / 369);
  const views: ('front' | 'back')[] = only ? [only] : ['front', 'back'];
  return (
    <div className="sticker">
      {views.map(v => {
        const valid = v === 'front' ? FRONT_MUSCLES : BACK_MUSCLES;
        const sec = secondary.filter(m => valid.includes(m) && !primary.includes(m));
        const pri = primary.filter(m => valid.includes(m));
        return (
          <div className="body" key={v} style={{ width: w, height }}>
            <img className="base" src={`muscles/${v}.svg`} style={{ width: w, height }} alt="" />
            {sec.map(m => <img key={'s' + m} src={`muscles/s${m}.svg`} alt="" />)}
            {pri.map(m => <img key={'p' + m} src={`muscles/m${m}.svg`} alt="" />)}
          </div>
        );
      })}
    </div>
  );
}
