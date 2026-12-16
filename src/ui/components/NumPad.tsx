import { useState } from 'react';
import { Sheet } from './Sheet';

/** 큰 숫자 패드: 운동 중 손에 땀 나도 누르기 쉽게 */
export function NumPad({ title, unit, initial, decimal, onDone, onClose, quick }: {
  title: string; unit: string; initial: number; decimal: boolean; onDone: (v: number) => void; onClose: () => void; quick?: number[];
}) {
  const [txt, setTxt] = useState('');
  const shown = txt === '' ? String(initial) : txt;
  const press = (k: string) => {
    if (k === '⌫') { setTxt(t => t.slice(0, -1)); return; }
    if (k === '.' && (!decimal || txt.includes('.'))) return;
    setTxt(t => (t + k).replace(/^0(\d)/, '$1').slice(0, 6));
  };
  const val = parseFloat(shown) || 0;
  return (
    <Sheet onClose={onClose}>
      <div className="cap" style={{ textAlign: 'center' }}>{title}</div>
      <div className="pad-val num">{shown}<span style={{ fontSize: 18, color: 'var(--tx3)', marginLeft: 4 }}>{unit}</span></div>
      {quick && <div className="chips" style={{ justifyContent: 'center', marginBottom: 12 }}>
        {quick.map(q => <button key={q} className="chip" onClick={() => onDone(q)}>{q}{unit}</button>)}
      </div>}
      <div className="pad">
        {['1', '2', '3', '4', '5', '6', '7', '8', '9', decimal ? '.' : '', '0', '⌫'].map((k, i) =>
          k ? <button key={i} onClick={() => press(k)}>{k}</button> : <span key={i} />)}
      </div>
      <button className="btn pri mt12" onClick={() => onDone(val)}>확인</button>
    </Sheet>
  );
}
