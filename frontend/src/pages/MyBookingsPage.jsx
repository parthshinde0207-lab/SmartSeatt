import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { bookingApi } from '../api/bookingApi';
import { getErrorMessage } from '../api/axiosClient';
import { formatCurrency, formatDateTime } from '../utils/formatters';

const STATUS_BADGE = {
  CONFIRMED: 'bg-emerald-100 text-emerald-800',
  PENDING: 'bg-amber-100 text-amber-800',
  CANCELLED: 'bg-rose-100 text-rose-700',
  EXPIRED: 'bg-slate-200 text-slate-600',
};

export default function MyBookingsPage() {
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');

  const loadBookings = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await bookingApi.getMyBookings();
      setBookings(data);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not load your bookings.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadBookings();
  }, []);

  const handleCancel = async (bookingId) => {
    if (!window.confirm('Cancel this booking and release its seats?')) return;
    setBusyId(bookingId);
    setError('');
    try {
      const updated = await bookingApi.cancelBooking(bookingId);
      setBookings((prev) => prev.map((b) => (b.id === bookingId ? updated : b)));
    } catch (err) {
      setError(getErrorMessage(err, 'Could not cancel booking.'));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900">My Bookings</h1>
          <p className="text-sm text-slate-600">View your tickets, pending holds, and refunds.</p>
        </div>
        <Link
          to="/"
          className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100"
        >
          Browse Events
        </Link>
      </div>

      {error && (
        <div className="mb-5 rounded-2xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="space-y-4">
          {[1, 2].map((n) => (
            <div key={n} className="h-36 animate-pulse rounded-2xl bg-slate-200" />
          ))}
        </div>
      ) : bookings.length === 0 ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center">
          <p className="text-base font-semibold text-slate-800">You don&apos;t have any bookings yet.</p>
          <Link
            to="/"
            className="mt-4 inline-block rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-500"
          >
            Explore Events
          </Link>
        </div>
      ) : (
        <div className="space-y-5">
          {bookings.map((booking) => (
            <article
              key={booking.id}
              className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <div className="flex flex-wrap items-center gap-2.5">
                    <span
                      className={`rounded-full px-3 py-0.5 text-xs font-bold ${
                        STATUS_BADGE[booking.status] || 'bg-slate-100 text-slate-700'
                      }`}
                    >
                      {booking.status}
                    </span>
                    <span className="font-mono text-xs font-semibold text-slate-500">
                      Ref: {booking.bookingReference}
                    </span>
                  </div>
                  <h2 className="mt-2 text-lg font-bold text-slate-900">{booking.eventTitle}</h2>
                  <p className="text-sm text-slate-600">
                    {booking.venueName}, {booking.city} · {formatDateTime(booking.eventDate)}
                  </p>
                </div>

                <div className="text-right">
                  <p className="text-lg font-extrabold text-slate-900">
                    {formatCurrency(booking.totalAmount)}
                  </p>
                  {booking.payment && (
                    <p className="text-xs text-slate-500">
                      {booking.payment.paymentMethod} · {booking.payment.status}
                    </p>
                  )}
                </div>
              </div>

              <div className="mt-4 flex flex-wrap gap-2">
                {booking.seats.map((s) => (
                  <span
                    key={s.eventSeatId}
                    className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-semibold text-slate-700"
                  >
                    {s.section} {s.rowLabel}{s.seatNumber} ({formatCurrency(s.price)})
                  </span>
                ))}
              </div>

              {(booking.status === 'PENDING' || booking.status === 'CONFIRMED') && (
                <div className="mt-5 flex flex-wrap items-center justify-end gap-3 border-t border-slate-100 pt-4">
                  {booking.status === 'PENDING' && (
                    <Link
                      to={`/checkout/${booking.id}`}
                      className="rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-500"
                    >
                      Complete Payment
                    </Link>
                  )}
                  <button
                    type="button"
                    disabled={busyId === booking.id}
                    onClick={() => handleCancel(booking.id)}
                    className="rounded-xl border border-rose-300 px-4 py-2 text-xs font-semibold text-rose-700 transition hover:bg-rose-50 disabled:opacity-50"
                  >
                    {busyId === booking.id
                      ? 'Cancelling...'
                      : booking.status === 'CONFIRMED'
                        ? 'Cancel Booking & Refund'
                        : 'Cancel Hold'}
                  </button>
                </div>
              )}
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
