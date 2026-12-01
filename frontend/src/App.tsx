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
import { OrdersPage } from './pages/orders/OrdersPage';
import { CatalogPage } from './pages/catalog/CatalogPage';
import { MechanicsPage } from './pages/mechanics/MechanicsPage';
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
                <div className="text-center">
                  <h1 className="text-3xl font-bold text-gray-900 dark:text-white">
                    Bienvenido al Dashboard
                  </h1>
                  <p className="text-gray-600 dark:text-gray-400 mt-2">
                    Sistema de gestión para taller mecánico JS Carrera
                  </p>
                </div>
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

        <Route path="/app/*" element={<AppHome />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  );
}
