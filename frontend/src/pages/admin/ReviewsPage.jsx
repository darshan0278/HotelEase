import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { api } from '../../services/api';
import { ReviewResponse } from '../../dto/response/ReviewResponse';
import { Button } from 'react-bootstrap';
import { Alert } from 'react-bootstrap';
import { FaCheck, FaTimes, FaStar } from 'react-icons/fa';

const ReviewsPage = () => {
  const { isAuthenticated } = useAuth();
  const [reviews, setReviews] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [page, setPage] = useState(1);

  useEffect(() => {
    if (!isAuthenticated) return;

    const fetchReviews = async () => {
      try {
        const response = await api.reviews.list(page, 20);
        setReviews(response.data.content);
        setLoading(false);
      } catch (err) {
        setError('Failed to load reviews');
        setLoading(false);
      }
    };

    fetchReviews();
  }, [page, isAuthenticated]);

  const handleApprove = async (reviewId) => {
    try {
      await api.reviews.approve(reviewId);
      setReviews(reviews.map(r =>
        r.id === reviewId ? { ...r, isModerated: true, isPublished: true } : r
      ));
    } catch (err) {
      alert('Failed to approve review');
    }
  };

  const handleReject = async (reviewId) => {
    try {
      await api.reviews.reject(reviewId);
      setReviews(reviews.map(r =>
        r.id === reviewId ? { ...r, isModerated: false, isPublished: false } : r
      ));
    } catch (err) {
      alert('Failed to reject review');
    }
  };

  const filteredReviews = reviews.filter(r => {
    if (statusFilter === 'all') return true;
    if (statusFilter === 'moderated') return r.isModerated && r.isPublished;
    if (statusFilter === 'pending') return !r.isModerated;
    if (statusFilter === 'rejected') return !r.isModerated && !r.isPublished;
    return true;
  });

  const statusOptions = [
    { value: 'all', label: 'All' },
    { value: 'moderated', label: 'Approved' },
    { value: 'pending', label: 'Pending' },
    { value: 'rejected', label: 'Rejected' },
  };

  const getStatusBadge = (review) => {
    if (!review.isModerated && !review.isPublished) {
      return <span className="inline-flex px-2 py-1 text-xs font-semibold rounded-full bg-red-100 text-red-800">Rejected</span>;
    }
    if (!review.isModerated) {
      return <span className="inline-flex px-2 py-1 text-xs font-semibold rounded-full bg-yellow-100 text-yellow-800">Pending</span>;
    }
    return <span className="inline-flex px-2 py-1 text-xs font-semibold rounded-full bg-green-100 text-green-800">Approved</span>;
  };

  if (!isAuthenticated) {
    return <div className="text-center py-12 text-gray-500">Please login as admin</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Review Management</h1>
          <p className="text-gray-500">Moderate and manage customer reviews</p>
        </div>
      </div>

      <div className="bg-white rounded-lg shadow">
        <div className="p-4 border-b border-gray-200 flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="w-full md:w-1/3 px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary focus:border-primary"
          >
            <option value="all">All Reviews</option>
            <option value="moderated">Approved</option>
            <option value="pending">Pending</option>
            <option value="rejected">Rejected</option>
          </select>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr className="text-left text-sm font-medium text-gray-500 uppercase tracking-wider">
                <th className="px-6 py-3">Customer</th>
                <th className="px-6 py-3">Hotel</th>
                <th className="px-6 py-3">Rating</th>
                <th className="px-6 py-3">Title</th>
                <th className="px-6 py-3">Comment</th>
                <th className="px-6 py-3">Status</th>
                <th className="px-6 py-3">Date</th>
                <th className="px-6 py-3">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {filteredReviews.map((review) => (
                <tr key={review.id} className="hover:bg-gray-50">
                  <td className="px-6 py-4">
                    <div className="font-medium">{review.userFullName}</div>
                    <div className="text-sm text-gray-500">{review.userEmail}</div>
                  </td>
                  <td className="px-6 py-4">{review.hotelName}</td>
                  <td className="px-6 py-4">
                    <div className="flex">
                      {[1,2,3,4,5].map(star => (
                        <span key={star} className={`text-sm ${star <= review.rating ? 'text-yellow-400' : 'text-gray-300'}`}>★</span>
                      ))}
                    </div>
                  </td>
                  <td className="px-6 py-4 font-medium">{review.title}</td>
                  <td className="px-6 py-4 text-gray-500 max-w-xs truncate">{review.comment}</td>
                  <td className="px-6 py-4">
                    {review.isModerated ? (
                      review.isPublished ? (
                        <span className="inline-flex px-2 py-1 text-xs font-semibold rounded-full bg-green-100 text-green-800">Approved</span>
                      ) : (
                        <span className="inline-flex px-2 py-1 text-xs font-semibold rounded-full bg-red-100 text-red-800">Rejected</span>
                      )
                    ) : (
                      <span className="inline-flex px-2 py-1 text-xs font-semibold rounded-full bg-yellow-100 text-yellow-800">Pending</span>
                    )}
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-500">
                    {review.createdAt ? new Date(review.createdAt).toLocaleDateString() : 'N/A'}
                  </td>
                  <td className="px-6 py-4">
                    {!review.isModerated && (
                      <div className="flex space-x-2">
                        <button
                          onClick={() => handleApprove(review.id)}
                          className="text-green-600 hover:text-green-800 text-sm font-medium"
                        >
                          Approve
                        </button>
                        <button
                          onClick={() => handleReject(review.id)}
                          className="text-red-600 hover:text-red-800 text-sm font-medium ml-2"
                        >
                          Reject
                        </button>
                      )}
                      {review.isModerated && !review.isPublished && (
                        <button
                          onClick={() => handleApprove(review.id)}
                          className="text-green-600 hover:text-green-800 text-sm font-medium"
                        >
                          Approve
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            {filteredReviews.length === 0 && !loading && (
              <div className="p-12 text-center text-gray-500">
                No reviews found.
              </div>
            )}
          </table>
        </div>

        <div className="px-6 py-4 border-t border-gray-200 flex items-center justify-between">
          <span className="text-sm text-gray-500">
            Showing {filteredReviews.length} of {reviews.length} reviews
          </span>
          <div className="flex space-x-2">
            <button
              onClick={() => setPage(page - 1)}
              disabled={page === 1}
              className="px-3 py-1 text-sm border border-gray-300 rounded hover:bg-gray-100 disabled:opacity-50"
            >
              Previous
            </button>
            <button
              onClick={() => setPage(page + 1)}
              className="px-3 py-1 text-sm border border-gray-300 rounded hover:bg-gray-100"
            >
              Next
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default ReviewsPage;