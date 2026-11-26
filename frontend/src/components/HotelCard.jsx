import React from 'react';
import { RatingStars } from './RatingStars';

const HotelCard = ({ hotel }) => {
  const [isFavorite, setIsFavorite] = React.useState(false);

  return (
    <div className="bg-white rounded-lg shadow-sm overflow-hidden transition-transform duration-200 hover:shadow-md hover:scale-101">
      <div className="relative">
        {/* Hotel image placeholder */}
        <div className="h-48 bg-gradient-to-b from-gray-100 to-gray-200">
          <img
            src={`/api/hotels/${hotel.id}/image`}
            alt={hotel.name}
            className="w-full h-48 object-cover"
            style={{ objectFit: 'cover' }}
          />
        </div>

        <div className="absolute bottom-0 left-0 right-0 bg-gradient-to-t from-gray-900/5 to-transparent p-4">
          <span className="text-sm font-medium text-white">{hotel.starRating}★</span>
        </div>
      </div>

      <div className="p-4">
        <h3 className="text-lg font-medium truncate">{hotel.name}</h3>
        <p className="text-sm text-gray-500 line-clamp-2">{hotel.description}</p>

        <div className="mt-3 flex items-center space-x-2">
          <span className="text-sm text-gray-500">{hotel.city}</span>
          <span className="text-sm font-medium text-primary">{hotel.pricePerNight?.toLocaleString()}</span>
        </div>
      </div>
    </div>
  );
};

export default HotelCard;