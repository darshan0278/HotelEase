import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { roomApi } from '../services/api';
import RoomCard from './RoomCard';

const RoomList = ({ hotelId }) => {
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const [rooms, setRooms] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [typeFilter, setTypeFilter] = useState('');
  const [minPriceFilter, setMinPriceFilter] = useState('');
  const [maxPriceFilter, setMaxPriceFilter] = useState('');

  useEffect(() => {
    let ignore = false;

    roomApi.list(hotelId, 1, 20, typeFilter, minPriceFilter, maxPriceFilter)
      .then((response) => {
        if (!ignore) {
          setRooms(response.data.content);
          setLoading(false);
        }
      })
      .catch((err) => {
        if (!ignore) {
          setError('Failed to load rooms');
          setLoading(false);
        }
      });

    return () => {
      ignore = true;
    };
  }, [hotelId, typeFilter, minPriceFilter, maxPriceFilter]);

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between mb-4">
        <h2 className="text-xl font-medium">Rooms</h2>

        <div className="flex flex-wrap gap-2">
          <button
            onClick={() => setTypeFilter('')}
            className={`px-3 py-1 rounded text-sm ${
              !typeFilter ? 'bg-primary text-white' : 'text-primary border'}
          `}
          >
            All Types
          </button>

          <button
            onClick={() => setTypeFilter('SINGLE')}
            className={`px-3 py-1 rounded text-sm ${
              typeFilter === 'SINGLE' ? 'bg-primary text-white' : 'text-primary border'}
          `}
            >
              Single
          </button>

          <button
            onClick={() => setTypeFilter('DELUXE')}
            className={`px-3 py-1 rounded text-sm ${
              typeFilter === 'DELUXE' ? 'bg-primary text-white' : 'text-primary border'}
          `}
            >
              Deluxe
          </button>
        </div>
      </div>

      {loading && (
        <div className="animate-pulse rounded-md h-48 bg-gray-100">
          {/* Placeholder */}
        </div>
      )}

      {error && (
        <div className="alert alert-danger">
          <p>{error}</p>
        </div>
      )}

      {rooms.length === 0 && (
        <div className="empty-state">
          <p>No rooms found with the current filters.</p>
        </div>
      )}

      {rooms.length > 0 && (
        <div className="grid grid-cols-2 md:grid-cols-3 gap-4">
          {rooms.map((room) => (
            <RoomCard key={room.id} room={room} />
          ))}
        </div>
      )}
    </div>
  );
};

export default RoomList;