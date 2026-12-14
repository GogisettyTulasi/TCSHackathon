import { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { SlidersHorizontal, Rocket, AlertTriangle, CheckCircle2 } from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
} from 'recharts';
import { productsApi, promotionsApi, extractErrorMessage } from '../services/api';
import StatusBadge from '../components/StatusBadge';
import { ErrorBanner, LoadingState } from '../components/FeedbackStates';
import { CUSTOMER_SEGMENTS, REGIONS, formatCurrency, formatPercent } from '../utils/formatters';

export default function SimulatorPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const preset = location.state || {};

  const [products, setProducts] = useState([]);
  const [productId, setProductId] = useState(preset.productId || '');
  const [targetSegment, setTargetSegment] = useState(preset.targetSegment || 'DISCOUNT_SENSITIVE');
  const [region, setRegion] = useState(preset.region || 'North');
  const [discountPercentage, setDiscountPercentage] = useState(preset.discountPercentage ?? 20);
  const [campaignDurationDays, setCampaignDurationDays] = useState(preset.campaignDurationDays ?? 14);

  const [simResult, setSimResult] = useState(null);
  const [loadingProducts, setLoadingProducts] = useState(true);
  const [simLoading, setSimLoading] = useState(false);
  const [error, setError] = useState(null);
  const [savedBanner, setSavedBanner] = useState(null);

  useEffect(() => {
    let active = true;
    productsApi
      .getAll()
      .then((list) => {
        if (!active) return;
        setProducts(list);
        if (!preset.productId && list.length > 0) {
          setProductId(list[0].id);
        }
      })
      .catch((err) => active && setError(extractErrorMessage(err)))
      .finally(() => active && setLoadingProducts(false));
    return () => {
      active = false;
    };
  }, [preset.productId]);

  useEffect(() => {
    if (!productId) return;
    const timer = setTimeout(async () => {
      setSimLoading(true);
      setError(null);
      try {
        const res = await promotionsApi.simulate({
          productId: Number(productId),
          targetSegment,
          region,
          discountPercentage: Number(discountPercentage),
          campaignDurationDays: Number(campaignDurationDays),
        });
        setSimResult(res);
      } catch (err) {
        setError(extractErrorMessage(err));
      } finally {
        setSimLoading(false);
      }
    }, 120);

    return () => clearTimeout(timer);
  }, [productId, targetSegment, region, discountPercentage, campaignDurationDays]);

  const handleSaveAsCampaign = async () => {
    if (!simResult) return;
    try {
      const today = new Date();
      const start = today.toISOString().slice(0, 10);
      const end = new Date(today.getTime() + campaignDurationDays * 86400000).toISOString().slice(0, 10);
      await promotionsApi.create({
        campaignName: `${simResult.productName} (${simResult.discountPercentage}% ${region} Promo)`,
        productId: Number(productId),
        targetSegment,
        region,
        discountPercentage: Number(discountPercentage),
        startDate: start,
        endDate: end,
        status: 'PENDING_APPROVAL',
        explanation: simResult.recommendationNote,
      });
      setSavedBanner('Simulated promotion saved to Campaign History for approval.');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  if (loadingProducts) {
    return <LoadingState message="Loading product catalog for simulator..." />;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">What-If Profit &amp; Inventory Simulator</h2>
          <p className="text-sm text-slate-500 mt-0.5">
            Adjust discount elasticity and campaign duration to compare revenue, gross profit, and stockout risk live.
          </p>
        </div>
        {simResult && (
          <button
            onClick={handleSaveAsCampaign}
            disabled={!simResult.feasible || simResult.availableStock === 0}
            className={`inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-semibold text-white ${
              simResult.feasible && simResult.availableStock > 0
                ? 'bg-indigo-600 hover:bg-indigo-700'
                : 'bg-slate-300 cursor-not-allowed'
            }`}
          >
            <Rocket className="w-4 h-4" />
            Save as Campaign
          </button>
        )}
      </div>

      {savedBanner && (
        <div className="bg-emerald-50 border border-emerald-200 rounded-xl p-4 flex items-center justify-between text-emerald-800">
          <span className="text-sm font-medium flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 text-emerald-600" />
            {savedBanner}
          </span>
          <button onClick={() => navigate('/campaigns')} className="text-xs font-semibold underline">
            Open Campaign History
          </button>
        </div>
      )}

      <ErrorBanner error={error} />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Controls Panel */}
        <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
          <div className="flex items-center gap-2 pb-2 border-b border-slate-100">
            <SlidersHorizontal className="w-4 h-4 text-indigo-600" />
            <h3 className="text-base font-semibold text-slate-900">Simulation Parameters</h3>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Product</label>
            <select
              value={productId}
              onChange={(e) => setProductId(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              {products.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name} ({p.category} · ${p.sellingPrice})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Customer Segment</label>
            <select
              value={targetSegment}
              onChange={(e) => setTargetSegment(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              {CUSTOMER_SEGMENTS.map((s) => (
                <option key={s.value} value={s.value}>
                  {s.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Region</label>
            <select
              value={region}
              onChange={(e) => setRegion(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              <option value="ALL">All Regions (Combined)</option>
              {REGIONS.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </select>
          </div>

          <div>
            <div className="flex items-center justify-between text-xs font-semibold text-slate-600 mb-1">
              <span>Discount Percentage</span>
              <span className="text-indigo-700 font-bold text-sm">{discountPercentage}%</span>
            </div>
            <input
              type="range"
              min="0"
              max="50"
              step="1"
              value={discountPercentage}
              onChange={(e) => setDiscountPercentage(Number(e.target.value))}
              className="w-full accent-indigo-600"
            />
            <div className="flex justify-between text-[11px] text-slate-400 mt-0.5">
              <span>0%</span>
              <span>10%</span>
              <span>20%</span>
              <span>30%</span>
              <span>50%</span>
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between text-xs font-semibold text-slate-600 mb-1">
              <span>Campaign Duration</span>
              <span className="text-slate-900 font-bold">{campaignDurationDays} days</span>
            </div>
            <input
              type="range"
              min="5"
              max="45"
              step="1"
              value={campaignDurationDays}
              onChange={(e) => setCampaignDurationDays(Number(e.target.value))}
              className="w-full accent-indigo-600"
            />
          </div>

          {simResult && (
            <div className="p-3.5 rounded-lg bg-indigo-50 border border-indigo-200 text-xs text-indigo-900">
              <p className="font-semibold">Optimal Profit-Aligned Discount: {simResult.bestFeasibleDiscount}%</p>
              <button
                type="button"
                onClick={() => setDiscountPercentage(simResult.bestFeasibleDiscount)}
                className="mt-1.5 text-indigo-700 font-semibold underline"
              >
                Apply {simResult.bestFeasibleDiscount}% to slider
              </button>
            </div>
          )}
        </div>

        {/* Live Calculation Results */}
        <div className="lg:col-span-2 space-y-5">
          {simResult && (
            <>
              <div
                className={`rounded-xl border p-4 flex items-start gap-3 ${
                  simResult.feasible && simResult.stockoutShortfall === 0
                    ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                    : 'bg-amber-50 border-amber-200 text-amber-900'
                }`}
              >
                {simResult.feasible && simResult.stockoutShortfall === 0 ? (
                  <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
                ) : (
                  <AlertTriangle className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
                )}
                <div className="text-sm">
                  <div className="flex items-center gap-2 font-semibold">
                    <span>{simResult.feasible ? 'Simulation Analysis' : 'Profitability Constraint Triggered'}</span>
                    <StatusBadge value={simResult.stockoutRisk} label={`Stockout Risk: ${simResult.stockoutRisk}`} />
                    {simLoading && <span className="text-xs text-slate-500">Recalculating...</span>}
                  </div>
                  <p className="text-xs mt-1 leading-relaxed">{simResult.recommendationNote}</p>
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                <MetricBox label="Discounted Price" value={formatCurrency(simResult.discountedPrice)} sub={`Cost: ${formatCurrency(simResult.unitCost)}`} />
                <MetricBox label="Expected Demand" value={`${simResult.expectedDemand} units`} sub={`Stock: ${simResult.availableStock} units`} />
                <MetricBox label="Achievable Sold" value={`${simResult.achievableUnitsSold} units`} sub={`Remaining: ${simResult.remainingInventory}`} />
                <MetricBox label="Expected Revenue" value={formatCurrency(simResult.expectedRevenue)} sub={`Unit Profit: ${formatCurrency(simResult.unitProfit)}`} />
                <MetricBox
                  label="Gross Profit"
                  value={formatCurrency(simResult.grossProfit)}
                  highlight={simResult.grossProfit > 0 ? 'emerald' : 'rose'}
                />
                <MetricBox
                  label="Profit Margin"
                  value={formatPercent(simResult.profitMarginPercent)}
                  highlight={simResult.profitMarginPercent >= 12 ? 'emerald' : 'rose'}
                />
                <MetricBox label="Shortfall" value={`${simResult.stockoutShortfall} units`} />
                <MetricBox label="Best Discount" value={`${simResult.bestFeasibleDiscount}%`} />
              </div>

              {/* Comparison Table & Chart */}
              <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
                <h3 className="text-base font-semibold text-slate-900">
                  Strategy Comparison: Conservative (10%) vs Recommended (20%) vs Aggressive (30%)
                </h3>

                <div className="h-56">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={simResult.comparisons || []}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#475569' }} />
                      <YAxis tick={{ fontSize: 12, fill: '#64748b' }} />
                      <Tooltip formatter={(val) => formatCurrency(val)} />
                      <Legend />
                      <Bar dataKey="expectedRevenue" name="Expected Revenue" fill="#4f46e5" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="grossProfit" name="Gross Profit" fill="#10b981" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>

                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead className="bg-slate-50 text-slate-600 uppercase border-y border-slate-200">
                      <tr>
                        <th className="py-2.5 px-3">Tier</th>
                        <th className="py-2.5 px-3">Price</th>
                        <th className="py-2.5 px-3">Demand</th>
                        <th className="py-2.5 px-3">Achievable</th>
                        <th className="py-2.5 px-3">Revenue</th>
                        <th className="py-2.5 px-3">Profit</th>
                        <th className="py-2.5 px-3">Margin</th>
                        <th className="py-2.5 px-3">Risk</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(simResult.comparisons || []).map((row) => (
                        <tr key={row.label} className={row.recommended ? 'bg-indigo-50/50' : ''}>
                          <td className="py-2.5 px-3 font-semibold text-slate-900">
                            {row.label}
                            {row.recommended && (
                              <span className="ml-1.5 text-[10px] px-1.5 py-0.5 rounded bg-indigo-600 text-white">
                                BEST
                              </span>
                            )}
                          </td>
                          <td className="py-2.5 px-3">{formatCurrency(row.discountedPrice)}</td>
                          <td className="py-2.5 px-3">{row.predictedDemand}</td>
                          <td className="py-2.5 px-3">{row.achievableUnitsSold}</td>
                          <td className="py-2.5 px-3 font-medium">{formatCurrency(row.expectedRevenue)}</td>
                          <td className={`py-2.5 px-3 font-semibold ${row.grossProfit > 0 ? 'text-emerald-700' : 'text-rose-600'}`}>
                            {formatCurrency(row.grossProfit)}
                          </td>
                          <td className="py-2.5 px-3">{formatPercent(row.profitMarginPercent)}</td>
                          <td className="py-2.5 px-3">
                            <StatusBadge value={row.stockoutRisk} />
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}

function MetricBox({ label, value, sub, highlight }) {
  const color =
    highlight === 'emerald'
      ? 'text-emerald-700'
      : highlight === 'rose'
      ? 'text-rose-600'
      : 'text-slate-900';

  return (
    <div className="bg-white rounded-xl border border-slate-200 p-3.5 shadow-sm">
      <p className="text-[11px] font-medium uppercase tracking-wide text-slate-500">{label}</p>
      <p className={`text-lg font-bold mt-1 ${color}`}>{value}</p>
      {sub && <p className="text-[11px] text-slate-500 mt-0.5">{sub}</p>}
    </div>
  );
}
