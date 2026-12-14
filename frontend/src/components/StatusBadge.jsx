const BADGE_STYLES = {
  // Stock statuses
  HEALTHY: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  LOW_STOCK: 'bg-amber-50 text-amber-700 border-amber-200',
  OVERSTOCKED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  OUT_OF_STOCK: 'bg-rose-50 text-rose-700 border-rose-200',

  // Campaign statuses
  ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  APPROVED: 'bg-blue-50 text-blue-700 border-blue-200',
  PENDING_APPROVAL: 'bg-amber-50 text-amber-700 border-amber-200',
  DRAFT: 'bg-slate-100 text-slate-700 border-slate-200',
  COMPLETED: 'bg-teal-50 text-teal-700 border-teal-200',
  REJECTED: 'bg-rose-50 text-rose-700 border-rose-200',

  // Risk & Severity
  LOW: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  NONE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  MEDIUM: 'bg-amber-50 text-amber-700 border-amber-200',
  WARNING: 'bg-amber-50 text-amber-700 border-amber-200',
  HIGH: 'bg-rose-50 text-rose-700 border-rose-200',
  CRITICAL: 'bg-rose-50 text-rose-700 border-rose-200',
  INFO: 'bg-blue-50 text-blue-700 border-blue-200',
  POSITIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
};

export default function StatusBadge({ value, label }) {
  const key = String(value || '').toUpperCase();
  const style = BADGE_STYLES[key] || 'bg-slate-100 text-slate-700 border-slate-200';
  const text = label || String(value || '').replace(/_/g, ' ');

  return (
    <span
      className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${style}`}
    >
      {text}
    </span>
  );
}
