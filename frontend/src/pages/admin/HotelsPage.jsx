import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { api } from '../../services/api';
import { HotelResponse } from '../../dto/response/HotelResponse';
import { HotelRequest } from '../../dto/request/HotelRequest';
import { HotelCard } from '../../components/HotelCard';
import { Button } from 'react-bootstrap';
import { FormGroup, FormLabel, Row, Col, Input, Alert } from 'react-bootstrap';
import { FaPlus, FaEdit, FaTrash, FaSearch } from 'react-icons/fa';

const HotelsPage = () => {
  const { isAuthenticated } = useAuth();
  const [hotels, setHotels] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(1);
  const [showModal, setShowModal] = useState(false);
  const [editingHotel, setEditingHotel] = useState(null);

  const [formData, setFormData] = useState({
    name: '',
    description: '',
    address: '',
    city: '',
    country: 'India',
    starRating: 3,
    phone: '',
    email: '',
    website: '',
    checkInTime: '14:00',
    checkOutTime: '11:00',
    cancellationPolicy: '',
  });

  useEffect(() => {
    if (!isAuthenticated) return;

    const fetchHotels = async () => {
      try {
        const response = await api.hotels.list(page, 20, 'name');
        setHotels(response.data.content);
        setLoading(false);
      } catch (err) {
        setError('Failed to load hotels');
        setLoading(false);
      }
    };

    fetchHotels();
  }, [page, search, isAuthenticated]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      if (editingHotel) {
        await api.hotels.update(editingHotel.id, formData);
      } else {
        await api.hotels.create(formData);
      }
      setShowModal(false);
      setFormData({
        name: '',
        description: '',
        address: '',
        city: '',
        country: 'India',
        starRating: 3,
        phone: '',
        email: '',
        website: '',
        checkInTime: '14:00',
        checkOutTime: '11:00',
        cancellationPolicy: '',
      });
      setEditingHotel(null);
      // Refresh hotels
      const response = await api.hotels.list(page, 20, 'name');
      setHotels(response.data.content);
    } catch (err) {
      alert('Failed to save hotel');
    }
  };

  const handleEdit = (hotel) => {
    setEditingHotel(hotel);
    setFormData({
      name: hotel.name,
      description: hotel.description || '',
      address: hotel.address,
      city: hotel.city,
      country: hotel.country,
      starRating: hotel.starRating || 3,
      phone: hotel.phone || '',
      email: hotel.email || '',
      website: hotel.website || '',
      checkInTime: hotel.checkInTime?.split(':').slice(0, 2).join(':') || '14:00',
      checkOutTime: hotel.checkOutTime?.split(':').slice(0, 2).join(':') || '11:00',
      cancellationPolicy: hotel.cancellationPolicy || '',
    });
    setShowModal(true);
  };

  const handleDelete = async (hotelId) => {
    if (!window.confirm('Are you sure you want to deactivate this hotel?')) return;

    try {
      await api.hotels.deactivate(hotelId);
      setHotels(hotels.filter(h => h.id !== hotelId));
    } catch (err) {
      alert('Failed to deactivate hotel');
    }
  };

  if (!isAuthenticated) {
    return <div className="text-center py-12 text-gray-500">Please login as admin</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Hotel Management</h1>
          <p className="text-gray-500">Manage hotels, add new ones, edit or deactivate</p>
        </div>
        <button
          onClick={() => {
            setEditingHotel(null);
            setFormData({
              name: '',
              description: '',
              address: '',
              city: '',
              country: 'India',
              starRating: 3,
              phone: '',
              email: '',
              website: '',
              checkInTime: '14:00',
              checkOutTime: '11:00',
              cancellationPolicy: '',
            });
            setShowModal(true);
          }}
          className="bg-primary text-white px-4 py-2 rounded-lg hover:bg-primary/90 flex items-center"
        >
          <FaPlus className="mr-2" /> Add Hotel
        </button>
      </div>

      <div className="bg-white rounded-lg shadow">
        <div className="p-4 border-b border-gray-200 flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <input
            type="text"
            placeholder="Search hotels by name, city..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full md:w-1/3 px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
            placeholder="Search hotels..."
          />
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr className="text-left text-sm font-medium text-gray-500 uppercase tracking-wider">
                <th className="px-6 py-3">Name</th>
                <th className="px-6 py-3">City</th>
                <th className="px-6 py-3">Rating</th>
                <th className="px-6 py-3">Status</th>
                <th className="px-6 py-3">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {hotels.map((hotel) => (
                <tr key={hotel.id} className="hover:bg-gray-50">
                  <td className="px-6 py-4">
                    <div className="font-medium text-gray-900">{hotel.name}</div>
                    <div className="text-sm text-gray-500 truncate max-w-xs">{hotel.address}</div>
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-500">{hotel.city}</td>
                  <td className="px-6 py-4">
                    <span className="inline-flex items-center">
                      {Array.from({ length: 5 }).map((_, i) => (
                        <span key={i} className={`text-sm ${i < (hotel.starRating || 0) ? 'text-yellow-400' : 'text-gray-300'}`}>★</span>
                      ))}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <span className={`inline-flex px-2 py-1 text-xs font-semibold rounded-full ${
                      hotel.isActive ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
                    }`}>
                      {hotel.isActive ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center space-x-2">
                      <button
                        onClick={() => handleEdit(hotel)}
                        className="text-primary hover:text-primary/80"
                        title="Edit"
                      >
                        <FaEdit />
                      </button>
                      <button
                        onClick={() => handleDelete(hotel.id)}
                        className="text-red-500 hover:text-red-700"
                        title="Deactivate"
                      >
                        <FaTrash />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {hotels.length === 0 && !loading && (
          <div className="p-12 text-center text-gray-500">
            No hotels found. Click "Add Hotel" to create one.
          </div>
        )}

        <div className="px-6 py-4 border-t border-gray-200 flex items-center justify-between">
          <span className="text-sm text-gray-500">
            Page {page} of 10
          </span>
          <div className="flex space-x-2">
            <button
              onClick={() => setPage(page - 1)}
              disabled={page === 1}
              className="px-3 py-1 text-sm border border-gray-300 rounded hover:bg-gray-100 disabled:opacity-50"
            >
              Previous
            </button>
            <button
              onClick={() => setPage(page + 1)}
              className="px-3 py-1 text-sm border border-gray-300 rounded hover:bg-gray-100"
            >
              Next
            </button>
          </div>
        </div>
      </table>
    </div>

    {/* Add/Edit Modal */}
    {showModal && (
      <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
        <div className="bg-white rounded-lg shadow-xl max-w-2xl w-full mx-4 max-h-[90vh] overflow-y-auto">
          <div className="p-6 border-b border-gray-200 flex items-center justify-between">
            <h3 className="text-xl font-semibold">{editingHotel ? 'Edit Hotel' : 'Add Hotel'}</h3>
            <button onClick={() => { setShowModal(false); setEditingHotel(null); }} className="text-gray-400 hover:text-gray-600">
              <FaTimes className="text-2xl" />
            </button>
          </div>

          <form onSubmit={handleSubmit} className="p-6 space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Name *</label>
                <input
                  type="text"
                  value={formData.name}
                  onChange={(e) => setFormData({...formData, name: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">City *</label>
                <input
                  type="text"
                  value={formData.city}
                  onChange={(e) => setFormData({...formData, city: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Country</label>
                <input
                  type="text"
                  value={formData.country}
                  onChange={(e) => setFormData({...formData, country: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Star Rating</label>
                <select
                  value={formData.starRating}
                  onChange={(e) => setFormData({...formData, starRating: Number(e.target.value)})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                >
                  {[1,2,3,4,5].map(s => <option key={s} value={s}>{s} Star{'s'}</option>)}
                </select>
              </div>

              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Address *</label>
                <input
                  type="text"
                  value={formData.address}
                  onChange={(e) => setFormData({...formData, address: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  required
                />
              </div>

              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Description</label>
                <textarea
                  value={formData.description}
                  onChange={(e) => setFormData({...formData, description: e.target.value})}
                  rows={3}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Phone</label>
                <input
                  type="tel"
                  value={formData.phone}
                  onChange={(e) => setFormData({...formData, phone: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Email</label>
                <input
                  type="email"
                  value={formData.email}
                  onChange={(e) => setFormData({...formData, email: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Website</label>
                <input
                  type="url"
                  value={formData.website}
                  onChange={(e) => setFormData({...formData, website: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>

              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Check-in Time</label>
                <input
                  type="time"
                  value={formData.checkInTime}
                  onChange={(e) => setFormData({...formData, checkInTime: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>

              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Check-out Time</label>
                <input
                  type="time"
                  value={formData.checkOutTime}
                  onChange={(e) => setFormData({...formData, checkOutTime: e.target.value})}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>

              <div className="md:col-span-2">
                <label className="block text-sm font-medium text-gray-700 mb-1">Cancellation Policy</label>
                <textarea
                  value={formData.cancellationPolicy}
                  onChange={(e) => setFormData({...formData, cancellationPolicy: e.target.value})}
                  rows={2}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                />
              </div>
            </div>

            <div className="p-6 border-t border-gray-200 flex justify-end space-x-3">
              <button
                type="button"
                onClick={() => { setShowModal(false); setEditingHotel(null); }}
                className="px-4 py-2 text-gray-700 border border-gray-300 rounded-lg hover:bg-gray-100"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-2 bg-primary text-white rounded-lg hover:bg-primary/90"
              >
                {editingHotel ? 'Update Hotel' : 'Create Hotel'}
              </button>
            </div>
          </form>
        </div>
      </div>
    )}
  );
};

export default HotelsPage;