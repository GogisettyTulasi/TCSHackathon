import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

export function extractErrorMessage(err) {
  return (
    err?.response?.data?.message ||
    err?.response?.data?.error ||
    err?.message ||
    'Unexpected API communication error'
  );
}

export const analyticsApi = {
  getOverview: () => apiClient.get('/analytics/overview').then((r) => r.data),
  getSales: () => apiClient.get('/analytics/sales').then((r) => r.data),
  getInventory: () => apiClient.get('/analytics/inventory').then((r) => r.data),
  getCustomers: () => apiClient.get('/analytics/customers').then((r) => r.data),
};

export const customersApi = {
  getAll: (params = {}) => apiClient.get('/customers', { params }).then((r) => r.data),
  getSegments: () => apiClient.get('/customers/segments').then((r) => r.data),
  getById: (id) => apiClient.get(`/customers/${id}`).then((r) => r.data),
};

export const productsApi = {
  getAll: (params = {}) => apiClient.get('/products', { params }).then((r) => r.data),
  create: (payload) => apiClient.post('/products', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/products/${id}`, payload).then((r) => r.data),
};

export const inventoryApi = {
  getAll: (params = {}) => apiClient.get('/inventory', { params }).then((r) => r.data),
  create: (payload) => apiClient.post('/inventory', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/inventory/${id}`, payload).then((r) => r.data),
  getAlerts: () => apiClient.get('/inventory/alerts').then((r) => r.data),
  getHistory: () => apiClient.get('/inventory/history').then((r) => r.data),
  getStores: () => apiClient.get('/inventory/stores').then((r) => r.data),
};

export const promotionsApi = {
  getRecommendations: (params = {}) =>
    apiClient.get('/promotions/recommendations', { params }).then((r) => r.data),
  simulate: (payload) => apiClient.post('/promotions/simulate', payload).then((r) => r.data),
  getAll: () => apiClient.get('/promotions').then((r) => r.data),
  create: (payload) => apiClient.post('/promotions', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/promotions/${id}`, payload).then((r) => r.data),
  approve: (id) => apiClient.post(`/promotions/${id}/approve`).then((r) => r.data),
  reject: (id, reason) => apiClient.post(`/promotions/${id}/reject`, { reason }).then((r) => r.data),
};
