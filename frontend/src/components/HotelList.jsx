import React, { useState, useEffect } from 'react';
import { FiSearch } from 'react-icons/fi';
import HotelCard from './HotelCard';
import { hotelApi } from '../services/api';

const HotelList = () => {
  const [hotels, setHotels] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [page, setPage] = useState(0);
  const [last, setLast] = useState(true);
  const [query, setQuery] = useState('');

  const [draft, setDraft] = useState('');
  const [retry, setRetry] = useState(0);

  function search(value) {
    setDraft(value);
    setPage(0);
    setQuery(value.trim());
    setRetry(count => count + 1);
  }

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
  }, [page, query, retry]);

  return (
    <main className="stays">
      <header className="stay-hero">
        <svg viewBox="0 0 640 350" aria-hidden="true">
          <circle cx="423" cy="126" r="85" fill="#ffce80"/>
          <path fill="#80aba0" d="M0 280Q185 40 360 165T680 70V350H0Z"/>
          <path fill="#487d77" d="M0 290Q160 228 312 252T660 120V350H0Z"/>
          <path fill="#f6d09e" d="M350 310V155H470V310M467 310V99H568V310"/>
          <path fill="#cd754d" d="M330 155L408 106L488 155M450 99L518 51L586 99"/>
          {[374,414,487,527].map(x => (
            <path key={x} fill="#215053" d={`M${x} 216v-29a11 11 0 0 1 22 0v29z m0 70v-29a11 11 0 0 1 22 0v29z`}/>
          ))}
          <path fill="#174944" d="M0 350Q240 250 440 293T660 208V350Z"/>
          {[308,333,590,615].map((x,i) => (
            <ellipse key={x} cx={x} cy="242" rx="15" ry={i%2 ? 66 : 94} fill="#174944"/>
          ))}
        </svg>
        <h1>Find your next stay</h1>
        <form role="search" onSubmit={event => { event.preventDefault(); search(draft); }}>
          <FiSearch aria-hidden="true"/>
          <label className="visually-hidden" htmlFor="hotel-search">Hotel name or city</label>
          <input id="hotel-search" type="search" name="query" placeholder="Hotel name or city"
            value={draft} onChange={event => setDraft(event.target.value)} />
          <button>Search</button>
        </form>
      </header>
      <div className="stay-heading">
        <h2>{query ? 'Results for “' + query + '”' : 'Explore Hotels'}</h2>
        {query && <button onClick={() => search('')}>Clear search</button>}
      </div>

      {loading && (
        <div className="animate-pulse rounded-md h-48 bg-gray-100 p-4 text-center text-gray-500">
          Loading hotels...
        </div>
      )}

      {error && (
        <div className="alert alert-warning">
          <p className="mb-0">{error}</p><button className="btn btn-link" onClick={() => setRetry(n => n + 1)}>Try again</button>
        </div>
      )}

      {!loading && !error && hotels.length === 0 && (
        <div className="text-center py-5 text-muted">
          <p>No hotels found. Try searching with different criteria.</p>
        </div>
      )}

      {!loading && !error && <div className="stay-grid">
        {hotels.map((hotel) => (
          <HotelCard key={hotel.id} hotel={hotel} />
        ))}
      </div>}

      {!loading && !error && (page > 0 || !last) && (
        <div className="d-flex gap-2">
          <button className="btn btn-outline-primary" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <button className="btn btn-outline-primary" disabled={last} onClick={() => setPage(page + 1)}>Next</button>
        </div>
      )}
    </main>
  );
};

export default HotelList;
