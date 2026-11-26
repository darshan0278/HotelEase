import axios from 'axios';
import { useAuth } from '../context/AuthContext';

// Axios instance with credentialed requests for HttpOnly cookie auth
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  withCredentials: true, // Send HttpOnly cookies with requests
  headers: {
    'Content-Type': 'application/json',
  },
);

// Centralized error handling
api.interceptors.response.use(
  (response) => response,
  (error) => {
    // Handle authentication errors (401)
    if (error.response && error.response.status === 401) {
      // Could redirect to login or clear auth state
      console.error('Authentication error - token may have expired');
    }

    // Handle 403 forbidden errors
    if (error.response && error.response.status === 403) {
      console.error('Forbidden - insufficient permissions');
    }

    // Handle network errors
    if (!error.response) {
      console.error('Network error - please check your connection');
    }

    return Promise.reject(error);
  }
);

export default api;

// Helper functions for API calls
export const get = async (endpoint) => {
  return api.get(endpoint);
};

export const post = async (endpoint, data) => {
  return api.post(endpoint, data);
};

export const put = async (endpoint, data) => {
  return api.put(endpoint, data);
};

export const del = async (endpoint) => {
  return api.delete(endpoint);
};

// Specific API methods for HotelEase
export const hotelApi = {
  list: (page = 1, size = 20, sort = 'name') =>
    api.get(`/hotels?page=${page}&size=${size}&sort=${sort}`),

  detail: (hotelId) => api.get(`/hotels/${hotId}`),

  search: (query, page = 1, size = 20) =>
    api.get(`/hotels/search?q=${query}&page=${page}&size=${size}`),

  rooms: (hotelId, page = 1, size = 20, type, minPrice, maxPrice) => {
    const params = new URLSearchParams();
    if (type) params.append('type', type);
    if (minPrice) params.append('minPrice', minPrice.toString());
    if (maxPrice) params.append('maxPrice', maxPrice.toString());
    return api.get(`/hotels/${hotelId}/rooms?${params.toString()}`);
  },
};

export const bookingApi = {
  myBookings: (page = 1, size = 20) =>
    api.get(`/bookings/my?page=${page}&size=${size}`),

  bookingDetail: (bookingId) => api.get(`/bookings/${bookingId}`),

  create: (bookingData) => api.post('/api/bookings', bookingData),

  cancel: (bookingId, reason) =>
    api.post(`/api/bookings/${bookingId}/cancel?reason=${reason}`),

  payCreate: (bookingId, method) =>
    api.post(`/api/bookings/${bookingId}/payments`, { method }),

  payProcess: (bookingId, request) =>
    api.post(`/api/bookings/${bookingId}/payments/process`, request),

  getPayment: (bookingId) => api.get(`/api/bookings/${bookingId}/payments`),
};

export const reviewApi = {
  hotelReviews: (hotelId, page = 1, size = 10) =>
    api.get(`/api/hotels/${hotelId}/reviews?page=${page}&size=${size}`),

  myReviews: (page = 1, size = 10) => api.get(`/api/reviews/my?page=${page}&size=${size}`),

  submit: (hotelId, reviewData) =>
    api.post(`/api/hotels/${hotelId}/reviews`, reviewData),

  update: (reviewId, request, userId) =>
    api.put(`/api/reviews/${reviewId}`, request),

  delete: (reviewId, userId) => api.delete(`/api/reviews/${reviewId}`),

  averageRating: (hotelId) => api.get(`/api/hotels/${hotelId}/rating`),
};