import { useState } from 'react';
import { Users, Search, Sparkles, ChevronRight } from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { analyticsApi, customersApi, extractErrorMessage } from '../services/api';
import { useApi } from '../hooks/useApi';
import Modal from '../components/Modal';
import { ErrorBanner, LoadingState } from '../components/FeedbackStates';
import {
  CUSTOMER_SEGMENTS,
  formatCurrency,
  formatDate,
  formatDateTime,
  formatPercent,
} from '../utils/formatters';

export default function CustomersPage() {
  const [segmentFilter, setSegmentFilter] = useState('ALL');
  const [search, setSearch] = useState('');
  const [detailData, setDetailData] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState(null);

  const analyticsReq = useApi(() => analyticsApi.getCustomers(), []);
  const customersReq = useApi(
    () =>
      customersApi.getAll({
        segment: segmentFilter === 'ALL' ? undefined : segmentFilter,
        search: search || undefined,
      }),
    [segmentFilter, search]
  );

  const openCustomerDetail = async (id) => {
    setDetailLoading(true);
    setDetailError(null);
    try {
      const res = await customersApi.getById(id);
      setDetailData(res);
    } catch (err) {
      setDetailError(extractErrorMessage(err));
    } finally {
      setDetailLoading(false);
    }
  };

  const analytics = analyticsReq.data;
  const segments = analytics?.segments || [];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Customer Intelligence &amp; RFM Segmentation</h2>
          <p className="text-sm text-slate-500 mt-0.5">
            Behavioral clustering computed directly from transaction history (Recency, Frequency, Monetary &amp; Discount Sensitivity).
          </p>
        </div>
        {analytics && (
          <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-indigo-50 text-indigo-700 border border-indigo-200 self-start">
            <Sparkles className="w-3.5 h-3.5" />
            {analytics.clusteringMethod}
          </span>
        )}
      </div>

      <ErrorBanner error={analyticsReq.error || customersReq.error || detailError} />

      {analyticsReq.loading ? (
        <LoadingState message="Analyzing customer RFM clusters..." />
      ) : (
        <>
          {/* Segment Summary Cards */}
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
            {segments.map((seg) => (
              <button
                key={seg.segment}
                onClick={() =>
                  setSegmentFilter(segmentFilter === seg.segment ? 'ALL' : seg.segment)
                }
                className={`text-left bg-white rounded-xl border p-4 shadow-sm transition-colors ${
                  segmentFilter === seg.segment
                    ? 'border-indigo-500 ring-2 ring-indigo-100'
                    : 'border-slate-200 hover:border-indigo-200'
                }`}
              >
                <div className="flex items-center justify-between">
                  <span className="text-sm font-bold text-slate-900">{seg.displayName}</span>
                  <span className="px-2 py-0.5 rounded-full text-xs font-semibold bg-indigo-50 text-indigo-700">
                    {seg.customerCount} ({formatPercent(seg.percentage)})
                  </span>
                </div>
                <p className="text-xs text-slate-500 mt-1 line-clamp-2">{seg.description}</p>
                <div className="grid grid-cols-3 gap-2 mt-3 pt-3 border-t border-slate-100 text-xs">
                  <div>
                    <p className="text-slate-400">Avg Spend</p>
                    <p className="font-semibold text-slate-900">{formatCurrency(seg.averageSpending)}</p>
                  </div>
                  <div>
                    <p className="text-slate-400">Freq/mo</p>
                    <p className="font-semibold text-slate-900">{seg.purchaseFrequency}x</p>
                  </div>
                  <div>
                    <p className="text-slate-400">Disc. Sens</p>
                    <p className="font-semibold text-slate-900">{Math.round(seg.averageDiscountSensitivity * 100)}%</p>
                  </div>
                </div>
                <p className="mt-2 text-[11px] text-indigo-700 font-medium">
                  Top Categories: {(seg.preferredCategories || []).join(', ') || 'General'}
                </p>
              </button>
            ))}
          </div>

          {/* Segment Chart */}
          <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
            <h3 className="text-base font-semibold text-slate-900 mb-4">Average Customer Spend by Segment</h3>
            <div className="h-60">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={segments}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="displayName" tick={{ fontSize: 11, fill: '#475569' }} />
                  <YAxis tick={{ fontSize: 12, fill: '#64748b' }} />
                  <Tooltip formatter={(val) => formatCurrency(val)} />
                  <Bar dataKey="averageSpending" name="Average Total Spend" fill="#4f46e5" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          {/* Customer Search & Table */}
          <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
            <div className="p-4 border-b border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <Users className="w-4 h-4 text-indigo-600" />
                <h3 className="text-sm font-semibold text-slate-900">
                  Customer Profiles ({(customersReq.data || []).length})
                </h3>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <div className="relative">
                  <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="text"
                    placeholder="Search name, region, category..."
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    className="pl-9 pr-3 py-1.5 text-sm rounded-lg border border-slate-300"
                  />
                </div>
                <select
                  value={segmentFilter}
                  onChange={(e) => setSegmentFilter(e.target.value)}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm bg-white"
                >
                  <option value="ALL">All Segments</option>
                  {CUSTOMER_SEGMENTS.map((s) => (
                    <option key={s.value} value={s.value}>{s.label}</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
                  <tr>
                    <th className="py-3 px-4">Customer</th>
                    <th className="py-3 px-4">Region</th>
                    <th className="py-3 px-4">Segment</th>
                    <th className="py-3 px-4">Recency</th>
                    <th className="py-3 px-4">Orders</th>
                    <th className="py-3 px-4">Monetary</th>
                    <th className="py-3 px-4">AOV</th>
                    <th className="py-3 px-4">Disc. Sensitivity</th>
                    <th className="py-3 px-4">Preferred Categories</th>
                    <th className="py-3 px-4 text-right">Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {(customersReq.data || []).map((c) => (
                    <tr
                      key={c.id}
                      onClick={() => openCustomerDetail(c.id)}
                      className="hover:bg-slate-50 cursor-pointer"
                    >
                      <td className="py-3 px-4">
                        <p className="font-semibold text-slate-900">{c.name}</p>
                        <p className="text-slate-500">{c.email}</p>
                      </td>
                      <td className="py-3 px-4 text-slate-700">{c.region}</td>
                      <td className="py-3 px-4">
                        <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-indigo-50 text-indigo-700">
                          {c.segmentDisplayName}
                        </span>
                      </td>
                      <td className="py-3 px-4 text-slate-700">{c.recencyDays}d ago</td>
                      <td className="py-3 px-4 font-medium">{c.frequency}</td>
                      <td className="py-3 px-4 font-semibold text-slate-900">{formatCurrency(c.monetaryValue)}</td>
                      <td className="py-3 px-4 text-slate-700">{formatCurrency(c.averageOrderValue)}</td>
                      <td className="py-3 px-4">
                        <span className="font-semibold">{c.discountSensitivityLabel}</span> ({Math.round(c.discountSensitivity * 100)}%)
                      </td>
                      <td className="py-3 px-4 text-slate-600">{(c.preferredCategories || []).join(', ')}</td>
                      <td className="py-3 px-4 text-right">
                        <ChevronRight className="w-4 h-4 text-slate-400 inline" />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {/* Customer Detail Modal */}
      <Modal
        open={Boolean(detailData) || detailLoading}
        onClose={() => setDetailData(null)}
        title={detailData?.customer?.name || 'Loading Customer Profile...'}
        subtitle={detailData ? `${detailData.customer.segmentDisplayName} · ${detailData.customer.region}` : ''}
        maxWidth="max-w-2xl"
      >
        {detailLoading ? (
          <LoadingState message="Fetching transaction history..." />
        ) : detailData ? (
          <div className="space-y-4 text-xs">
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-slate-50 p-4 rounded-xl border border-slate-200">
              <div>
                <p className="text-slate-500">Total Spend</p>
                <p className="font-bold text-slate-900 text-sm">{formatCurrency(detailData.customer.monetaryValue)}</p>
              </div>
              <div>
                <p className="text-slate-500">Orders / AOV</p>
                <p className="font-bold text-slate-900 text-sm">
                  {detailData.customer.frequency} · {formatCurrency(detailData.customer.averageOrderValue)}
                </p>
              </div>
              <div>
                <p className="text-slate-500">Last Purchase</p>
                <p className="font-bold text-slate-900 text-sm">{formatDate(detailData.customer.lastPurchaseDate)}</p>
              </div>
              <div>
                <p className="text-slate-500">Discount Sensitivity</p>
                <p className="font-bold text-indigo-700 text-sm">
                  {detailData.customer.discountSensitivityLabel} ({Math.round(detailData.customer.discountSensitivity * 100)}%)
                </p>
              </div>
            </div>

            <div>
              <p className="font-semibold text-slate-700 mb-1.5">Recommended Products by Category Affinity</p>
              <div className="flex flex-wrap gap-2">
                {(detailData.recommendedProducts || []).map((prod) => (
                  <span key={prod} className="px-2.5 py-1 rounded-lg bg-indigo-50 text-indigo-700 font-medium border border-indigo-200">
                    {prod}
                  </span>
                ))}
              </div>
            </div>

            <div>
              <p className="font-semibold text-slate-700 mb-1.5">Recent Purchase History</p>
              <div className="max-h-60 overflow-y-auto border border-slate-200 rounded-lg">
                <table className="w-full text-left">
                  <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
                    <tr>
                      <th className="py-2 px-3">Date</th>
                      <th className="py-2 px-3">Product</th>
                      <th className="py-2 px-3">Qty</th>
                      <th className="py-2 px-3">Discount</th>
                      <th className="py-2 px-3">Total</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {(detailData.recentTransactions || []).slice(0, 12).map((tx) => (
                      <tr key={tx.id}>
                        <td className="py-2 px-3 text-slate-500">{formatDateTime(tx.transactionDate)}</td>
                        <td className="py-2 px-3 font-medium text-slate-900">{tx.productName}</td>
                        <td className="py-2 px-3">{tx.quantity}</td>
                        <td className="py-2 px-3">{tx.discountPercent}%</td>
                        <td className="py-2 px-3 font-semibold">{formatCurrency(tx.totalAmount)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        ) : null}
      </Modal>
    </div>
  );
}
