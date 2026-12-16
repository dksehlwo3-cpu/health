import type { Insight } from '../../domain/insights';
import { updateProfile } from '../../domain/store';

export function InsightCard({ i }: { i: Insight }) {
  const color = i.tone === 'warn' ? 'var(--orange)' : i.tone === 'good' ? 'var(--green)' : 'var(--blue)';
  return (
    <div className="card tight" style={{ borderLeft: `4px solid ${color}` }}>
      <div className="h3" style={{ fontSize: 15 }}>{i.title}</div>
      <div className="sub mt4" style={{ fontSize: 13.5 }}>{i.body}</div>
      {i.action && <button className="btn sec sm mt8" style={{ color }} onClick={() => {
        const patch: Parameters<typeof updateProfile>[0] = {};
        if (i.action!.fatMode !== undefined) patch.fatMode = i.action!.fatMode;
        if (i.action!.focus) patch.focus = i.action!.focus;
        updateProfile(patch);
      }}>{i.action.label}</button>}
    </div>
  );
}
