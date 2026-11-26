import React from 'react';

const BookingCard = ({ booking }) => {
  const statusMap = {
    PENDING: 'Pending',
    CONFIRMED: 'Confirmed',
    CANCELLED: 'Cancelled',
    COMPLETED: 'Completed',
  };

  const statusClass = {
    PENDING: 'text-yellow-500',
    CONFIRMED: 'text-green-500',
    CANCELLED: 'text-red-500',
    COMPLETED: 'text-gray-400',
  };

  const statusTextClass = statusMap[booking.status]
    ? `text-${statusMap[booking.status]}-500`
    : 'text-gray-500';

  return (
    <div className="bg-white rounded-lg shadow-sm p-4">
      <div className="flex flex-col">
        <div className="flex justify-between items-start mb-2">
          <span className="font-medium">{booking.hotelName}</span>
          <span className={statusClass}>{statusMap[booking.status]}</span>
        </div>

        <p className="text-sm text-gray-400 mb-1">
          <FaCalendarAlt className="mr-1" /> {booking.checkIn.toLocaleDateString()} -
          {booking.checkOut.toLocaleDateString()}
        </p>

        <p className="text-sm text-gray-400">
          <FaUserCircle className="mr-1" /> {booking.guests} guests
        </p>

        <p className="mt-2 text-lg font-medium text-primary">
          <FaCurrency className="mr-1" /> {booking.totalPrice?.toLocaleString()}
        </p>
      </div>
    </div>
  );
};

export default BookingCard;