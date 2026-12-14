export const REGIONS = ['North', 'South', 'East', 'West'];

export const CUSTOMER_SEGMENTS = [
  { value: 'LOYAL', label: 'Loyal Customers' },
  { value: 'HIGH_VALUE', label: 'High-Value Customers' },
  { value: 'DISCOUNT_SENSITIVE', label: 'Discount-Sensitive Customers' },
  { value: 'POTENTIAL_LOYAL', label: 'Potential Loyal Customers' },
  { value: 'NEW', label: 'New Customers' },
  { value: 'INACTIVE', label: 'Inactive Customers' },
];

export const PRODUCT_CATEGORIES = [
  'Electronics',
  'Apparel',
  'Home & Living',
  'Fitness & Wellness',
  'Beauty & Care',
];

export function formatCurrency(value) {
  const num = Number(value ?? 0);
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num);
}

export function formatCompactCurrency(value) {
  const num = Number(value ?? 0);
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
    notation: Math.abs(num) >= 10000 ? 'compact' : 'standard',
    maximumFractionDigits: 1,
  }).format(num);
}

export function formatPercent(value) {
  const num = Number(value ?? 0);
  return `${num.toFixed(1)}%`;
}

export function formatNumber(value) {
  return new Intl.NumberFormat('en-US').format(Number(value ?? 0));
}

export function formatDate(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}

export function formatDateTime(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function scenarioLabel(scenario) {
  switch (scenario) {
    case 'SCENARIO_A_SHORTAGE_AVOIDANCE':
      return 'Scenario A: Shortage Guard';
    case 'SCENARIO_B_OVERSTOCK_CLEARANCE':
      return 'Scenario B: Overstock Clearance';
    case 'SCENARIO_C_BALANCED_GROWTH':
      return 'Scenario C: Controlled Growth';
    case 'SCENARIO_D_MARGIN_PROTECTED':
      return 'Scenario D: Margin Protected';
    case 'SCENARIO_E_AFFINITY_TARGETED':
      return 'Scenario E: Segment Affinity';
    default:
      return scenario || 'Recommendation';
  }
}
