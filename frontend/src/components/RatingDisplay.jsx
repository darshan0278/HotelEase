import React from 'react';

const RatingDisplay = ({ rating }) => {
  const stars = [];

  for (let i = 1; i <= 5; i++) {
    stars.push(
      <span
        key={star}
        className={`text-xs ${
          i <= rating ? 'text-primary' : 'text-gray-300'
        }`}
        >
          FaStar
        </span>
      )
  }

  return (
    <div className="flex">
      {stars}
      <span className="text-xs text-gray-400 ml-1">{rating}/5</span>
    </div>
  );
};

export default RatingDisplay;