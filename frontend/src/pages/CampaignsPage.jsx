import { useState } from 'react';
import { Plus, Check, X, Eye, Edit3 } from 'lucide-react';
import { productsApi, promotionsApi, extractErrorMessage } from '../services/api';
import { useApi } from '../hooks/useApi';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { ErrorBanner, LoadingState } from '../components/FeedbackStates';
import {
  CUSTOMER_SEGMENTS,
  REGIONS,
  formatCurrency,
  formatDate,
  formatPercent,
} from '../utils/formatters';

const STATUS_TABS = ['ALL', 'DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'ACTIVE', 'COMPLETED', 'REJECTED'];

export default function CampaignsPage() {
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [actionError, setActionError] = useState(null);

  const campaignsReq = useApi(() => promotionsApi.getAll(), []);
  const productsReq = useApi(() => productsApi.getAll(), []);

  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [detailModal, setDetailModal] = useState(null);
  const [rejectModal, setRejectModal] = useState(null);
  const [rejectReason, setRejectReason] = useState('');

  const todayStr = new Date().toISOString().slice(0, 10);
  const twoWeeksStr = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10);

  const [form, setForm] = useState({
    campaignName: '',
    productId: '',
    targetSegment: 'LOYAL',
    region: 'North',
    discountPercentage: 15,
    startDate: todayStr,
    endDate: twoWeeksStr,
    status: 'PENDING_APPROVAL',
    explanation: '',
  });

  const openCreate = () => {
    setActionError(null);
    setEditing(null);
    setForm({
      campaignName: '',
      productId: productsReq.data?.[0]?.id || '',
      targetSegment: 'LOYAL',
      region: 'North',
      discountPercentage: 15,
      startDate: todayStr,
      endDate: twoWeeksStr,
      status: 'PENDING_APPROVAL',
      explanation: '',
    });
    setFormOpen(true);
  };

  const openEdit = (c) => {
    setActionError(null);
    setEditing(c);
    setForm({
      campaignName: c.campaignName,
      productId: c.productId,
      targetSegment: c.targetSegment,
      region: c.region,
      discountPercentage: c.discountPercentage,
      startDate: c.startDate,
      endDate: c.endDate,
      status: c.status,
      explanation: c.explanation || '',
    });
    setFormOpen(true);
  };

  const submitForm = async (e) => {
    e.preventDefault();
    setActionError(null);
    try {
      const payload = {
        ...form,
        productId: Number(form.productId),
        discountPercentage: Number(form.discountPercentage),
      };
      if (editing) {
        await promotionsApi.update(editing.id, payload);
      } else {
        await promotionsApi.create(payload);
      }
      setFormOpen(false);
      campaignsReq.reload();
    } catch (err) {
      setActionError(extractErrorMessage(err));
    }
  };

  const handleApprove = async (id) => {
    setActionError(null);
    try {
      await promotionsApi.approve(id);
      campaignsReq.reload();
    } catch (err) {
      setActionError(extractErrorMessage(err));
    }
  };

  const submitReject = async (e) => {
    e.preventDefault();
    if (!rejectModal) return;
    setActionError(null);
    try {
      await promotionsApi.reject(rejectModal.id, rejectReason);
      setRejectModal(null);
      setRejectReason('');
      campaignsReq.reload();
    } catch (err) {
      setActionError(extractErrorMessage(err));
    }
  };

  const filtered = (campaignsReq.data || []).filter(
    (c) => statusFilter === 'ALL' || c.status === statusFilter
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Campaign Management &amp; History</h2>
          <p className="text-sm text-slate-500 mt-0.5">
            Review predicted vs. actual performance, approve pending promotions, or manage drafts.
          </p>
        </div>
        <button
          onClick={openCreate}
          className="inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-semibold bg-indigo-600 text-white hover:bg-indigo-700 self-start"
        >
          <Plus className="w-4 h-4" />
          New Campaign
        </button>
      </div>

      {/* Status Filter Pills */}
      <div className="flex flex-wrap gap-2">
        {STATUS_TABS.map((st) => (
          <button
            key={st}
            onClick={() => setStatusFilter(st)}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold border transition-colors ${
              statusFilter === st
                ? 'bg-indigo-600 text-white border-indigo-600'
                : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-100'
            }`}
          >
            {st.replace(/_/g, ' ')}
          </button>
        ))}
      </div>

      <ErrorBanner error={campaignsReq.error || actionError} onRetry={campaignsReq.reload} />

      {campaignsReq.loading ? (
        <LoadingState message="Loading promotion campaigns..." />
      ) : (
        <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
                <tr>
                  <th className="py-3 px-4">Campaign</th>
                  <th className="py-3 px-4">Product &amp; Region</th>
                  <th className="py-3 px-4">Segment</th>
                  <th className="py-3 px-4">Discount</th>
                  <th className="py-3 px-4">Window</th>
                  <th className="py-3 px-4">Pred. Revenue / Profit</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filtered.map((c) => (
                  <tr key={c.id} className="hover:bg-slate-50/80">
                    <td className="py-3 px-4 font-semibold text-slate-900">{c.campaignName}</td>
                    <td className="py-3 px-4">
                      <p className="font-medium text-slate-800">{c.productName}</p>
                      <p className="text-slate-500">{c.region}</p>
                    </td>
                    <td className="py-3 px-4 text-slate-700">{c.targetSegmentDisplay}</td>
                    <td className="py-3 px-4 font-bold text-indigo-700">{c.discountPercentage}%</td>
                    <td className="py-3 px-4 text-slate-600">
                      {formatDate(c.startDate)} – {formatDate(c.endDate)}
                    </td>
                    <td className="py-3 px-4">
                      <p className="font-medium text-slate-900">{formatCurrency(c.predictedRevenue)}</p>
                      <p className={c.predictedProfit >= 0 ? 'text-emerald-700 font-semibold' : 'text-rose-600 font-semibold'}>
                        {formatCurrency(c.predictedProfit)} ({formatPercent(c.profitMarginPercent)})
                      </p>
                    </td>
                    <td className="py-3 px-4">
                      <StatusBadge value={c.status} />
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          onClick={() => setDetailModal(c)}
                          title="View Details"
                          className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100"
                        >
                          <Eye className="w-3.5 h-3.5" />
                        </button>
                        <button
                          onClick={() => openEdit(c)}
                          title="Edit Campaign"
                          className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100"
                        >
                          <Edit3 className="w-3.5 h-3.5" />
                        </button>
                        {(c.status === 'PENDING_APPROVAL' || c.status === 'DRAFT') && (
                          <>
                            <button
                              onClick={() => handleApprove(c.id)}
                              title="Approve"
                              className="p-1.5 rounded-lg bg-emerald-600 text-white hover:bg-emerald-700"
                            >
                              <Check className="w-3.5 h-3.5" />
                            </button>
                            <button
                              onClick={() => {
                                setRejectModal(c);
                                setRejectReason('');
                              }}
                              title="Reject"
                              className="p-1.5 rounded-lg bg-rose-600 text-white hover:bg-rose-700"
                            >
                              <X className="w-3.5 h-3.5" />
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Create / Edit Modal */}
      <Modal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        title={editing ? 'Edit Campaign' : 'Create Promotion Campaign'}
        subtitle="Predicted demand, revenue, and profit are recalculated automatically on save"
      >
        <form onSubmit={submitForm} className="space-y-4">
          {actionError && <ErrorBanner error={actionError} />}
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Campaign Name</label>
            <input
              type="text"
              required
              value={form.campaignName}
              onChange={(e) => setForm({ ...form, campaignName: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Product</label>
              <select
                value={form.productId}
                onChange={(e) => setForm({ ...form, productId: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
                required
              >
                {(productsReq.data || []).map((p) => (
                  <option key={p.id} value={p.id}>{p.name}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Target Segment</label>
              <select
                value={form.targetSegment}
                onChange={(e) => setForm({ ...form, targetSegment: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                {CUSTOMER_SEGMENTS.map((s) => (
                  <option key={s.value} value={s.value}>{s.label}</option>
                ))}
              </select>
            </div>
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Region</label>
              <select
                value={form.region}
                onChange={(e) => setForm({ ...form, region: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                {REGIONS.map((r) => (
                  <option key={r} value={r}>{r}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Discount (%)</label>
              <input
                type="number"
                min="0"
                max="80"
                step="0.5"
                required
                value={form.discountPercentage}
                onChange={(e) => setForm({ ...form, discountPercentage: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Initial Status</label>
              <select
                value={form.status}
                onChange={(e) => setForm({ ...form, status: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                <option value="DRAFT">DRAFT</option>
                <option value="PENDING_APPROVAL">PENDING APPROVAL</option>
              </select>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Start Date</label>
              <input
                type="date"
                required
                value={form.startDate}
                onChange={(e) => setForm({ ...form, startDate: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">End Date</label>
              <input
                type="date"
                required
                value={form.endDate}
                onChange={(e) => setForm({ ...form, endDate: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setFormOpen(false)} className="px-4 py-2 rounded-lg text-sm font-medium border border-slate-300">
              Cancel
            </button>
            <button type="submit" className="px-4 py-2 rounded-lg text-sm font-semibold bg-indigo-600 text-white hover:bg-indigo-700">
              {editing ? 'Update Campaign' : 'Create Campaign'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Details Modal */}
      <Modal
        open={Boolean(detailModal)}
        onClose={() => setDetailModal(null)}
        title={detailModal?.campaignName || 'Campaign Details'}
        subtitle={detailModal ? `${detailModal.productName} · ${detailModal.region}` : ''}
      >
        {detailModal && (
          <div className="space-y-4 text-sm">
            <div className="flex items-center gap-2">
              <StatusBadge value={detailModal.status} />
              <StatusBadge value={detailModal.riskLevel} label={`Risk: ${detailModal.riskLevel}`} />
            </div>
            <div className="grid grid-cols-2 gap-3 bg-slate-50 p-4 rounded-xl border border-slate-200 text-xs">
              <div>
                <p className="text-slate-500">Target Segment</p>
                <p className="font-semibold text-slate-900">{detailModal.targetSegmentDisplay}</p>
              </div>
              <div>
                <p className="text-slate-500">Discount</p>
                <p className="font-semibold text-slate-900">{detailModal.discountPercentage}%</p>
              </div>
              <div>
                <p className="text-slate-500">Predicted Demand / Achievable</p>
                <p className="font-semibold text-slate-900">
                  {detailModal.predictedDemand} / {detailModal.achievableUnits} units
                </p>
              </div>
              <div>
                <p className="text-slate-500">Predicted Revenue / Profit</p>
                <p className="font-semibold text-emerald-700">
                  {formatCurrency(detailModal.predictedRevenue)} / {formatCurrency(detailModal.predictedProfit)}
                </p>
              </div>
            </div>
            {detailModal.actualRevenue != null && (
              <div className="bg-emerald-50 border border-emerald-200 p-4 rounded-xl text-xs space-y-1">
                <p className="font-semibold text-emerald-900">Actual Recorded Performance</p>
                <p className="text-emerald-800">
                  Units Sold: {detailModal.actualUnitsSold} · Revenue: {formatCurrency(detailModal.actualRevenue)} ·
                  Profit: {formatCurrency(detailModal.actualProfit)} · ROI: {formatPercent(detailModal.roiPercent)}
                </p>
              </div>
            )}
            <div>
              <p className="text-xs font-semibold text-slate-600 mb-1">Decision Rationale</p>
              <p className="text-xs text-slate-700 leading-relaxed bg-slate-50 p-3 rounded-lg border border-slate-200">
                {detailModal.explanation}
              </p>
            </div>
            {detailModal.rejectionReason && (
              <div className="bg-rose-50 border border-rose-200 p-3 rounded-lg text-xs text-rose-800">
                <span className="font-semibold">Rejection Reason:</span> {detailModal.rejectionReason}
              </div>
            )}
          </div>
        )}
      </Modal>

      {/* Reject Modal */}
      <Modal
        open={Boolean(rejectModal)}
        onClose={() => setRejectModal(null)}
        title="Reject Campaign"
        subtitle={rejectModal?.campaignName}
      >
        <form onSubmit={submitReject} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Reason for Rejection</label>
            <textarea
              rows="3"
              required
              placeholder="e.g., Margin below threshold or conflicting regional stock allocation"
              value={rejectReason}
              onChange={(e) => setRejectReason(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setRejectModal(null)} className="px-4 py-2 rounded-lg text-sm font-medium border border-slate-300">
              Cancel
            </button>
            <button type="submit" className="px-4 py-2 rounded-lg text-sm font-semibold bg-rose-600 text-white hover:bg-rose-700">
              Confirm Rejection
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
