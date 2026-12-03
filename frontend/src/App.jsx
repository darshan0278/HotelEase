import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import LoadingSpinner from './components/common/LoadingSpinner';
import CustomerLayout from './layouts/CustomerLayout';
import AdminLayout from './layouts/AdminLayout';
import HotelList from './components/HotelList';
import { BookingDetails, CustomerProfile, HotelDetails, MyBookings, RoomDetails } from './pages/CustomerPages';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import DashboardPage from './pages/admin/DashboardPage';
import HotelsPage from './pages/admin/HotelsPage';
import RoomsPage from './pages/admin/RoomsPage';
import BookingsPage from './pages/admin/BookingsPage';
import CustomersPage from './pages/admin/CustomersPage';
import ReviewsPage from './pages/admin/ReviewsPage';

const ProtectedRoute = ({ children, requiredRole }) => {
  const { user, isAuthenticated, loading } = useAuth();

  if (loading) {
    return <LoadingSpinner />;
  }

  if (!isAuthenticated) {
    return <Navigate to={requiredRole === 'ADMIN' ? '/admin/login' : '/login'} replace />;
  }

  if (requiredRole && user?.role !== requiredRole) {
    return <Navigate to="/" replace />;
  }

  return children;
};

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <div className="app min-h-screen flex flex-col">
          <Routes>
            <Route element={<CustomerLayout />}>
              <Route path="/" element={<HotelList />} />
              <Route path="/hotels/:hotelId" element={<HotelDetails />} />
              <Route path="/hotels/:hotelId/rooms/:roomId" element={<RoomDetails />} />
              <Route path="/bookings" element={<ProtectedRoute requiredRole="CUSTOMER"><MyBookings /></ProtectedRoute>} />
              <Route path="/bookings/:bookingId" element={<ProtectedRoute requiredRole="CUSTOMER"><BookingDetails /></ProtectedRoute>} />
              <Route path="/profile" element={<ProtectedRoute requiredRole="CUSTOMER"><CustomerProfile /></ProtectedRoute>} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/admin/login" element={<LoginPage admin />} />
              <Route path="/register" element={<RegisterPage />} />
            </Route>

            <Route
              path="/admin"
              element={
                <ProtectedRoute requiredRole="ADMIN">
                  <AdminLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<DashboardPage />} />
              <Route path="reports" element={<DashboardPage />} />
              <Route path="hotels" element={<HotelsPage />} />
              <Route path="rooms" element={<RoomsPage />} />
              <Route path="bookings" element={<BookingsPage />} />
              <Route path="customers" element={<CustomersPage />} />
              <Route path="reviews" element={<ReviewsPage />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </div>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
