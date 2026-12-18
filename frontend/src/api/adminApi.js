import axiosClient from './axiosClient';

export const adminApi = {
  createVenue: (payload) => axiosClient.post('/admin/venues', payload).then((res) => res.data),
  getVenues: () => axiosClient.get('/admin/venues').then((res) => res.data),
  createEvent: (payload) => axiosClient.post('/admin/events', payload).then((res) => res.data),
  cancelEvent: (eventId) => axiosClient.patch(`/admin/events/${eventId}/cancel`).then((res) => res.data),
  getAllBookings: () => axiosClient.get('/admin/bookings').then((res) => res.data),
};
