import React from 'react';
import { Link } from 'react-router-dom';
import RatingDisplay from './RatingDisplay';

const HotelCard = ({ hotel }) => {
  return (
    <div className="bg-white rounded-lg shadow-sm overflow-hidden transition-transform duration-200 hover:shadow-md">
      <div className="relative">
        <div className="h-48 bg-gradient-to-b from-gray-100 to-gray-200 flex items-center justify-center">
          <span className="text-4xl">🏨</span>
        </div>

        {hotel.starRating != null && (
          <div className="absolute bottom-2 left-2 bg-black/60 px-2 py-1 rounded">
            <span className="text-sm font-medium text-white">{hotel.starRating}★</span>
          </div>
        )}
      </div>

      <div className="p-4">
        <h3 className="text-lg font-medium truncate"><Link to={'/hotels/' + hotel.id}>{hotel.name}</Link></h3>
        <p className="text-sm text-gray-500 line-clamp-2">{hotel.description}</p>

        <div className="mt-3 flex items-center justify-between">
          <span className="text-sm text-gray-500">{hotel.city}</span>
          <RatingDisplay rating={hotel.starRating || 0} />
        </div>
      </div>
    </div>
  );
};

export default HotelCard;
