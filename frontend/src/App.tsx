import { Route, Routes, Navigate } from 'react-router-dom';
import Home from './pages/Home';
import QrPortal from './pages/QrPortal';
import AppHome from './pages/AppHome';
import { AuthProvider } from './context/AuthContext';
import { LoginPage } from './pages/auth/LoginPage';
import { Layout } from './components/layout/Layout';
import { ProtectedRoute } from './components/auth/ProtectedRoute';
import { AdminUsersPage } from './pages/admin/AdminUsersPage';
import { CustomersPage } from './pages/customers/CustomersPage';
import { VehiclesPage } from './pages/vehicles/VehiclesPage';
import { VehicleCatalogAdminPage } from './pages/vehicles/VehicleCatalogAdminPage';
import { OrdersPage } from './pages/orders/OrdersPage';
import { CatalogPage } from './pages/catalog/CatalogPage';
import { MechanicsPage } from './pages/mechanics/MechanicsPage';
import { FinancePage } from './pages/finance/FinancePage';
import { DashboardPage } from './pages/dashboard/DashboardPage';
import { ReportsPage } from './pages/reports/ReportsPage';
import './tailwind.css';

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/qr/:publicId" element={<QrPortal />} />
        <Route path="/login" element={<LoginPage />} />
        
        {/* Protected routes */}
        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <Layout>
                <DashboardPage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route
          path="/reports"
          element={
            <ProtectedRoute requiredPermission="REPORT_READ">
              <Layout>
                <ReportsPage />
              </Layout>
            </ProtectedRoute>
          }
        />
        
        <Route
          path="/admin/users"
          element={
            <ProtectedRoute requiredPermission="USER_MANAGE">
              <Layout>
                <AdminUsersPage />
              </Layout>
            </ProtectedRoute>
          }
        />
        
        <Route
          path="/customers"
          element={
            <ProtectedRoute requiredPermission="CUSTOMER_READ">
              <Layout>
                <CustomersPage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route
          path="/vehicles/catalog"
          element={
            <ProtectedRoute requiredPermission="CATALOG_MANAGE">
              <Layout>
                <VehicleCatalogAdminPage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route
          path="/vehicles"
          element={
            <ProtectedRoute requiredPermission="VEHICLE_READ">
              <Layout>
                <VehiclesPage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route
          path="/orders"
          element={
            <ProtectedRoute requiredPermission="ORDER_READ_ALL">
              <Layout>
                <OrdersPage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route
          path="/catalog"
          element={
            <ProtectedRoute requiredPermission="CATALOG_MANAGE">
              <Layout>
                <CatalogPage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route
          path="/mechanics"
          element={
            <ProtectedRoute requiredPermission="MECHANIC_MANAGE">
              <Layout>
                <MechanicsPage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route
          path="/finance"
          element={
            <ProtectedRoute requiredPermission="FINANCE_READ">
              <Layout>
                <FinancePage />
              </Layout>
            </ProtectedRoute>
          }
        />

        <Route path="/app/*" element={<AppHome />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  );
}
