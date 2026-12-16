/** 가벼운 선 그래프 (SVG). points: x=시간, y=값 */
export function LineChart({ points, line, height = 140, unit = '', color = 'var(--acc)', lowerIsBetter = false }: {
  points: { x: number; y: number }[]; line?: { x: number; y: number }[]; height?: number; unit?: string; color?: string; lowerIsBetter?: boolean;
}) {
  const all = [...points, ...(line ?? [])];
  if (all.length < 2) return <div className="cap" style={{ height, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>기록이 2개 이상 쌓이면 그래프가 그려져요</div>;
  const W = 320, H = height, pad = 26;
  const xs = all.map(p => p.x), ys = all.map(p => p.y);
  const x0 = Math.min(...xs), x1 = Math.max(...xs);
  let y0 = Math.min(...ys), y1 = Math.max(...ys);
  if (y1 - y0 < 1) { y0 -= 0.5; y1 += 0.5; }
  const sx = (x: number) => pad + (x1 === x0 ? 0.5 : (x - x0) / (x1 - x0)) * (W - pad - 8);
  const sy = (y: number) => 10 + (1 - (y - y0) / (y1 - y0)) * (H - 30);
  const path = (ps: { x: number; y: number }[]) => ps.map((p, i) => `${i ? 'L' : 'M'}${sx(p.x).toFixed(1)},${sy(p.y).toFixed(1)}`).join(' ');
  const main = line ?? points;
  const first = main[0].y, last = main[main.length - 1].y, diff = last - first;
  const good = lowerIsBetter ? diff <= 0 : diff >= 0;
  const fmt = (v: number) => (Math.round(v * 10) / 10).toString();
  return (
    <div>
      <svg viewBox={`0 0 ${W} ${H}`} style={{ width: '100%', height }} role="img" aria-label="추세 그래프">
        {[y0, (y0 + y1) / 2, y1].map((v, i) => (
          <g key={i}><line x1={pad} x2={W - 8} y1={sy(v)} y2={sy(v)} stroke="var(--line)" strokeDasharray="3 4" />
            <text x={0} y={sy(v) + 4} fontSize="10" fill="var(--tx3)">{fmt(v)}</text></g>
        ))}
        {line && points.map((p, i) => <circle key={i} cx={sx(p.x)} cy={sy(p.y)} r={2.6} fill="var(--tx3)" />)}
        <path d={path(main)} fill="none" stroke={color} strokeWidth={3} strokeLinecap="round" strokeLinejoin="round" />
        {!line && main.map((p, i) => <circle key={i} cx={sx(p.x)} cy={sy(p.y)} r={3.5} fill={color} />)}
      </svg>
      <div className="row between cap"><span>{new Date(x0).toLocaleDateString('ko-KR', { month: 'numeric', day: 'numeric' })}</span>
        <span style={{ color: good ? 'var(--green)' : 'var(--orange)', fontWeight: 700 }}>{diff >= 0 ? '+' : ''}{fmt(diff)}{unit}</span>
        <span>{new Date(x1).toLocaleDateString('ko-KR', { month: 'numeric', day: 'numeric' })}</span></div>
    </div>
  );
}
