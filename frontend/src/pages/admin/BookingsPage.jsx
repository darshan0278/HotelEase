import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { api } from '../../services/api';
import { FaCheck, FaTimes } from 'react-icons/fa';

const BookingsPage = () => {
  const { isAuthenticated } = useAuth();
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [last, setLast] = useState(true);
  const [selectedBooking, setSelectedBooking] = useState(null);

  useEffect(() => {
    if (!isAuthenticated) return;

    const fetchBookings = async () => {
      try {
        const response = await api.bookings.list(page, 20, statusFilter);
        setBookings(response.data.content);
        setLast(response.data.last);
        setLoading(false);
      } catch (err) {
        setError('Failed to load bookings');
        setLoading(false);
      }
    };

    fetchBookings();
  }, [page, statusFilter, isAuthenticated]);

  const handleStatusUpdate = async (bookingId, newStatus) => {
    try {
      await api.bookings.updateStatus(bookingId, newStatus);
      setBookings(bookings.map(b =>
        b.id === bookingId ? { ...b, status: newStatus } : b
      ));
    } catch (err) {
      alert('Failed to update booking status');
    }
  };

  const handleCancel = async (bookingId) => {
    if (!window.confirm('Are you sure you want to cancel this booking?')) return;
    try {
      await api.bookings.cancel(bookingId, 'Cancelled by admin');
      setBookings(bookings.map(b =>
        b.id === bookingId ? { ...b, status: 'CANCELLED' } : b
      ));
    } catch (err) {
      alert('Failed to cancel booking');
    }
  };

  if (!isAuthenticated) {
    return <div className="text-center py-12 text-gray-500">Please login as admin</div>;
  }

  const statusOptions = [
    { value: '', label: 'All Status' },
    { value: 'PENDING', label: 'Pending' },
    { value: 'CONFIRMED', label: 'Confirmed' },
    { value: 'CANCELLED', label: 'Cancelled' },
    { value: 'COMPLETED', label: 'Completed' },
  ];

  const getStatusColor = (status) => {
    const colors = {
      PENDING: 'bg-yellow-100 text-yellow-800',
      CONFIRMED: 'bg-green-100 text-green-800',
      CANCELLED: 'bg-red-100 text-red-800',
      COMPLETED: 'bg-gray-100 text-gray-800',
    };
    return colors[status] || 'bg-gray-100 text-gray-800';
  };

  const filteredBookings = bookings.filter(b =>
    (!statusFilter || b.status === statusFilter) &&
    (!search ||
      b.bookingReference?.toLowerCase().includes(search.toLowerCase()) ||
      b.hotelName?.toLowerCase().includes(search.toLowerCase()) ||
      b.userEmail?.toLowerCase().includes(search.toLowerCase()))
  );

  if (!isAuthenticated) {
    return <div className="text-center py-12 text-gray-500">Please login as admin</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Booking Management</h1>
          <p className="text-gray-500">View and manage all bookings</p>
        </div>
      </div>

      <div className="bg-white rounded-lg shadow">
        <div className="p-4 border-b border-gray-200 flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div className="flex flex-wrap gap-2">
            <input
              type="text"
              placeholder="Search by booking ID, hotel, customer..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="w-full md:w-1/3 px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
            />
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
            >
              {statusOptions.map(opt => (
                <option key={opt.value} value={opt.value}>{opt.label}</option>
              ))}
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr className="text-left text-sm font-medium text-gray-500 uppercase tracking-wider">
                <th className="px-6 py-3">Booking ID</th>
                <th className="px-6 py-3">Customer</th>
                <th className="px-6 py-3">Hotel</th>
                <th className="px-6 py-3">Room</th>
                <th className="px-6 py-3">Dates</th>
                <th className="px-6 py-3">Amount</th>
                <th className="px-6 py-3">Status</th>
                <th className="px-6 py-3">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {filteredBookings.map((booking) => (
                <tr key={booking.id} className="hover:bg-gray-50">
                  <td className="px-6 py-4 font-mono text-sm text-gray-900">{booking.bookingReference}</td>
                  <td className="px-6 py-4">
                    <div className="font-medium">{booking.userEmail}</div>
                    <div className="text-sm text-gray-500">{booking.userFullName || ''}</div>
                  </td>
                  <td className="px-6 py-4 font-medium">{booking.hotelName}</td>
                  <td className="px-6 py-4 text-gray-500">{booking.roomType || ''}</td>
                  <td className="px-6 py-4 text-sm text-gray-500">
                    {booking.checkIn} - {booking.checkOut}
                  </td>
                  <td className="px-6 py-4 font-medium text-primary">{booking.totalPrice?.toLocaleString()}</td>
                  <td className="px-6 py-4">
                    <span className={`inline-flex px-2 py-1 text-xs font-semibold rounded-full ${getStatusColor(booking.status)}`}>
                      {booking.status}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center space-x-2">
                      {booking.status === 'PENDING' && (
                        <>
                          <button
                            onClick={() => handleStatusUpdate(booking.id, 'CONFIRMED')}
                            className="text-green-600 hover:text-green-800 text-sm font-medium"
                          >
                            <FaCheck className="mr-1" /> Confirm
                          </button>
                          <button
                            onClick={() => handleStatusUpdate(booking.id, 'REJECTED')}
                            className="text-red-600 hover:text-red-800 text-sm font-medium ml-2"
                          >
                            <FaTimes className="mr-1" /> Reject
                          </button>
                        </>
                      )}
                      {booking.status === 'CONFIRMED' && (
                        <button className="text-green-700 text-sm" onClick={() => handleStatusUpdate(booking.id, 'COMPLETED')}>
                          Complete stay
                        </button>
                      )}
                      {booking.status === 'CONFIRMED' && (
                        <button
                          onClick={() => handleCancel(booking.id)}
                          className="text-red-600 hover:text-red-800 text-sm font-medium"
                        >
                          <FaTimes className="mr-1" /> Cancel
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {filteredBookings.length === 0 && !loading && (
          <div className="p-12 text-center text-gray-500">
            No bookings found matching your criteria.
          </div>
        )}

        <div className="px-6 py-4 border-t border-gray-200 flex items-center justify-between">
          <span className="text-sm text-gray-500">
            Showing {filteredBookings.length} of {bookings.length} bookings
          </span>
          <div className="flex space-x-2">
            <button
              onClick={() => setPage(page - 1)}
              disabled={page === 0}
              className="px-3 py-1 text-sm border border-gray-300 rounded hover:bg-gray-100 disabled:opacity-50"
            >
              Previous
            </button>
            <button
              onClick={() => setPage(page + 1)} disabled={last}
              className="px-3 py-1 text-sm border border-gray-300 rounded hover:bg-gray-100"
            >
              Next
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default BookingsPage;