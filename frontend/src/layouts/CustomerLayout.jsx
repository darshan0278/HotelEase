import React from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/navbar/CustomerNavbar';
import Footer from '../components/layout/Footer';

const CustomerLayout = () => {
  const { user, isAuthenticated } = useAuth();
  const location = useLocation();

  return (
    <div className="min-h-screen bg-light">
      <Navbar />

      <div className="container-fluid py-4">
        <Outlet />
      </div>

      <Footer />
    </div>
  );
};

export default CustomerLayout;