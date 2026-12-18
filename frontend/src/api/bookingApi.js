import axiosClient from './axiosClient';

export const bookingApi = {
  lockSeats: (payload) => axiosClient.post('/bookings/lock', payload).then((res) => res.data),
  confirmBooking: (bookingId, payload) =>
    axiosClient.post(`/bookings/${bookingId}/confirm`, payload).then((res) => res.data),
  cancelBooking: (bookingId) => axiosClient.post(`/bookings/${bookingId}/cancel`).then((res) => res.data),
  getMyBookings: () => axiosClient.get('/bookings/my').then((res) => res.data),
  getBookingById: (bookingId) => axiosClient.get(`/bookings/${bookingId}`).then((res) => res.data),
};
