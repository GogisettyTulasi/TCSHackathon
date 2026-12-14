import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import DashboardLayout from './layouts/DashboardLayout';
import OverviewPage from './pages/OverviewPage';
import PromotionsPage from './pages/PromotionsPage';
import SimulatorPage from './pages/SimulatorPage';
import InventoryPage from './pages/InventoryPage';
import CampaignsPage from './pages/CampaignsPage';
import CustomersPage from './pages/CustomersPage';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<DashboardLayout />}>
          <Route index element={<OverviewPage />} />
          <Route path="promotions" element={<PromotionsPage />} />
          <Route path="simulator" element={<SimulatorPage />} />
          <Route path="inventory" element={<InventoryPage />} />
          <Route path="campaigns" element={<CampaignsPage />} />
          <Route path="customers" element={<CustomersPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
