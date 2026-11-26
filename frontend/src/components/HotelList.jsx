import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import HotelCard from './HotelCard';
import { useAuth } from '../context/AuthContext';
import { hotelApi } from '../services/api';

const HotelList = () => {
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const [hotels, setHotels] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [page, setPage] = useState(1);

  useEffect(() => {
    let ignore = false;

    api.list(page)
      .then((response) => {
        if (!ignore) {
          setHotels(response.data.content);
          setLoading(false);
        }
      })
      .catch((err) => {
        if (!ignore) {
          setError('Failed to load hotels');
          setLoading(false);
        }
      });

    return () => {
      ignore = true;
    };
  }, [page]);

  const handleError = (msg) => {
    setError(msg);
    setLoading(false);
  };

  if (isAuthenticated) {
    return null; // Authenticated users see different content
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between mb-4">
        <h2 className="text-xl font-medium">Hotels</h2>
        <nav aria-label="hotel filter controls">
          {/* Filter controls could go here */}
        </nav>
      </h2>

      {loading && (
        <div className="animate-pulse rounded-md h-64 bg-gray-100">
          {/* Placeholder for hotel cards */}
        </div>
      )}

      {error && (
        <div className="alert alert-danger">
          <p>{error}</p>
        </div>
      )}

      {hotels.length === 0 && (
        <div className="empty-state">
          <p>No hotels found. Try searching with different criteria.</p>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {hotels.map((hotel) => (
          <HotelCard key={hotel.id} hotel={hotel} />
        ))}
      </div>

      {hotels.length > 0 && page < 10 && (
        <button
          onClick={() => setPage(page + 1)}
          className="btn w-full mt-4 py-2 bg-primary text-white">
            Load More
        </button>
      )}
    </div>
  );
};

export default HotelList;