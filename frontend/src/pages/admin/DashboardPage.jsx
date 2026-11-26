import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { api } from '../../services/api';
import { DashboardStats } from '../../dto/response/DashboardStats';

const DashboardPage = () => {
  const { user, isAuthenticated } = useAuth();
  const [stats, setStats] = useState({
    totalHotels: 0,
    totalRooms: 0,
    totalCustomers: 0,
    totalBookings: 0,
    pendingBookings: 0,
    confirmedBookings: 0,
    revenue: 0,
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchStats = async () => {
      try {
        const response = await api.dashboard.getStats();
        setStats(response.data);
        setLoading(false);
      } catch (err) {
        setError('Failed to load dashboard statistics');
        setLoading(false);
      }
    };

    fetchStats();
  }, []);

  const formatNumber = (num) => {
    return new Intl.NumberFormat().format(num);
  };

  const formatCurrency = (amount) => {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      minimumFractionDigits: 0,
    }).format(amount);
  };

  const statsCards = [
    {
      title: 'Total Hotels',
      value: stats.totalHotels,
      icon: '🏨',
      color: 'bg-blue-500',
    },
    {
      title: 'Total Rooms',
      value: stats.totalRooms,
      icon: '🛏️',
      color: 'bg-green-500',
    },
    {
      title: 'Total Customers',
      value: stats.totalCustomers,
      icon: '👥',
      color: 'bg-purple-500',
    },
    {
      title: 'Total Bookings',
      value: stats.totalBookings,
      icon: '📅',
      color: 'bg-orange-500',
    },
    {
      title: 'Pending Bookings',
      value: stats.pendingBookings,
      icon: '⏳',
      color: 'bg-yellow-500',
    },
    {
      title: 'Confirmed Bookings',
      value: stats.confirmedBookings,
      icon: '✅',
      color: 'bg-green-600',
    },
    {
      title: 'Revenue',
      value: stats.revenue,
      icon: '💰',
      color: 'bg-indigo-500',
      isCurrency: true,
    },
  ];

  if (!isAuthenticated) {
    return (
      <div className="text-center py-12">
        <p className="text-gray-500">Please login as admin to access the dashboard</p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Dashboard</h1>
          <p className="text-gray-500">Welcome back, {user?.fullName || 'Admin'}</p>
        </div>
      </div>

      {error && (
        <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
          {[...Array(7)].map((_, i) => (
            <div key={i} className="bg-white rounded-lg shadow p-6 animate-pulse">
              <div className="h-4 bg-gray-200 rounded w-3/4 mb-2"></div>
              <div className="h-8 bg-gray-200 rounded w-1/2"></div>
            </div>
          ))}
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
          {statsCards.map((stat) => (
            <div key={stat.title} className="bg-white rounded-lg shadow p-6">
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-sm font-medium text-gray-500">{stat.title}</p>
                  <p className="text-2xl font-bold text-gray-900 mt-1">
                    {stat.isCurrency
                      ? new Intl.NumberFormat('en-IN', {
                          style: 'currency',
                          currency: 'INR',
                          minimumFractionDigits: 0,
                        }).format(stat.value)
                      : new Intl.NumberFormat().format(stat.value)}
                  </p>
                </div>
                <div className={`p-3 rounded-full ${stat.color}`}>
                  <span className="text-2xl">{stat.icon}</span>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      <div className="mt-8">
        <h2 className="text-xl font-semibold text-gray-900 mb-4">Quick Actions</h2>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <a
            href="/admin/hotels"
            className="bg-white rounded-lg shadow p-6 hover:shadow-md transition-shadow"
          >
            <h3 className="font-semibold text-gray-900 mb-1">Manage Hotels</h3>
            <p className="text-gray-500 text-sm">Add, edit or deactivate hotels</p>
          </a>
          <a
            href="/admin/bookings"
            className="bg-white rounded-lg shadow p-6 hover:shadow-md transition-shadow"
          >
            <h3 className="font-semibold text-gray-900 mb-1">Manage Bookings</h3>
            <p className="text-gray-500 text-sm">View and update booking statuses</p>
          </a>
          <a
            href="/admin/reviews"
            className="bg-white rounded-lg shadow p-6 hover:shadow-md transition-shadow"
          >
            <h3 className="font-semibold text-gray-900 mb-1">Moderate Reviews</h3>
            <p className="text-gray-500 text-sm">Approve or reject reviews</p>
          </a>
        </div>
      </div>
    </div>
  );
};

export default DashboardPage;