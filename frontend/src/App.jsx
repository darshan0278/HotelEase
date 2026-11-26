import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import CustomerLayout from '../layouts/CustomerLayout';
import AdminLayout from '../layouts/AdminLayout';
import PublicRoutes from './routes/PublicRoutes';
import CustomerRoutes from './routes/CustomerRoutes';
import AdminRoutes from './routes/AdminRoutes';

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <div className="app">
          <Routes>
            <Route path="/public/*" element={<>PublicRoutes /></> />
            <Route path="/customer/*" element={<>{/* Check authentication */}
              <Navigate to="/login" /> : (
                <CustomerLayout>
                  <CustomerRoutes />
                </CustomerLayout>
              )}
            />}
            <Route path="/admin/*" element={<>{/* Check authentication */}
              <Navigate to="/login" /> : (
                <AdminLayout>
                  <AdminRoutes />
                </AdminLayout>
              )}
            />}
          </Routes>
        </div>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;