import React from 'react';
import { FaUser, FaStar } from 'react-icons/fa';

const ReviewCard = ({ review }) => {
  return (
    <div className="bg-white rounded-lg shadow-sm p-4 border-t border-primary">
      <div className="flex items-start">
        <div className="w-8 h-8 rounded-full bg-primary text-white flex items-center justify-center">
          <FaUser className="text-sm" /> {/* Avatar placeholder */}
        </div>

        <div className="ml-3">
          <div className="flex">
            <span className="font-medium">{review.userEmail}</span>
            <span className="text-sm text-gray-400 ml-1">{/* Date */}</span>
          </div>

          <div className="mt-1 flex">
            {/ Stars */}
            {[1, 2, 3, 4, 5].map((star) => (
              <span
                key={star}
                className={`text-xs ${star <= review.rating ? 'text-primary' : 'text-gray-300'}`}
                >
                  FaStar
                </span>
              ))}
            {/* Rating text */}
            <span className="text-xs text-gray-400 ml-1">{review.rating}/5</span>
          </div>

          <p className="mt-1 text-sm line-clamp-2">{review.comment}</p>
        </div>
      </div>
    </div>
  );
};

export default ReviewCard;