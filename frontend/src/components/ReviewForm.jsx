import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';
import { useApi } from '../services/api';
import { ReviewRequest } from '../dto/request/ReviewRequest';
import { ReviewResponse } from '../dto/response/ReviewResponse';
import { FaStar, FaReply, FaTimes } from 'react-icons/fa';
import { Button } from 'react-bootstrap';
import { FormGroup, FormLabel, Row, Col, Alert } from 'react-bootstrap';

const ReviewForm = ({ hotelId }) => {
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const api = useApi();

  const [rating, setRating] = useState(3);
  const [title, setTitle] = useState('');
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setIsSubmitting(true);

    if (!title.trim()) {
      setError('Title is required');
      setIsSubmitting(false);
      return;
    }

    if (!comment.trim()) {
      setError('Comment is required');
      setIsSubmitting(false);
      return;
    }

    if (rating < 1 || rating > 5) {
      setError('Rating must be between 1 and 5');
      setIsSubmitting(false);
      return;
    }

    try {
      const response = await api.review.submit(hotelId, {
        rating,
        title,
        comment,
      });
      setSuccess('Review submitted successfully!');
      setIsSubmitting(false);

      // Navigate away after delay
      setTimeout(() => {
        navigate(`/hotels/${hotelId}/reviews`);
      }, 2000);
    } catch (err) {
      setError('Failed to submit review. Please try again.');
      setIsSubmitting(false);
    }
  };

  return (
    <div className="max-w-md mx-auto py-8">
      <Card>
        <Card.Body>
          <h4 className="mb-3">Write a Review</h4>

          {error && (
            <Alert variant="danger" dismissal>Error: {error}</Alert>
          )}

          {success && (
            <Alert variant="success" dismissal>Success: {success}</Alert>
          )}

          <form onSubmit={handleSubmit}>
            <FormGroup row>
              <FormLabel sm={2}>Rating</FormLabel>
              <Col sm={4}>
                <div>
                  {[1, 2, 3, 4, 4].map((r) => (
                    <span
                      key={r}
                      onClick={() => setRating(r)}
                      className={`text-xs ${
                        r <= rating ? 'text-primary' : 'text-gray-300'
                      }`}
                      style={{ cursor: 'pointer' }}
                    >
                      FaStar
                    </span>
                  ))}
                  <span className="mx-1">/ 5</span>
                </div>
              </FormGroup>

              <FormGroup row>
                <FormLabel sm={2}>Title</FormLabel>
                <Col sm={10}>
                  <Input
                    placeholder="Brief title for your review"
                    value={title}
                    onChange={(e) => setTitle(e.target.value)}
                    required
                  />
                </Col>
              </FormGroup>

              <FormGroup row>
                <FormLabel sm={2}>Comment</FormLabel>
                <Col sm={10}>
                  <Input
                    placeholder="Share your experience..."
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                    rows={3}
                    required
                  />
                </Col>
              </FormGroup>

              <Button type="submit" width="100%" disabled={isSubmitting}>
                {isSubmitting ? 'Submitting...' : 'Submit Review'}
              </Button>
            </FormGroup>
          </form>
        </Card.Body>
      </Card>
    </div>
  );
};

export default ReviewForm;