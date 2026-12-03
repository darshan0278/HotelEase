import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { bookingApi, hotelApi, reviewApi, roomApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import BookingForm from '../components/BookingForm';
import PaymentForm from '../components/PaymentForm';
import ReviewForm from '../components/ReviewForm';

function useResource(load, key) {
  const [result, setResult] = useState({});
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    let active = true;
    setResult({});
    load().then(({ data }) => {
      if (active) setResult({ data });
    }).catch((error) => {
      if (active) setResult({ error: error.response?.data?.message || 'Could not load this information.' });
    });
    return () => { active = false; };
  }, [key, revision]);
  return { ...result, reload: () => setRevision((value) => value + 1) };
}

function Resource({ result, children }) {
  if (result.error) return <p role="alert" className="text-danger">{result.error}</p>;
  if (!result.data) return <p role="status">Loading…</p>;
  return children(result.data);
}

export function HotelDetails() {
  const { hotelId } = useParams();
  const { user } = useAuth();
  const hotel = useResource(() => hotelApi.detail(hotelId), hotelId);
  const [roomFilters, setRoomFilters] = useState({});
  const rooms = useResource(() => roomApi.listByHotel(hotelId, 0, 20, roomFilters), hotelId + JSON.stringify(roomFilters));
  const reviews = useResource(() => reviewApi.hotelReviews(hotelId), hotelId);
  return (
    <section className="container py-4">
      <Resource result={hotel}>{(data) => <>
        <h1>{data.name}</h1><p>{data.address}, {data.city}</p><p>{data.description}</p>
      </>}</Resource>
      <h2>Rooms</h2>
      <form className="d-flex flex-wrap align-items-end gap-2 mb-3" onSubmit={(event) => {
        event.preventDefault();
        const values = new FormData(event.currentTarget);
        setRoomFilters(Object.fromEntries([...values].filter(([, value]) => value !== '')));
      }}>
        <label>Guests<input className="form-control" name="guests" type="number" min="1" max="10" /></label>
        <label>Maximum nightly price<input className="form-control" name="maxPrice" type="number" min="0" /></label>
        <button className="btn btn-outline-primary">Filter rooms</button>
      </form>
      <Resource result={rooms}>{({ content }) => content.length
        ? <ul className="list-group mb-4">{content.map((room) => <li className="list-group-item" key={room.id}>
          <Link data-testid="room-details" to={'rooms/' + room.id}>{room.name || room.type}</Link> · ₹{room.pricePerNight} per night · up to {room.capacity} guests
        </li>)}</ul>
        : <p>No rooms are listed.</p>}</Resource>
      <h2>Guest reviews</h2>
      <Resource result={reviews}>{({ content }) => content.length
        ? content.map((review) => <article className="border-bottom py-2" key={review.id}>
          <h3 className="h6">{review.title || 'Guest review'} · {review.rating}/5</h3><p>{review.comment}</p>
        </article>)
        : <p>No published reviews yet.</p>}</Resource>
      {user?.role === 'CUSTOMER' && <ReviewForm hotelId={hotelId} />}
    </section>
  );
}

export function RoomDetails() {
  const { hotelId, roomId } = useParams();
  const room = useResource(() => roomApi.detail(hotelId, roomId), roomId);
  return (
    <section className="container py-4">
      <Link to={'/hotels/' + hotelId}>Back to hotel</Link>
      <Resource result={room}>{(data) => <>
        <h1>{data.name || data.type}</h1><p>{data.description}</p>
        <BookingForm key={data.id} hotelId={hotelId} room={data} />
      </>}</Resource>
    </section>
  );
}

export function MyBookings() {
  const [page, setPage] = useState(0);
  const list = useResource(() => bookingApi.myBookings(page), page);
  return (
    <section className="container py-4">
      <h1>My bookings</h1>
      <Resource result={list}>{({ content, first, last }) => <>
        {content.length ? <ul className="list-group">{content.map((booking) => <li className="list-group-item" key={booking.id}>
          <Link to={'/bookings/' + booking.id}>{booking.hotelName} · {booking.bookingReference}</Link>
          <p className="mb-0">{booking.checkIn} to {booking.checkOut} · {booking.status}</p>
        </li>)}</ul> : <p>You have no bookings.</p>}
        <div className="d-flex gap-2 mt-3">
          <button className="btn btn-outline-primary" disabled={first} onClick={() => setPage(page - 1)}>Previous</button>
          <button className="btn btn-outline-primary" disabled={last} onClick={() => setPage(page + 1)}>Next</button>
        </div>
      </>}</Resource>
    </section>
  );
}

export function BookingDetails() {
  const { bookingId } = useParams();
  const booking = useResource(() => bookingApi.bookingDetail(bookingId), bookingId);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function cancel(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    try {
      const reason = new FormData(event.currentTarget).get('reason').trim();
      await bookingApi.cancel(bookingId, reason || undefined);
      booking.reload();
    } catch (failure) {
      setError(failure.response?.data?.message || 'Could not cancel the booking.');
    } finally {
      setBusy(false);
    }
  }
  return (
    <section className="container py-4">
      <Link to="/bookings">Back to my bookings</Link>
      <Resource result={booking}>{(data) => <>
        <h1>{data.hotelName}</h1>
        <p>{data.bookingReference} · {data.status}</p>
        <p>{data.checkIn} to {data.checkOut} · {data.guests} guests · ₹{data.totalPrice}</p>
        {data.status === 'PENDING' && <PaymentForm bookingId={bookingId} onPaid={booking.reload} />}
        {['PENDING', 'CONFIRMED'].includes(data.status) && <form onSubmit={cancel} className="card p-3">
          <label>Cancellation reason (optional)<input className="form-control" name="reason" maxLength="255" /></label>
          <button className="btn btn-outline-danger mt-3 align-self-start" disabled={busy}>Cancel booking</button>
        </form>}
        {error && <p role="alert" className="text-danger">{error}</p>}
        {data.cancellationReason && <p>{data.cancellationReason}</p>}
        {data.status === 'COMPLETED' && <Link to={'/hotels/' + data.hotelId}>Review this hotel</Link>}
      </>}</Resource>
    </section>
  );
}

export function CustomerProfile() {
  const { user } = useAuth();
  return <section className="container py-4">
    <h1>My profile</h1><dl><dt>Name</dt><dd>{user.fullName}</dd><dt>Email</dt><dd>{user.email}</dd>
      {user.phone && <><dt>Phone</dt><dd>{user.phone}</dd></>}</dl>
  </section>;
}