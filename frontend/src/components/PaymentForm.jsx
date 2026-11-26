import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';
import { useApi } from '../services/api';
import { BookingResponse } from '../dto/response/BookingResponse';
import { PaymentResponse } from '../dto/response/PaymentResponse';
import { PaymentRequest } from '../dto/request/PaymentRequest';
import { FaCreditCard, FaCheck, FaTimes, ExclamationTriangle } from 'react-icons/fa';
import { Button } from 'react-bootstrap';
import { FormGroup, FormLabel, Row, Col, Alert } from 'react-bootstrap';

const PaymentForm = ({ bookingId }) => {
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const api = useApi();

  const [paymentMethod, setPaymentMethod] = useState('TEST_CARD');
  const [testCardNumber, setTestCardNumber] = useState('4111111111111111');
  const [expiryMonth, setExpiryMonth] = useState('12');
  const [expiryYear, setExpiryYear] = useState('25');
  const [cvv, setCvv] = useState('123');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [paymentStatus, setPaymentStatus] = useState(null);

  // Fetch existing payment
  useEffect(() => {
    api.booking.getPayment(bookingId).then((resp) => {
      setPaymentStatus(resp.data.status);
    });
  }, [bookingId]);

  const handleProcessPayment = async () => {
    setError('');
    setIsSubmitting(true);

    const request: PaymentRequest = {
      method: paymentMethod,
      testCardNumber,
      expiryMonth,
      expiryYear,
      cvv,
    };

    try {
      const response = await api.booking.payProcess(bookingId, request);
      setPaymentStatus(response.data.status);

      if (response.data.status === 'SUCCESS') {
        setSuccess('Payment successful! Booking confirmed.');
        // Navigate after delay
        setTimeout(() => {
          navigate(`/bookings/${bookingId}`);
        }, 2000);
      } else {
        setError('Payment failed. Please try again or use a different payment method.');
      }
    } catch (err) {
      setError('Payment processing failed. Please try again.');
      setPaymentStatus('FAILED');
    }
    setIsSubmitting(false);
  };

  return (
    <div className="max-w-md mx-auto py-8">
      {!isAuthenticated && (
        <p className="text-center text-gray-500">Please login to make payment</p>
      )}

      {paymentStatus && (
        <Alert variant={paymentStatus === 'SUCCESS' ? 'success' : 'danger'} dismissal>
          {paymentStatus === 'SUCCESS'
            ? 'Payment successful! Your booking is confirmed.'
            : `Payment failed: ${error}`}

            <button type="button" className="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </Alert>
      )}

      <Card>
        <Card.Body>
          <h4 className="mb-3">Payment Information</h4>

          <Alert variant="info" dismissal>
            <p>This is a test-mode payment. No real money will be processed.</p>
          </Alert>

          <p className="text-sm text-gray-400 mb-3">
            Booking ID: <strong>{bookingId}</strong>
          </p>

          <FormGroup row>
            <FormLabel sm={2}>Payment Method</FormLabel>
            <Col sm={10}>
              <select
                value={paymentMethod}
                onChange={(e) => setPaymentMethod(e.target.value)}
                className="block w-full rounded border py-2 px-3"
              >
                <option value="TEST_CARD">TEST_CARD</option>
                <option value="TEST_UPI">TEST_UPI</option>
                <option value="TEST_NETBANKING">TEST_NETBANKING</option>
                <option value="TEST_WALLET">TEST_WALLET</option>
              </select>
            </Col>
          </FormGroup>

          {/* Test card details */}
          {paymentMethod === 'TEST_CARD' && (
            <FormGroup row>
              <FormLabel sm={2}>Card Number</FormLabel>
              <Col sm={10}>
                <Input
                  type="text"
                  placeholder="4111 1111 1111 1111"
                  value={testCardNumber}
                  onChange={(e) => setTestCardNumber(e.target.value)}
                  maxLength="19"
                />
              </Col>
            </FormGroup>

            <FormGroup row>
              <FormLabel sm={2}>Expiry Month</FormLabel>
              <Col sm={6}>
                <Input
                  type="number"
                  value={expiryMonth}
                  onChange={(e) => setExpiryMonth(e.target.value)}
                  min={1}
                  max={12}
                  className="block w-full rounded border py-2 px-3"
                />
              </Col>
              <FormLabel sm={2}>Expiry Year</FormLabel>
              <Col sm={6}>
                <Input
                  type="number"
                  value={expiryYear}
                  onChange={(e) => setExpiryYear(e.target.value)}
                  min={23}
                  max={30}
                  className="block w-full rounded border py-2 px-3"
                />
              </Col>
            </FormGroup>

            <FormGroup row>
              <FormLabel sm={2}>CVV</FormLabel>
              <Col sm={10}>
                <Input
                  type="text"
                  value={cvv}
                  onChange={(e) => setCvv(e.target.value)}
                  maxLength="3"
                  className="block w-full rounded border py-2 px-3"
                />
              </Col>
            </FormGroup>
          )}

          <Button type="submit" width="100%" disabled={isSubmitting} className="mt-3">
            {isSubmitting ? 'Processing Payment...' : 'Process Payment'}
          </Button>
        </Card.Body>
      </Card>

      {success && (
        <div className="mt-4">
          <h4>Payment Result</h4>
          <p>{success}</p>
        </div>
      )}
    </div>
  );
};

export default PaymentForm;