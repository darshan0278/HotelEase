import React from 'react';

const RoomCard = ({ room }) => {
  const [isFavorite, setIsFavorite] = React.useState(false);

  return (
    <div className="bg-white rounded-lg shadow-sm overflow-hidden transition-transform duration-200 hover:shadow-md hover:scale-101">
      <div className="h-48 bg-gradient-to-b from-gray-100 to-gray-200">
        {/* Room image placeholder */}
      </div>

      <div className="p-4">
        <h3 className="text-lg font-medium">{room.name}</h3>
        <p className="text-sm text-gray-500">{room.type}</p>
        <p className="text-primary font-medium">{room.pricePerNight?.toLocaleString()}</p>
        <p className="text-sm text-gray-400">
          Capacity: {room.capacity} guests · {room.quantity} rooms available
        </p>
      </div>
    </div>
  );
};

export default RoomCard;