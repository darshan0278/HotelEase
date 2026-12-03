import React, { useState } from 'react';
import { bookingApi } from '../services/api';

export default function PaymentForm({ bookingId, onPaid }) {
  const [status, setStatus] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const outcome = new FormData(event.currentTarget).get('outcome');
    setBusy(true);
    setStatus('');
    try {
      const { data: payment } = await bookingApi.payCreate(bookingId, 'TEST_CARD');
      const { data } = await bookingApi.payProcess(bookingId, { method: payment.method, outcome });
      if (data.status === 'SUCCESS') {
        onPaid();
      } else {
        setStatus('Simulated payment declined. You can retry.');
      }
    } catch (error) {
      setStatus(error.response?.data?.message || 'Could not simulate the payment.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card p-3 my-3" onSubmit={submit}>
      <h2 className="h5">Simulated payment</h2>
      <p>No money is charged and no card details are needed.</p>
      <label>Test result
        <select className="form-select" name="outcome"><option value="APPROVED">Approve</option><option value="DECLINED">Decline</option></select>
      </label>
      <button className="btn btn-primary mt-3 align-self-start" disabled={busy}>{busy ? 'Processing…' : 'Simulate payment'}</button>
      {status && <p role="status">{status}</p>}
    </form>
  );
}