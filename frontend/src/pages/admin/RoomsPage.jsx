import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { api } from '../../services/api';
import { FaPlus, FaEdit, FaTrash, FaTimes } from 'react-icons/fa';

const RoomsPage = () => {
  const { isAuthenticated } = useAuth();
  const [rooms, setRooms] = useState([]);
  const [hotels, setHotels] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [hotelId, setHotelId] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [minPriceFilter, setMinPriceFilter] = useState('');
  const [maxPriceFilter, setMaxPriceFilter] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [editingRoom, setEditingRoom] = useState(null);

  const [formData, setFormData] = useState({
    type: 'DELUXE',
    name: '',
    description: '',
    pricePerNight: 0,
    capacity: 2,
    quantity: 1,
    amenities: [],
    sizeSqm: '',
    bedType: '',
    viewType: '',
  });

  useEffect(() => {
    if (!isAuthenticated) return;
    let active = true;
    api.hotels.list(0, 100).then(({ data }) => {
      if (active) setHotels(data.content);
    }).catch(() => {
      if (active) setError('Failed to load hotels');
    }).finally(() => {
      if (active) setLoading(false);
    });
    return () => { active = false; };
  }, [isAuthenticated]);

  useEffect(() => {
    if (!isAuthenticated || !hotelId) return;

    const fetchRooms = async () => {
      try {
        const response = await api.rooms.list(hotelId, 0, 20, typeFilter, minPriceFilter, maxPriceFilter);
        setRooms(response.data.content);
        setLoading(false);
      } catch (err) {
        setError('Failed to load rooms');
        setLoading(false);
      }
    };

    fetchRooms();
  }, [hotelId, typeFilter, minPriceFilter, maxPriceFilter, isAuthenticated]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      if (editingRoom) {
        await api.rooms.update(editingRoom.id, formData);
      } else {
        await api.rooms.create(hotelId, formData);
      }
      setShowModal(false);
      setFormData({
        type: 'DELUXE',
        name: '',
        description: '',
        pricePerNight: 0,
        capacity: 2,
        quantity: 1,
        amenities: [],
        sizeSqm: '',
        bedType: '',
        viewType: '',
      });
      setEditingRoom(null);
      const response = await api.rooms.list(hotelId, 0, 20, typeFilter, minPriceFilter, maxPriceFilter);
      setRooms(response.data.content);
    } catch (err) {
      alert('Failed to save room');
    }
  };

  const handleEdit = (room) => {
    setEditingRoom(room);
    setFormData({
      type: room.type,
      name: room.name || '',
      description: room.description || '',
      pricePerNight: room.pricePerNight,
      capacity: room.capacity,
      quantity: room.quantity,
      amenities: room.amenities || [],
      sizeSqm: room.sizeSqm || '',
      bedType: room.bedType || '',
      viewType: room.viewType || '',
    });
    setShowModal(true);
  };

  const handleDelete = async (roomId) => {
    if (!window.confirm('Are you sure you want to deactivate this room?')) return;

    try {
      await api.rooms.delete(roomId);
      setRooms(rooms.filter(r => r.id !== roomId));
    } catch (err) {
      alert('Failed to deactivate room');
    }
  };

  if (!isAuthenticated) {
    return (
      <div className="text-center py-12">
        <p className="text-gray-500">Please log in as an administrator</p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Room Management</h1>
          <label htmlFor="room-hotel">Hotel</label>
            <select id="room-hotel" className="form-select" value={hotelId} onChange={(event) => {
              setRooms([]);
              setError('');
              setHotelId(event.target.value);
            }}>
              <option value="">Choose a hotel</option>
              {hotels.map((hotel) => <option key={hotel.id} value={hotel.id}>{hotel.name}</option>)}
            </select>
        </div>
        <button
          onClick={() => {
            setEditingRoom(null);
            setFormData({
              type: 'DELUXE',
              name: '',
              description: '',
              pricePerNight: 0,
              capacity: 2,
              quantity: 1,
              amenities: [],
              sizeSqm: '',
              bedType: '',
              viewType: '',
            });
            setShowModal(true);
          }}
          className="bg-primary text-white px-4 py-2 rounded-lg hover:bg-primary/90 flex items-center"
        >
          <FaPlus className="mr-2" /> Add Room
        </button>
      </div>

      <div className="bg-white rounded-lg shadow">
        <div className="p-4 border-b border-gray-200 flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div className="flex flex-wrap gap-2">
            <button
              onClick={() => setTypeFilter('')}
              className={`px-3 py-1 rounded text-sm ${!typeFilter ? 'bg-primary text-white' : 'text-primary border border-primary'}`}
            >
              All Types
            </button>
            {['SINGLE', 'DOUBLE', 'TWIN', 'SUITE', 'DELUXE', 'FAMILY'].map(type => (
              <button
                key={type}
                onClick={() => setTypeFilter(type)}
                className={`px-3 py-1 rounded text-sm ${
                  typeFilter === type ? 'bg-primary text-white' : 'text-primary border border-primary'
                }`}
              >
                {type}
              </button>
            ))}
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr className="text-left text-sm font-medium text-gray-500 uppercase tracking-wider">
                <th className="px-6 py-3">Type</th>
                <th className="px-6 py-3">Name</th>
                <th className="px-6 py-3">Price/Night</th>
                <th className="px-6 py-3">Capacity</th>
                <th className="px-6 py-3">Quantity</th>
                <th className="px-6 py-3">Status</th>
                <th className="px-6 py-3">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {rooms.map((room) => (
                <tr key={room.id} className="hover:bg-gray-50">
                  <td className="px-6 py-4">
                    <span className="inline-flex px-2 py-1 text-xs font-semibold rounded-full bg-primary/10 text-primary">
                      {room.type}
                    </span>
                  </td>
                  <td className="px-6 py-4 font-medium">{room.name}</td>
                  <td className="px-6 py-4 text-gray-900">{room.pricePerNight?.toLocaleString()}</td>
                  <td className="px-6 py-4 text-gray-500">{room.capacity} guests</td>
                  <td className="px-6 py-4 text-gray-500">{room.quantity}</td>
                  <td className="px-6 py-4">
                    <span className={`inline-flex px-2 py-1 text-xs font-semibold rounded-full ${
                      room.isActive ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
                    }`}>
                      {room.isActive ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center space-x-2">
                      <button
                        onClick={() => handleEdit(room)}
                        className="text-primary hover:text-primary/80"
                        title="Edit"
                      >
                        <FaEdit />
                      </button>
                      <button
                        onClick={() => handleDelete(room.id)}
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

        {rooms.length === 0 && !loading && (
          <div className="p-12 text-center text-gray-500">
            No rooms found. Click "Add Room" to create one.
          </div>
        )}
      </div>

      {/* Add/Edit Modal */}
      {showModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl max-w-2xl w-full mx-4 max-h-[90vh] overflow-y-auto">
            <div className="p-6 border-b border-gray-200 flex items-center justify-between">
              <h3 className="text-xl font-semibold">{editingRoom ? 'Edit Room' : 'Add Room'}</h3>
              <button onClick={() => { setShowModal(false); setEditingRoom(null); }} className="text-gray-400 hover:text-gray-600">
                <FaTimes className="text-2xl" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="p-6 space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Room Type *</label>
                  <select
                    value={formData.type}
                    onChange={(e) => setFormData({...formData, type: e.target.value})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                    required
                  >
                    {['SINGLE', 'DOUBLE', 'TWIN', 'SUITE', 'DELUXE', 'FAMILY'].map(t => <option key={t} value={t}>{t}</option>)}
                  </select>
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Name</label>
                  <input
                    type="text"
                    value={formData.name}
                    onChange={(e) => setFormData({...formData, name: e.target.value})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Price per Night *</label>
                  <input
                    type="number"
                    step="0.01"
                    value={formData.pricePerNight}
                    onChange={(e) => setFormData({...formData, pricePerNight: parseFloat(e.target.value) || 0})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                    required
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Capacity *</label>
                  <input
                    type="number"
                    value={formData.capacity}
                    onChange={(e) => setFormData({...formData, capacity: parseInt(e.target.value) || 1})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                    min={1}
                    max={10}
                    required
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Quantity *</label>
                  <input
                    type="number"
                    value={formData.quantity}
                    onChange={(e) => setFormData({...formData, quantity: parseInt(e.target.value) || 1})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                    min={1}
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
                  <label className="block text-sm font-medium text-gray-700 mb-1">Size (sqm)</label>
                  <input
                    type="number"
                    step="0.01"
                    value={formData.sizeSqm}
                    onChange={(e) => setFormData({...formData, sizeSqm: e.target.value})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Bed Type</label>
                  <input
                    type="text"
                    value={formData.bedType}
                    onChange={(e) => setFormData({...formData, bedType: e.target.value})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">View Type</label>
                  <input
                    type="text"
                    value={formData.viewType}
                    onChange={(e) => setFormData({...formData, viewType: e.target.value})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  />
                </div>

                <div className="md:col-span-2">
                  <label className="block text-sm font-medium text-gray-700 mb-1">Amenities (comma separated)</label>
                  <input
                    type="text"
                    placeholder="WiFi, AC, TV, Minibar"
                    value={formData.amenities?.join(', ') || ''}
                    onChange={(e) => setFormData({...formData, amenities: e.target.value.split(',').map(a => a.trim()).filter(a => a)})}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
                  />
                </div>
              </div>

              <div className="p-6 border-t border-gray-200 flex justify-end space-x-3">
                <button
                  type="button"
                  onClick={() => { setShowModal(false); setEditingRoom(null); }}
                  className="px-4 py-2 text-gray-700 border border-gray-300 rounded-lg hover:bg-gray-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-primary text-white rounded-lg hover:bg-primary/90"
                >
                  {editingRoom ? 'Update Room' : 'Create Room'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default RoomsPage;