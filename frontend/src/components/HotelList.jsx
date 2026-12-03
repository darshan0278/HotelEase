import React, { useState, useEffect } from 'react';
import HotelCard from './HotelCard';
import { hotelApi } from '../services/api';

const HotelList = () => {
  const [hotels, setHotels] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [page, setPage] = useState(0);
  const [last, setLast] = useState(true);
  const [query, setQuery] = useState('');

  useEffect(() => {
    let ignore = false;
    setLoading(true);

    setError(null);
    (query ? hotelApi.search(query, page) : hotelApi.list(page))
      .then((response) => {
        if (!ignore) {
          setHotels(response.data?.content || []);
          setLast(response.data.last);
          setLoading(false);
        }
      })
      .catch(() => {
        if (!ignore) {
          setError('Unable to load hotels. Please try again.');
          setLoading(false);
        }
      });

    return () => {
      ignore = true;
    };
  }, [page, query]);

  return (
    <div className="container py-4 space-y-4">
      <div className="flex items-center justify-between mb-4">
        <h2 className="text-2xl font-semibold text-primary">Explore Hotels</h2>
      </div>

      <form className="d-flex flex-wrap gap-2" onSubmit={(event) => {
        event.preventDefault();
        setPage(0);
        setQuery(new FormData(event.currentTarget).get('query').trim());
      }}>
        <label className="visually-hidden" htmlFor="hotel-search">Hotel name or city</label>
        <input id="hotel-search" className="form-control w-auto" name="query" placeholder="Hotel name or city" />
        <button className="btn btn-primary">Search</button>
      </form>

      {loading && (
        <div className="animate-pulse rounded-md h-48 bg-gray-100 p-4 text-center text-gray-500">
          Loading hotels...
        </div>
      )}

      {error && (
        <div className="alert alert-warning">
          <p className="mb-0">{error}</p>
        </div>
      )}

      {!loading && !error && hotels.length === 0 && (
        <div className="text-center py-5 text-muted">
          <p>No hotels found. Try searching with different criteria.</p>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {hotels.map((hotel) => (
          <HotelCard key={hotel.id} hotel={hotel} />
        ))}
      </div>

      {!loading && !error && (page > 0 || !last) && (
        <div className="d-flex gap-2">
          <button className="btn btn-outline-primary" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <button className="btn btn-outline-primary" disabled={last} onClick={() => setPage(page + 1)}>Next</button>
        </div>
      )}
    </div>
  );
};

export default HotelList;
