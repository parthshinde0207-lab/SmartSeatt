import axiosClient from './axiosClient';

export const eventApi = {
  getEvents: (params = {}) => axiosClient.get('/events', { params }).then((res) => res.data),
  getEventById: (eventId) => axiosClient.get(`/events/${eventId}`).then((res) => res.data),
  getEventSeats: (eventId) => axiosClient.get(`/events/${eventId}/seats`).then((res) => res.data),
};
