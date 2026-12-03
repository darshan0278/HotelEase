import axios from 'axios';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use(async (config) => {
  if (['post', 'put', 'patch', 'delete'].includes(config.method)) {
    const { data: csrf } = await api.get('/auth/csrf');
    config.headers.set(csrf.headerName, csrf.token);
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      console.error('Authentication error - token may have expired');
    }
    if (error.response && error.response.status === 403) {
      console.error('Forbidden - insufficient permissions');
    }
    if (!error.response) {
      console.error('Network error - backend may be offline');
    }
    return Promise.reject(error);
  }
);

export const hotelApi = {
  list: (page = 0, size = 20, sort = 'name') =>
    api.get(`/hotels?page=${page}&size=${size}&sort=${sort}`),
  detail: (hotelId) => api.get(`/hotels/${hotelId}`),
  search: (query, page = 0, size = 20) =>
    api.get(`/hotels/search?q=${encodeURIComponent(query)}&page=${page}&size=${size}`),
  rooms: (hotelId, page = 0, size = 20, type, minPrice, maxPrice) => {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (type) params.append('type', type);
    if (minPrice != null) params.append('minPrice', String(minPrice));
    if (maxPrice != null) params.append('maxPrice', String(maxPrice));
    return api.get(`/hotels/${hotelId}/rooms?${params.toString()}`);
  },
};

export const roomApi = {
  listByHotel: (hotelId, page = 0, size = 20, filters = {}) =>
    api.get(`/hotels/${hotelId}/rooms`, { params: { ...filters, page, size } }),
  detail: (hotelId, roomId) => api.get(`/hotels/${hotelId}/rooms/${roomId}`),
};

export const bookingApi = {
  myBookings: (page = 0, size = 20) =>
    api.get(`/bookings/my?page=${page}&size=${size}`),
  bookingDetail: (bookingId) => api.get(`/bookings/${bookingId}`),
  create: (bookingData) => api.post('/bookings', bookingData),
  cancel: (bookingId, reason = 'Cancelled by customer') =>
    api.put(`/bookings/${bookingId}/cancel?reason=${encodeURIComponent(reason)}`),
  payCreate: (bookingId, method) =>
    api.post(`/bookings/${bookingId}/payments`, { method }),
  payProcess: (bookingId, request) =>
    api.post(`/bookings/${bookingId}/payments/process`, request),
  getPayment: (bookingId) => api.get(`/bookings/${bookingId}/payments`),
  checkAvailability: (hotelId, roomId, checkIn, checkOut) =>
    api.get(`/hotels/${hotelId}/rooms/${roomId}/availability?checkIn=${checkIn}&checkOut=${checkOut}`),
};

export const reviewApi = {
  hotelReviews: (hotelId, page = 0, size = 10) =>
    api.get(`/hotels/${hotelId}/reviews?page=${page}&size=${size}`),
  myReviews: (hotelId, page = 0, size = 10) =>
    api.get(`/hotels/${hotelId}/reviews/my?page=${page}&size=${size}`),
  submit: (hotelId, reviewData) =>
    api.post(`/hotels/${hotelId}/reviews`, reviewData),
  update: (hotelId, reviewId, request) =>
    api.put(`/hotels/${hotelId}/reviews/${reviewId}`, request),
  delete: (hotelId, reviewId) =>
    api.delete(`/hotels/${hotelId}/reviews/${reviewId}`),
};

export const useApi = () => ({
  availability: {
    check: bookingApi.checkAvailability,
  },
  booking: bookingApi,
  payment: {
    create: bookingApi.payCreate,
    process: bookingApi.payProcess,
    get: bookingApi.getPayment,
  },
  review: reviewApi,
});

api.dashboard = {
  getStats: () => api.get('/admin/dashboard'),
};

api.hotels = {
  list: (page = 0, size = 20, search) =>
    api.get(`/admin/hotels?page=${page}&size=${size}${search ? `&search=${encodeURIComponent(search)}` : ''}`),
  create: (data) => api.post('/admin/hotels', data),
  update: (id, data) => api.put(`/admin/hotels/${id}`, data),
  delete: (id) => api.delete(`/admin/hotels/${id}`),
};

api.rooms = {
  list: (hotelId, page = 0, size = 20, type, minPrice, maxPrice) =>
    api.get(`/admin/rooms/${hotelId}`, { params: { page, size, type: type || undefined, minPrice: minPrice || undefined, maxPrice: maxPrice || undefined } }),
  create: (hotelId, data) => api.post(`/admin/rooms/${hotelId}`, data),
  update: (roomId, data) => api.put(`/admin/rooms/${roomId}`, data),
  delete: (roomId) => api.delete(`/admin/rooms/${roomId}`),
};

api.bookings = {
  list: (page = 0, size = 20, status) =>
    api.get(`/admin/bookings?page=${page}&size=${size}${status ? `&status=${status}` : ''}`),
  updateStatus: (bookingId, status) =>
    api.put(`/admin/bookings/${bookingId}/status`, { status }),
};

api.reviews = {
  list: (page = 0, size = 20, isModerated) =>
    api.get(`/admin/reviews?page=${page}&size=${size}${isModerated != null ? `&isModerated=${isModerated}` : ''}`),
  approve: (reviewId) => api.put(`/admin/reviews/${reviewId}/approve`),
  reject: (reviewId) => api.put(`/admin/reviews/${reviewId}/reject`),
};

api.users = {
  list: (page, size, search) => api.get('/admin/customers', { params: { page, size, search } }),
  bookings: (id) => api.get('/admin/customers/' + id + '/bookings'),
  setActive: (id, active) => api.patch('/admin/customers/' + id, { active }),
};

export default api;
