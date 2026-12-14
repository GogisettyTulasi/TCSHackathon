import { useNavigate } from 'react-router-dom';
import {
  Users,
  Package,
  Megaphone,
  ShieldCheck,
  TrendingUp,
  AlertTriangle,
  Sparkles,
  ArrowRight,
  RefreshCw,
} from 'lucide-react';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  BarChart,
  Bar,
  Cell,
} from 'recharts';
import { analyticsApi } from '../services/api';
import { useApi } from '../hooks/useApi';
import KpiCard from '../components/KpiCard';
import StatusBadge from '../components/StatusBadge';
import { ErrorBanner, LoadingState } from '../components/FeedbackStates';
import { formatCompactCurrency, formatCurrency, formatNumber, formatPercent, scenarioLabel } from '../utils/formatters';

const STATUS_COLORS = {
  HEALTHY: '#10b981',
  LOW_STOCK: '#f59e0b',
  OVERSTOCKED: '#4f46e5',
  OUT_OF_STOCK: '#ef4444',
};

export default function OverviewPage() {
  const navigate = useNavigate();
  const overviewReq = useApi(() => analyticsApi.getOverview(), []);
  const salesReq = useApi(() => analyticsApi.getSales(), []);
  const invReq = useApi(() => analyticsApi.getInventory(), []);

  const loading = overviewReq.loading || salesReq.loading || invReq.loading;
  const error = overviewReq.error || salesReq.error || invReq.error;

  const reloadAll = () => {
    overviewReq.reload();
    salesReq.reload();
    invReq.reload();
  };

  if (loading && !overviewReq.data) {
    return <LoadingState message="Loading executive overview and AI insights..." />;
  }

  const overview = overviewReq.data;
  const sales = salesReq.data;
  const invAnalytics = invReq.data;

  const inventoryChartData = invAnalytics
    ? Object.entries(invAnalytics.statusBreakdown || {}).map(([status, count]) => ({
        status: status.replace(/_/g, ' '),
        rawStatus: status,
        count,
      }))
    : [];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Executive Dashboard</h2>
          <p className="text-sm text-slate-500 mt-0.5">
            Real-time alignment of customer demand, inventory health, and profit-aware promotions.
          </p>
        </div>
        <button
          onClick={reloadAll}
          className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium bg-white border border-slate-200 text-slate-700 hover:bg-slate-100 self-start"
        >
          <RefreshCw className="w-4 h-4" />
          Refresh Insights
        </button>
      </div>

      <ErrorBanner error={error} onRetry={reloadAll} />

      {overview && (
        <>
          {/* KPI Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
            <KpiCard
              title="Total Customers"
              value={formatNumber(overview.totalCustomers)}
              subtitle="Segmented via Smile K-Means & RFM"
              icon={Users}
              tone="indigo"
            />
            <KpiCard
              title="Total Products"
              value={formatNumber(overview.totalProducts)}
              subtitle={`${formatNumber(overview.totalInventoryUnits)} total units in stock`}
              icon={Package}
              tone="slate"
            />
            <KpiCard
              title="Active Campaigns"
              value={formatNumber(overview.activeCampaigns)}
              subtitle={`${overview.pendingCampaigns} pending approval / draft`}
              icon={Megaphone}
              tone="emerald"
            />
            <KpiCard
              title="Inventory Health"
              value={formatPercent(overview.inventoryHealthScore)}
              subtitle={`${overview.lowStockCount + overview.outOfStockCount} shortage alerts · ${overview.overstockedCount} overstocked`}
              icon={ShieldCheck}
              tone={overview.inventoryHealthScore >= 55 ? 'emerald' : 'amber'}
            />
          </div>

          {/* Charts Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <div className="lg:col-span-2 bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
              <div className="flex items-center justify-between mb-4">
                <div>
                  <h3 className="text-base font-semibold text-slate-900">Sales Trend (6-Month History)</h3>
                  <p className="text-xs text-slate-500">
                    Historical revenue: {formatCurrency(overview.totalHistoricalRevenue)}
                  </p>
                </div>
                <span className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700 bg-emerald-50 px-2.5 py-1 rounded-full">
                  <TrendingUp className="w-3.5 h-3.5" />
                  Projected Promo Profit: {formatCompactCurrency(overview.projectedPromoProfit)}
                </span>
              </div>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={sales?.monthlyTrend || []}>
                    <defs>
                      <linearGradient id="revGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#4f46e5" stopOpacity={0.25} />
                        <stop offset="95%" stopColor="#4f46e5" stopOpacity={0} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="month" tick={{ fontSize: 12, fill: '#64748b' }} />
                    <YAxis tick={{ fontSize: 12, fill: '#64748b' }} tickFormatter={(v) => `$${Math.round(v / 1000)}k`} />
                    <Tooltip
                      formatter={(val) => [formatCurrency(val), 'Revenue']}
                      contentStyle={{ borderRadius: '0.5rem', borderColor: '#e2e8f0', fontSize: '12px' }}
                    />
                    <Area
                      type="monotone"
                      dataKey="revenue"
                      stroke="#4f46e5"
                      strokeWidth={2.5}
                      fill="url(#revGrad)"
                    />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
              <div className="mb-4">
                <h3 className="text-base font-semibold text-slate-900">Inventory Status</h3>
                <p className="text-xs text-slate-500">Store-SKU distribution across 4 regions</p>
              </div>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={inventoryChartData} layout="vertical" margin={{ left: 10 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis type="number" tick={{ fontSize: 12, fill: '#64748b' }} allowDecimals={false} />
                    <YAxis type="category" dataKey="status" width={105} tick={{ fontSize: 11, fill: '#334155' }} />
                    <Tooltip contentStyle={{ borderRadius: '0.5rem', borderColor: '#e2e8f0', fontSize: '12px' }} />
                    <Bar dataKey="count" radius={[0, 6, 6, 0]}>
                      {inventoryChartData.map((entry) => (
                        <Cell key={entry.rawStatus} fill={STATUS_COLORS[entry.rawStatus] || '#64748b'} />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* AI Business Insights */}
          <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
            <div className="flex items-center justify-between mb-4">
              <div className="flex items-center gap-2">
                <Sparkles className="w-5 h-5 text-indigo-600" />
                <h3 className="text-base font-semibold text-slate-900">AI Business Insights</h3>
              </div>
              <button
                onClick={() => navigate('/promotions')}
                className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 hover:text-indigo-700"
              >
                Open Promotion Engine <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {(overview.aiBusinessInsights || []).map((insight) => (
                <div
                  key={insight.id}
                  className="p-4 rounded-lg border border-slate-200 bg-slate-50/60 flex flex-col justify-between gap-2"
                >
                  <div>
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-semibold text-slate-900">{insight.title}</span>
                      <StatusBadge value={insight.severity} />
                    </div>
                    <p className="text-xs text-slate-600 mt-1.5 leading-relaxed">{insight.summary}</p>
                  </div>
                  <p className="text-xs font-medium text-indigo-700">Action: {insight.actionHint}</p>
                </div>
              ))}
            </div>
          </div>

          {/* Recommended Promotions & Stock Alerts */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
              <div className="flex items-center justify-between mb-4">
                <h3 className="text-base font-semibold text-slate-900">Top Recommended Promotions</h3>
                <button
                  onClick={() => navigate('/promotions')}
                  className="text-xs font-semibold text-indigo-600 hover:underline"
                >
                  View all
                </button>
              </div>
              <div className="space-y-3">
                {(overview.topRecommendations || []).map((rec) => (
                  <div
                    key={rec.id}
                    className="p-3.5 rounded-lg border border-slate-200 hover:border-indigo-200 transition-colors"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="text-sm font-semibold text-slate-900">{rec.campaignName}</p>
                        <p className="text-xs text-slate-500 mt-0.5">
                          {rec.productName} · {rec.targetSegmentDisplay} · {rec.region}
                        </p>
                      </div>
                      <StatusBadge value={rec.riskLevel} label={`${rec.recommendedDiscount}% off`} />
                    </div>
                    <div className="mt-2.5 flex flex-wrap items-center gap-4 text-xs text-slate-600">
                      <span>{scenarioLabel(rec.scenarioType)}</span>
                      <span className="font-semibold text-emerald-700">
                        Est. Profit: {formatCurrency(rec.estimatedProfit)}
                      </span>
                      <span>Stock: {rec.availableStock}</span>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
              <div className="flex items-center justify-between mb-4">
                <div className="flex items-center gap-2">
                  <AlertTriangle className="w-4 h-4 text-amber-600" />
                  <h3 className="text-base font-semibold text-slate-900">Priority Stock Alerts</h3>
                </div>
                <button
                  onClick={() => navigate('/inventory')}
                  className="text-xs font-semibold text-indigo-600 hover:underline"
                >
                  Manage stock
                </button>
              </div>
              <div className="space-y-3">
                {(overview.topAlerts || []).map((alert) => (
                  <div
                    key={alert.inventoryId}
                    className="p-3.5 rounded-lg border border-slate-200 flex items-start justify-between gap-3"
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <p className="text-sm font-semibold text-slate-900">{alert.productName}</p>
                        <StatusBadge value={alert.stockStatus} />
                      </div>
                      <p className="text-xs text-slate-600 mt-1">{alert.message}</p>
                      <p className="text-xs font-medium text-indigo-700 mt-1">{alert.recommendedAction}</p>
                    </div>
                    <div className="text-right shrink-0">
                      <p className="text-sm font-bold text-slate-900">{alert.currentStock}</p>
                      <p className="text-[11px] text-slate-500">units</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
