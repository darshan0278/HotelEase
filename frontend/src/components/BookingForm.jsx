import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { bookingApi } from '../services/api';

export default function BookingForm({ hotelId, room }) {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [status, setStatus] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function submit(event) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    const checkIn = values.get('checkIn');
    const checkOut = values.get('checkOut');
    setStatus(null);
    setError('');
    if (checkOut <= checkIn) {
      setError('Check-out must be after check-in.');
      return;
    }
    setBusy(true);
    try {
      if (event.nativeEvent.submitter?.value === 'reserve') {
        const { data } = await bookingApi.create({
          roomId: room.id, checkIn, checkOut, guests: Number(values.get('guests')),
        });
        navigate('/bookings/' + data.id);
      } else {
        const { data } = await bookingApi.checkAvailability(hotelId, room.id, checkIn, checkOut);
        setStatus(data.available ? 'Available for these dates.' : data.reason);
      }
    } catch (failure) {
      setError(failure.response?.data?.message || 'Could not complete the request.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card p-3 my-3" onSubmit={submit} onChange={() => setStatus(null)}>
      <h3 className="h5">{room.name} · ₹{room.pricePerNight} per night</h3>
      <div className="row g-2">
        <label className="col-sm">Check-in<input className="form-control" type="date" name="checkIn" required /></label>
        <label className="col-sm">Check-out<input className="form-control" type="date" name="checkOut" required /></label>
        <label className="col-sm">Guests<input className="form-control" type="number" name="guests" min="1" max={room.capacity} defaultValue="1" required /></label>
      </div>
      <div className="d-flex gap-2 align-items-center flex-wrap mt-3">
        <button className="btn btn-outline-primary" value="check" disabled={busy}>Check availability</button>
        {user?.role === 'CUSTOMER' && <button className="btn btn-primary" value="reserve" disabled={busy}>Reserve room</button>}
        {!user && <Link to="/login">Sign in to reserve</Link>}
      </div>
      {busy && <p role="status">Checking your request…</p>}
      {status && <p role="status">{status}</p>}
      {error && <p role="alert" className="text-danger">{error}</p>}
    </form>
  );
}