import React, { useState } from 'react';
import { reviewApi } from '../services/api';

export default function ReviewForm({ hotelId }) {
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    setBusy(true);
    try {
      await reviewApi.submit(hotelId, {
        rating: Number(values.get('rating')),
        title: values.get('title'),
        comment: values.get('comment'),
      });
      form.reset();
      setMessage('Review submitted for moderation.');
    } catch (error) {
      setMessage(error.response?.data?.message || 'Could not submit your review.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card p-3 mt-3" onSubmit={submit}>
      <h3 className="h5">Write a review</h3>
      <label>Rating<input className="form-control" name="rating" type="number" min="1" max="5" required /></label>
      <label>Title<input className="form-control" name="title" maxLength="200" /></label>
      <label>Comment<textarea className="form-control" name="comment" maxLength="1000" required /></label>
      <button className="btn btn-primary mt-3 align-self-start" disabled={busy}>Submit review</button>
      {message && <p role="status">{message}</p>}
    </form>
  );
}