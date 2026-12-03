import React from 'react';
import { FaStar } from 'react-icons/fa';

const RatingDisplay = ({ rating }) => {
  const stars = [];

  for (let i = 1; i <= 5; i++) {
    stars.push(
      <span
        key={i}
        className={`text-xs ${i <= rating ? 'text-primary' : 'text-gray-300'}`}
      >
        <FaStar />
      </span>
    );
  }

  return (
    <div className="flex items-center">
      {stars}
      <span className="text-xs text-gray-400 ml-1">{rating}/5</span>
    </div>
  );
};

export default RatingDisplay;
