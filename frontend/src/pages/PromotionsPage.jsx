import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Sparkles, SlidersHorizontal, Rocket, CheckCircle2, RefreshCw } from 'lucide-react';
import { promotionsApi } from '../services/api';
import { extractErrorMessage } from '../services/api';
import { useApi } from '../hooks/useApi';
import StatusBadge from '../components/StatusBadge';
import { ErrorBanner, LoadingState } from '../components/FeedbackStates';
import {
  CUSTOMER_SEGMENTS,
  REGIONS,
  formatCurrency,
  formatPercent,
  scenarioLabel,
} from '../utils/formatters';

const SCENARIOS = [
  { value: 'ALL', label: 'All Scenarios' },
  { value: 'SCENARIO_B_OVERSTOCK_CLEARANCE', label: 'Scenario B: Overstock Clearance' },
  { value: 'SCENARIO_A_SHORTAGE_AVOIDANCE', label: 'Scenario A: Shortage Guard' },
  { value: 'SCENARIO_C_BALANCED_GROWTH', label: 'Scenario C: Controlled Growth' },
  { value: 'SCENARIO_E_AFFINITY_TARGETED', label: 'Scenario E: Affinity Targeted' },
  { value: 'SCENARIO_D_MARGIN_PROTECTED', label: 'Scenario D: Margin Protected' },
];

export default function PromotionsPage() {
  const navigate = useNavigate();
  const [region, setRegion] = useState('ALL');
  const [segment, setSegment] = useState('ALL');
  const [scenario, setScenario] = useState('ALL');
  const [actionMsg, setActionMsg] = useState(null);
  const [actionErr, setActionErr] = useState(null);
  const [creatingId, setCreatingId] = useState(null);

  const { data: recommendations, loading, error, reload } = useApi(
    () =>
      promotionsApi.getRecommendations({
        region: region === 'ALL' ? undefined : region,
        segment: segment === 'ALL' ? undefined : segment,
        scenario: scenario === 'ALL' ? undefined : scenario,
      }),
    [region, segment, scenario]
  );

  const handleLaunchCampaign = async (rec) => {
    setCreatingId(rec.id);
    setActionErr(null);
    setActionMsg(null);
    try {
      const today = new Date();
      const start = today.toISOString().slice(0, 10);
      const endDate = new Date(today.getTime() + rec.campaignDurationDays * 86400000)
        .toISOString()
        .slice(0, 10);

      await promotionsApi.create({
        campaignName: rec.campaignName,
        productId: rec.productId,
        targetSegment: rec.targetSegment,
        region: rec.region,
        discountPercentage: rec.recommendedDiscount,
        startDate: start,
        endDate,
        status: 'PENDING_APPROVAL',
        explanation: rec.explanation,
      });
      setActionMsg(`Campaign "${rec.campaignName}" submitted to Campaign History for approval.`);
    } catch (err) {
      setActionErr(extractErrorMessage(err));
    } finally {
      setCreatingId(null);
    }
  };

  const handleSimulate = (rec) => {
    navigate('/simulator', {
      state: {
        productId: rec.productId,
        targetSegment: rec.targetSegment,
        region: rec.region,
        discountPercentage: rec.recommendedDiscount > 0 ? rec.recommendedDiscount : 15,
        campaignDurationDays: rec.campaignDurationDays,
      },
    });
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">AI Promotion Recommendation Engine</h2>
          <p className="text-sm text-slate-500 mt-0.5">
            Automatically aligns customer segments, product margins, regional demand, and live store inventory.
          </p>
        </div>
        <button
          onClick={reload}
          className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium bg-white border border-slate-200 text-slate-700 hover:bg-slate-100 self-start"
        >
          <RefreshCw className="w-4 h-4" />
          Recalculate
        </button>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-xl border border-slate-200 p-4 shadow-sm grid grid-cols-1 md:grid-cols-3 gap-4">
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Region</label>
          <select
            value={region}
            onChange={(e) => setRegion(e.target.value)}
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
          >
            <option value="ALL">All Regions</option>
            {REGIONS.map((r) => (
              <option key={r} value={r}>
                {r}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Target Segment</label>
          <select
            value={segment}
            onChange={(e) => setSegment(e.target.value)}
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
          >
            <option value="ALL">Auto-Matched Segment</option>
            {CUSTOMER_SEGMENTS.map((s) => (
              <option key={s.value} value={s.value}>
                {s.label}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Business Scenario</label>
          <select
            value={scenario}
            onChange={(e) => setScenario(e.target.value)}
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
          >
            {SCENARIOS.map((sc) => (
              <option key={sc.value} value={sc.value}>
                {sc.label}
              </option>
            ))}
          </select>
        </div>
      </div>

      {actionMsg && (
        <div className="bg-emerald-50 border border-emerald-200 rounded-xl p-4 flex items-center justify-between gap-3 text-emerald-800">
          <div className="flex items-center gap-2 text-sm font-medium">
            <CheckCircle2 className="w-4 h-4 text-emerald-600" />
            <span>{actionMsg}</span>
          </div>
          <button
            onClick={() => navigate('/campaigns')}
            className="text-xs font-semibold text-emerald-700 underline"
          >
            View Campaigns
          </button>
        </div>
      )}

      <ErrorBanner error={error || actionErr} onRetry={reload} />

      {loading ? (
        <LoadingState message="Running integrated decision engine across inventory & segments..." />
      ) : (
        <div className="grid grid-cols-1 gap-4">
          {(recommendations || []).map((rec) => (
            <div
              key={rec.id}
              className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm hover:border-indigo-200 transition-colors"
            >
              <div className="flex flex-col lg:flex-row lg:items-start lg:justify-between gap-4">
                <div className="space-y-2 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Sparkles className="w-4 h-4 text-indigo-600" />
                    <h3 className="text-base font-bold text-slate-900">{rec.campaignName}</h3>
                    <StatusBadge value={rec.riskLevel} label={`Risk: ${rec.riskLevel}`} />
                    <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-slate-100 text-slate-700">
                      {scenarioLabel(rec.scenarioType)}
                    </span>
                  </div>

                  <p className="text-xs text-slate-500">
                    Product: <span className="font-semibold text-slate-800">{rec.productName}</span> ({rec.category}) ·
                    Store: <span className="font-semibold text-slate-800">{rec.storeName}</span> ({rec.region}) ·
                    Segment: <span className="font-semibold text-indigo-700">{rec.targetSegmentDisplay}</span>
                  </p>

                  <p className="text-sm text-slate-700 bg-slate-50 border border-slate-200/80 rounded-lg p-3 leading-relaxed">
                    {rec.explanation}
                  </p>
                </div>

                <div className="lg:w-80 shrink-0 bg-slate-50 rounded-xl border border-slate-200 p-4 space-y-3">
                  <div className="grid grid-cols-2 gap-3 text-xs">
                    <div>
                      <p className="text-slate-500">Discount / Duration</p>
                      <p className="font-bold text-slate-900 text-sm">
                        {rec.recommendedDiscount}% · {rec.campaignDurationDays}d
                      </p>
                    </div>
                    <div>
                      <p className="text-slate-500">Stock vs Demand</p>
                      <p className="font-bold text-slate-900 text-sm">
                        {rec.availableStock} / {rec.estimatedDemand} units
                      </p>
                    </div>
                    <div>
                      <p className="text-slate-500">Achievable Sales</p>
                      <p className="font-bold text-slate-900 text-sm">{rec.achievableUnitsSold} units</p>
                    </div>
                    <div>
                      <p className="text-slate-500">Est. Revenue</p>
                      <p className="font-bold text-slate-900 text-sm">{formatCurrency(rec.estimatedRevenue)}</p>
                    </div>
                    <div>
                      <p className="text-slate-500">Est. Gross Profit</p>
                      <p className={`font-bold text-sm ${rec.estimatedProfit > 0 ? 'text-emerald-700' : 'text-rose-600'}`}>
                        {formatCurrency(rec.estimatedProfit)}
                      </p>
                    </div>
                    <div>
                      <p className="text-slate-500">Profit Margin</p>
                      <p className={`font-bold text-sm ${rec.profitMarginPercent >= 12 ? 'text-emerald-700' : 'text-rose-600'}`}>
                        {formatPercent(rec.profitMarginPercent)}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-2 pt-1">
                    <button
                      onClick={() => handleSimulate(rec)}
                      className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold border border-slate-300 bg-white text-slate-700 hover:bg-slate-100"
                    >
                      <SlidersHorizontal className="w-3.5 h-3.5" />
                      Simulate
                    </button>
                    <button
                      onClick={() => handleLaunchCampaign(rec)}
                      disabled={!rec.feasible || creatingId === rec.id}
                      className={`flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold text-white ${
                        rec.feasible
                          ? 'bg-indigo-600 hover:bg-indigo-700'
                          : 'bg-slate-300 cursor-not-allowed'
                      }`}
                    >
                      <Rocket className="w-3.5 h-3.5" />
                      {creatingId === rec.id ? 'Creating...' : rec.feasible ? 'Create Campaign' : 'Blocked'}
                    </button>
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
