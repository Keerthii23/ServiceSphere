import { useEffect, useState } from 'react';
import { api } from './api';

const metrics = [
  ['Pending providers', 'pendingProviders'],
  ['Active bookings', 'activeBookings'],
  ['Completed bookings', 'completedBookings'],
  ['Customers', 'totalCustomers'],
  ['Providers', 'totalProviders'],
  ['Available professionals', 'availableProviders']
];

export default function AdminDashboardSummary({ token }) {
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    api('/api/admin/dashboard/summary', { token, signal: controller.signal })
      .then(data => setSummary(data))
      .catch(reason => {
        if (!controller.signal.aborted) setError(reason.message || 'Dashboard metrics are unavailable.');
      });
    return () => controller.abort();
  }, [token]);

  if (error) return <p className="error" role="alert">{error}</p>;
  if (!summary) return <p className="muted" role="status">Loading marketplace overview…</p>;

  return (
    <section className="admin-summary" aria-label="Marketplace overview">
      <div className="section-heading">
        <div><span className="eyebrow">MARKETPLACE OVERVIEW</span><h2>Platform at a glance</h2></div>
      </div>
      <div className="admin-summary-grid">
        {metrics.map(([label, key]) => (
          <article className="admin-summary-card" key={key}>
            <span>{label}</span>
            <strong>{Number(summary[key] ?? 0).toLocaleString()}</strong>
          </article>
        ))}
      </div>
    </section>
  );
}
