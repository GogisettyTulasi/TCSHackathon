import { useState } from 'react';
import {
  Plus,
  Search,
  Edit3,
  PackagePlus,
  AlertTriangle,
  History,
  Boxes,
  RefreshCw,
} from 'lucide-react';
import { inventoryApi, productsApi, extractErrorMessage } from '../services/api';
import { useApi } from '../hooks/useApi';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { ErrorBanner, LoadingState } from '../components/FeedbackStates';
import {
  PRODUCT_CATEGORIES,
  REGIONS,
  formatCurrency,
  formatDateTime,
  formatPercent,
} from '../utils/formatters';

export default function InventoryPage() {
  const [tab, setTab] = useState('stock');
  const [region, setRegion] = useState('ALL');
  const [status, setStatus] = useState('ALL');
  const [category, setCategory] = useState('ALL');
  const [search, setSearch] = useState('');
  const [actionError, setActionError] = useState(null);

  const inventoryReq = useApi(
    () =>
      inventoryApi.getAll({
        region: region === 'ALL' ? undefined : region,
        status: status === 'ALL' ? undefined : status,
        category: category === 'ALL' ? undefined : category,
        search: search || undefined,
      }),
    [region, status, category, search]
  );
  const alertsReq = useApi(() => inventoryApi.getAlerts(), []);
  const historyReq = useApi(() => inventoryApi.getHistory(), []);
  const productsReq = useApi(() => productsApi.getAll(), []);
  const storesReq = useApi(() => inventoryApi.getStores(), []);

  // Modals state
  const [stockModal, setStockModal] = useState(null);
  const [stockForm, setStockForm] = useState({ currentStock: 0, reorderLevel: 25, reason: '' });

  const [addStockOpen, setAddStockOpen] = useState(false);
  const [addStockForm, setAddStockForm] = useState({
    productId: '',
    storeId: '',
    currentStock: 40,
    reorderLevel: 25,
    maxOptimalStock: 120,
    reason: 'Regional warehouse replenishment',
  });

  const [productModalOpen, setProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState(null);
  const [productForm, setProductForm] = useState({
    sku: '',
    name: '',
    category: 'Electronics',
    brand: '',
    unitCost: '',
    sellingPrice: '',
    baseMonthlyDemand: 60,
    description: '',
  });

  const refreshAll = () => {
    inventoryReq.reload();
    alertsReq.reload();
    historyReq.reload();
    productsReq.reload();
  };

  const openStockModal = (inv) => {
    setActionError(null);
    setStockModal(inv);
    setStockForm({
      currentStock: inv.currentStock,
      reorderLevel: inv.reorderLevel,
      reason: 'Manual stock adjustment',
    });
  };

  const submitStockUpdate = async (e) => {
    e.preventDefault();
    if (!stockModal) return;
    setActionError(null);
    try {
      await inventoryApi.update(stockModal.id, {
        currentStock: Number(stockForm.currentStock),
        reorderLevel: Number(stockForm.reorderLevel),
        reason: stockForm.reason,
      });
      setStockModal(null);
      refreshAll();
    } catch (err) {
      setActionError(extractErrorMessage(err));
    }
  };

  const submitAddStock = async (e) => {
    e.preventDefault();
    setActionError(null);
    try {
      await inventoryApi.create({
        productId: Number(addStockForm.productId),
        storeId: Number(addStockForm.storeId),
        currentStock: Number(addStockForm.currentStock),
        reorderLevel: Number(addStockForm.reorderLevel),
        maxOptimalStock: Number(addStockForm.maxOptimalStock),
        reason: addStockForm.reason,
      });
      setAddStockOpen(false);
      refreshAll();
    } catch (err) {
      setActionError(extractErrorMessage(err));
    }
  };

  const openNewProduct = () => {
    setActionError(null);
    setEditingProduct(null);
    setProductForm({
      sku: '',
      name: '',
      category: 'Electronics',
      brand: '',
      unitCost: '',
      sellingPrice: '',
      baseMonthlyDemand: 60,
      description: '',
    });
    setProductModalOpen(true);
  };

  const openEditProduct = (p) => {
    setActionError(null);
    setEditingProduct(p);
    setProductForm({
      sku: p.sku,
      name: p.name,
      category: p.category,
      brand: p.brand,
      unitCost: p.unitCost,
      sellingPrice: p.sellingPrice,
      baseMonthlyDemand: p.baseMonthlyDemand,
      description: p.description || '',
    });
    setProductModalOpen(true);
  };

  const submitProduct = async (e) => {
    e.preventDefault();
    setActionError(null);
    try {
      const payload = {
        ...productForm,
        unitCost: Number(productForm.unitCost),
        sellingPrice: Number(productForm.sellingPrice),
        baseMonthlyDemand: Number(productForm.baseMonthlyDemand),
      };
      if (editingProduct) {
        await productsApi.update(editingProduct.id, payload);
      } else {
        await productsApi.create(payload);
      }
      setProductModalOpen(false);
      refreshAll();
    } catch (err) {
      setActionError(extractErrorMessage(err));
    }
  };

  const alerts = alertsReq.data || [];
  const criticalCount = alerts.filter((a) => a.stockStatus === 'OUT_OF_STOCK').length;
  const lowCount = alerts.filter((a) => a.stockStatus === 'LOW_STOCK').length;
  const overCount = alerts.filter((a) => a.stockStatus === 'OVERSTOCKED').length;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Inventory &amp; Catalog Management</h2>
          <p className="text-sm text-slate-500 mt-0.5">
            Track multi-region stock levels, reorder alerts, and catalog margins. Stock edits update promotion recommendations live.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <button
            onClick={() => {
              const firstProd = productsReq.data?.[0]?.id || '';
              const firstStore = storesReq.data?.[0]?.id || '';
              setAddStockForm((prev) => ({
                ...prev,
                productId: prev.productId || firstProd,
                storeId: prev.storeId || firstStore,
              }));
              setAddStockOpen(true);
            }}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-sm font-semibold border border-slate-300 bg-white text-slate-700 hover:bg-slate-100"
          >
            <PackagePlus className="w-4 h-4" />
            Add / Restock
          </button>
          <button
            onClick={openNewProduct}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-sm font-semibold bg-indigo-600 text-white hover:bg-indigo-700"
          >
            <Plus className="w-4 h-4" />
            Add Product
          </button>
        </div>
      </div>

      {/* Alert Summary Bar */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="bg-rose-50 border border-rose-200 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-rose-700 uppercase">Out-of-Stock Alerts</p>
            <p className="text-2xl font-bold text-rose-900 mt-1">{criticalCount}</p>
          </div>
          <AlertTriangle className="w-6 h-6 text-rose-600" />
        </div>
        <div className="bg-amber-50 border border-amber-200 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-amber-700 uppercase">Low-Stock Alerts</p>
            <p className="text-2xl font-bold text-amber-900 mt-1">{lowCount}</p>
          </div>
          <AlertTriangle className="w-6 h-6 text-amber-600" />
        </div>
        <div className="bg-indigo-50 border border-indigo-200 rounded-xl p-4 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-indigo-700 uppercase">Overstocked SKUs</p>
            <p className="text-2xl font-bold text-indigo-900 mt-1">{overCount}</p>
          </div>
          <Boxes className="w-6 h-6 text-indigo-600" />
        </div>
      </div>

      <ErrorBanner error={inventoryReq.error || actionError} onRetry={refreshAll} />

      {/* Tabs */}
      <div className="flex items-center gap-2 border-b border-slate-200">
        {[
          { id: 'stock', label: 'Store Inventory', icon: Boxes },
          { id: 'products', label: 'Product Catalog', icon: PackagePlus },
          { id: 'history', label: 'Transaction History', icon: History },
        ].map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            onClick={() => setTab(id)}
            className={`inline-flex items-center gap-2 px-4 py-2.5 text-sm font-semibold border-b-2 -mb-px transition-colors ${
              tab === id
                ? 'border-indigo-600 text-indigo-600'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            <Icon className="w-4 h-4" />
            {label}
          </button>
        ))}
      </div>

      {tab === 'stock' && (
        <>
          <div className="bg-white rounded-xl border border-slate-200 p-4 shadow-sm grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
            <div className="relative">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
              <input
                type="text"
                placeholder="Search SKU, product, store..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="w-full pl-9 pr-3 py-2 text-sm rounded-lg border border-slate-300"
              />
            </div>
            <select
              value={region}
              onChange={(e) => setRegion(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              <option value="ALL">All Regions</option>
              {REGIONS.map((r) => (
                <option key={r} value={r}>{r}</option>
              ))}
            </select>
            <select
              value={status}
              onChange={(e) => setStatus(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              <option value="ALL">All Stock Statuses</option>
              <option value="HEALTHY">Healthy</option>
              <option value="LOW_STOCK">Low Stock</option>
              <option value="OVERSTOCKED">Overstocked</option>
              <option value="OUT_OF_STOCK">Out of Stock</option>
            </select>
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              <option value="ALL">All Categories</option>
              {PRODUCT_CATEGORIES.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>

          {inventoryReq.loading ? (
            <LoadingState message="Loading store inventory..." />
          ) : (
            <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
                    <tr>
                      <th className="py-3 px-4">Product</th>
                      <th className="py-3 px-4">Store / Region</th>
                      <th className="py-3 px-4">Stock</th>
                      <th className="py-3 px-4">Reorder Lvl</th>
                      <th className="py-3 px-4">Est. Demand</th>
                      <th className="py-3 px-4">Margin</th>
                      <th className="py-3 px-4">Status</th>
                      <th className="py-3 px-4">AI Suggestion</th>
                      <th className="py-3 px-4 text-right">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {(inventoryReq.data || []).map((inv) => (
                      <tr key={inv.id} className="hover:bg-slate-50/80">
                        <td className="py-3 px-4">
                          <p className="font-semibold text-slate-900">{inv.productName}</p>
                          <p className="text-slate-500">{inv.sku} · {inv.category}</p>
                        </td>
                        <td className="py-3 px-4">
                          <p className="font-medium text-slate-800">{inv.storeName}</p>
                          <p className="text-slate-500">{inv.region}</p>
                        </td>
                        <td className="py-3 px-4 font-bold text-slate-900">{inv.currentStock}</td>
                        <td className="py-3 px-4 text-slate-600">{inv.reorderLevel}</td>
                        <td className="py-3 px-4 text-slate-600">{inv.estimatedDemand}/mo</td>
                        <td className="py-3 px-4 font-medium text-emerald-700">{formatPercent(inv.profitMarginPercent)}</td>
                        <td className="py-3 px-4">
                          <StatusBadge value={inv.stockStatus} />
                        </td>
                        <td className="py-3 px-4 text-slate-600 max-w-xs">{inv.reorderSuggestion}</td>
                        <td className="py-3 px-4 text-right">
                          <button
                            onClick={() => openStockModal(inv)}
                            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-semibold border border-slate-300 bg-white text-slate-700 hover:bg-slate-100"
                          >
                            <Edit3 className="w-3.5 h-3.5" />
                            Update
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}

      {tab === 'products' && (
        <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
                <tr>
                  <th className="py-3 px-4">SKU</th>
                  <th className="py-3 px-4">Product Name</th>
                  <th className="py-3 px-4">Category</th>
                  <th className="py-3 px-4">Brand</th>
                  <th className="py-3 px-4">Unit Cost</th>
                  <th className="py-3 px-4">Selling Price</th>
                  <th className="py-3 px-4">Margin</th>
                  <th className="py-3 px-4">Base Demand</th>
                  <th className="py-3 px-4 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {(productsReq.data || []).map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50/80">
                    <td className="py-3 px-4 font-mono text-slate-700">{p.sku}</td>
                    <td className="py-3 px-4 font-semibold text-slate-900">{p.name}</td>
                    <td className="py-3 px-4 text-slate-600">{p.category}</td>
                    <td className="py-3 px-4 text-slate-600">{p.brand}</td>
                    <td className="py-3 px-4">{formatCurrency(p.unitCost)}</td>
                    <td className="py-3 px-4 font-medium">{formatCurrency(p.sellingPrice)}</td>
                    <td className="py-3 px-4 font-semibold text-emerald-700">{formatPercent(p.profitMarginPercent)}</td>
                    <td className="py-3 px-4">{p.baseMonthlyDemand}/mo</td>
                    <td className="py-3 px-4 text-right">
                      <button
                        onClick={() => openEditProduct(p)}
                        className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-semibold border border-slate-300 text-slate-700 hover:bg-slate-100"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                        Edit
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'history' && (
        <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
          <div className="p-4 border-b border-slate-200 flex items-center justify-between">
            <h3 className="text-sm font-semibold text-slate-900">Recent Inventory Movements</h3>
            <button
              onClick={historyReq.reload}
              className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:underline"
            >
              <RefreshCw className="w-3.5 h-3.5" /> Refresh
            </button>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
                <tr>
                  <th className="py-3 px-4">Time</th>
                  <th className="py-3 px-4">Product</th>
                  <th className="py-3 px-4">Store</th>
                  <th className="py-3 px-4">Type</th>
                  <th className="py-3 px-4">Change</th>
                  <th className="py-3 px-4">Stock (Prev → New)</th>
                  <th className="py-3 px-4">Reason</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {(historyReq.data || []).map((tx) => (
                  <tr key={tx.id}>
                    <td className="py-3 px-4 text-slate-500">{formatDateTime(tx.timestamp)}</td>
                    <td className="py-3 px-4 font-semibold text-slate-900">{tx.productName}</td>
                    <td className="py-3 px-4 text-slate-600">{tx.storeName} ({tx.region})</td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded bg-slate-100 font-medium text-slate-700">
                        {tx.changeType}
                      </span>
                    </td>
                    <td className={`py-3 px-4 font-bold ${tx.quantityChange >= 0 ? 'text-emerald-700' : 'text-rose-600'}`}>
                      {tx.quantityChange >= 0 ? `+${tx.quantityChange}` : tx.quantityChange}
                    </td>
                    <td className="py-3 px-4 text-slate-700">{tx.previousStock} → {tx.newStock}</td>
                    <td className="py-3 px-4 text-slate-600">{tx.reason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Update Stock Modal */}
      <Modal
        open={Boolean(stockModal)}
        onClose={() => setStockModal(null)}
        title="Update Store Inventory"
        subtitle={stockModal ? `${stockModal.productName} · ${stockModal.storeName}` : ''}
      >
        <form onSubmit={submitStockUpdate} className="space-y-4">
          {actionError && <ErrorBanner error={actionError} />}
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">
              New Stock Quantity (minimum 0)
            </label>
            <input
              type="number"
              required
              value={stockForm.currentStock}
              onChange={(e) => setStockForm({ ...stockForm, currentStock: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Reorder Level</label>
            <input
              type="number"
              min="0"
              required
              value={stockForm.reorderLevel}
              onChange={(e) => setStockForm({ ...stockForm, reorderLevel: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Adjustment Reason</label>
            <input
              type="text"
              value={stockForm.reason}
              onChange={(e) => setStockForm({ ...stockForm, reason: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setStockModal(null)}
              className="px-4 py-2 rounded-lg text-sm font-medium border border-slate-300 text-slate-700"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-4 py-2 rounded-lg text-sm font-semibold bg-indigo-600 text-white hover:bg-indigo-700"
            >
              Save &amp; Recalculate
            </button>
          </div>
        </form>
      </Modal>

      {/* Add Stock Modal */}
      <Modal
        open={addStockOpen}
        onClose={() => setAddStockOpen(false)}
        title="Add / Restock Inventory"
        subtitle="Add units to a store location without ever allowing negative balances"
      >
        <form onSubmit={submitAddStock} className="space-y-4">
          {actionError && <ErrorBanner error={actionError} />}
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Product</label>
            <select
              value={addStockForm.productId}
              onChange={(e) => setAddStockForm({ ...addStockForm, productId: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              required
            >
              {(productsReq.data || []).map((p) => (
                <option key={p.id} value={p.id}>{p.name} ({p.sku})</option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Store</label>
            <select
              value={addStockForm.storeId}
              onChange={(e) => setAddStockForm({ ...addStockForm, storeId: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              required
            >
              {(storesReq.data || []).map((s) => (
                <option key={s.id} value={s.id}>{s.name} ({s.region})</option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Units to Add</label>
              <input
                type="number"
                min="0"
                required
                value={addStockForm.currentStock}
                onChange={(e) => setAddStockForm({ ...addStockForm, currentStock: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Reorder Level</label>
              <input
                type="number"
                min="0"
                required
                value={addStockForm.reorderLevel}
                onChange={(e) => setAddStockForm({ ...addStockForm, reorderLevel: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Reason</label>
            <input
              type="text"
              value={addStockForm.reason}
              onChange={(e) => setAddStockForm({ ...addStockForm, reason: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setAddStockOpen(false)} className="px-4 py-2 rounded-lg text-sm font-medium border border-slate-300">
              Cancel
            </button>
            <button type="submit" className="px-4 py-2 rounded-lg text-sm font-semibold bg-indigo-600 text-white hover:bg-indigo-700">
              Submit Restock
            </button>
          </div>
        </form>
      </Modal>

      {/* Add / Edit Product Modal */}
      <Modal
        open={productModalOpen}
        onClose={() => setProductModalOpen(false)}
        title={editingProduct ? 'Edit Product' : 'Add New Product'}
        subtitle="New products automatically initialize store inventory entries"
      >
        <form onSubmit={submitProduct} className="space-y-4">
          {actionError && <ErrorBanner error={actionError} />}
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">SKU</label>
              <input
                type="text"
                required
                disabled={Boolean(editingProduct)}
                value={productForm.sku}
                onChange={(e) => setProductForm({ ...productForm, sku: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm disabled:bg-slate-100"
                placeholder="ELEC-901"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Brand</label>
              <input
                type="text"
                required
                value={productForm.brand}
                onChange={(e) => setProductForm({ ...productForm, brand: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Product Name</label>
            <input
              type="text"
              required
              value={productForm.name}
              onChange={(e) => setProductForm({ ...productForm, name: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Category</label>
              <select
                value={productForm.category}
                onChange={(e) => setProductForm({ ...productForm, category: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                {PRODUCT_CATEGORIES.map((c) => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Base Monthly Demand</label>
              <input
                type="number"
                min="1"
                required
                value={productForm.baseMonthlyDemand}
                onChange={(e) => setProductForm({ ...productForm, baseMonthlyDemand: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Unit Cost ($)</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                required
                value={productForm.unitCost}
                onChange={(e) => setProductForm({ ...productForm, unitCost: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Selling Price ($)</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                required
                value={productForm.sellingPrice}
                onChange={(e) => setProductForm({ ...productForm, sellingPrice: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Description</label>
            <textarea
              rows="2"
              value={productForm.description}
              onChange={(e) => setProductForm({ ...productForm, description: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setProductModalOpen(false)} className="px-4 py-2 rounded-lg text-sm font-medium border border-slate-300">
              Cancel
            </button>
            <button type="submit" className="px-4 py-2 rounded-lg text-sm font-semibold bg-indigo-600 text-white hover:bg-indigo-700">
              {editingProduct ? 'Save Changes' : 'Create Product'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
