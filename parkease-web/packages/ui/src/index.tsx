import type { ReactNode } from 'react';

export function MetricCard({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="metric-card">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

export function InfoPill({ label, value }: { label: string; value: string }) {
  return (
    <div className="info-pill">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

export function Surface({ title, eyebrow, children, badge }: { title: string; eyebrow: string; children: ReactNode; badge?: string }) {
  return (
    <section className="panel stack-gap">
      <div className="panel-head">
        <div>
          <p className="eyebrow">{eyebrow}</p>
          <h2>{title}</h2>
        </div>
        {badge ? <span className="badge">{badge}</span> : null}
      </div>
      {children}
    </section>
  );
}
