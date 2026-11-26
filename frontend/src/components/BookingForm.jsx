import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';
import { useApi } from '../services/api';
import { BookingRequest } from '../dto/request/BookingRequest';
import { BookingResponse } from '../dto/response/BookingResponse';
import { AvailabilityResponse } from '../dto/response/AvailabilityResponse';
import { BookingStatus } from '../entity/BookingStatus';
import { FaCalendar, FaCheck, FaTimes, FaArrowLeft } from 'react-icons/fa';
import { Button } from 'react-bootstrap';
import { Input } from 'react-bootstrap';
import { FormGroup, FormLabel, Row, Col } from 'react-bootstrap';
import { useEffect } from 'react';

const BookingForm = ({ hotelId, roomId }) => {
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const api = useApi();

  const [checkIn, setCheckIn] = useState(new Date());
  const [checkOut, setCheckOut] = useState();
  const [guests, setGuests] = useState(2);
  const [showAvailability, setShowAvailability] = useState(false);
  const [availability, setAvailability] = useState<AvailabilityResponse | null>(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [booking, setBooking] = useState<BookingResponse | null>(null);

  // Calculate nights and price
  const nights = checkOut ? Math.max(1, checkOut - checkIn) : 0;
  const pricePerNight = 15000; // Will be fetched from room details
  const totalPrice = nights * pricePerNight;

  // Check availability
  const checkAvailability = async () => {
    if (!checkIn || !checkOut) return;
    if (checkOut <= checkIn) {
      setError('Check-out must be after check-in');
      return;
    }

    setError('');
    const response = await api.availability.check(
      hotelId,
      roomId,
      checkIn,
      checkOut
    );
    setAvailability(response);
    if (!response.available) {
      setError(`${response.reason || 'Room not available'}`);
    }
  };

  // Handle form submission
  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setIsSubmitting(true);

    if (!checkIn || !checkOut) {
      setError('Please select check-in and check-out dates');
      setIsSubmitting(false);
      return;
    }

    if (checkOut <= checkIn) {
      setError('Check-out must be after check-in');
      setIsSubmitting(false);
      return;
    }

    const bookingData: BookingRequest = {
      roomId,
      checkIn: checkIn.toISOString().split('T')[0],
      checkOut: checkOut.toISOString().split('T')[0],
      guests,
    };

    try {
      const response = await api.booking.create(bookingData);
      setBooking(response);
      setSuccess('Booking created successfully!');
      setIsSubmitting(false);

      // Navigate to booking details after a delay
      setTimeout(() => {
        navigate(`/bookings/${booking.id}`);
      }, 2000);
    } catch (err) {
      setError('Failed to create booking. Please try again.');
      setIsSubmitting(false);
    }
  };

  return (
    <div className="max-w-md mx-auto py-8">
      {isAuthenticated ? null : (
        <p className="text-center text-gray-500">Please login to book a room</p>
      )}

      {availability && !availability.available && (
        <div className="alert alert-danger mb-4">
          <p>{availability.reason}</p>
        </div>
      )}

      {success && (
        <div className="alert alert-success mb-4">
          <p>{success}</p>
        </div>
      )}

      <Card>
        <Card.Body>
          <h4 className="mb-3">Book a Room</h4>

          {availability && availability.available && (
            <p className="text-success mb-3">
              <FaCheck className="mr-1" /> Room is available for selected dates
            </p>
          )}

          <form onSubmit={handleSubmit}>
            <FormGroup row>
              <FormLabel sm={2}>Check-in Date</FormLabel>
              <Col sm={10}>
                <Input
                  type="date"
                  value={checkIn?.toISOString().split('T')[0]}
                  onChange={(e) => setCheckIn(new Date(e.target.value))}
                  disabled={isSubmitting}
                  required
                />
              </Col>
            </FormGroup>

            <FormGroup row>
              <FormLabel sm={2}>Check-out Date</FormLabel>
              <Col sm={10}>
                <Input
                  type="date"
                  value={checkOut?.toISOString().split('T')[0]}
                  onChange={(e) => setCheckOut(new Date(e.target.value))}
                  disabled={isSubmitting}
                  required
                />
              </Col>
            </FormGroup>

            <FormGroup row>
              <FormLabel sm={2}>Number of Guests</FormLabel>
              <Col sm={10}>
                <Input
                  type="number"
                  value={guests}
                  onChange={(e) => setGuests(Number(e.target.value))}
                  min={1}
                  max={10}
                  required
                />
              </Col>
            </FormGroup>

            {availability && availability.available && (
              <div className="mt-3">
                <p className="text-info">
                  <FaCheck className="mr-1" /> {nights} night(s) at <strong>
                    {pricePerNight?.toLocaleString()} per night = {totalPrice?.toLocaleString()}
                  </strong>
                </p>
              </div>
            )}

            <Button type="submit" width="100%" disabled={isSubmitting}>
              {isSubmitting ? 'Booking...' : 'Book Room'}
            </Button>
          </form>
        </Card.Body>
      </Card>

      {success && (
        <div className="mt-4">
          <h4>Booking Confirmation</h4>
          <p>Your booking reference: <strong>{booking?.bookingReference}</strong></p>
          <p>Status: <strong>{booking?.status}</strong></p>
          <p>Total price: <strong>{booking?.totalPrice?.toLocaleString()}</strong></p>
          <Button onClick={() => navigate(`/bookings/${booking?.id}`)}>View Details</Button>
        </div>
      )}
    </div>
  );
};

export default BookingForm;