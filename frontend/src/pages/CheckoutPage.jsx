import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { bookingApi } from '../api/bookingApi';
import { getErrorMessage } from '../api/axiosClient';
import LockCountdownTimer from '../components/LockCountdownTimer';
import { formatCurrency, formatDateTime } from '../utils/formatters';

const PAYMENT_METHODS = ['CARD', 'UPI', 'NET_BANKING'];

export default function CheckoutPage() {
  const { bookingId } = useParams();
  const navigate = useNavigate();

  const [booking, setBooking] = useState(null);
  const [paymentMethod, setPaymentMethod] = useState('CARD');
  const [simulateFailure, setSimulateFailure] = useState(false);
  const [expired, setExpired] = useState(false);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    async function loadBooking() {
      setLoading(true);
      setError('');
      try {
        const data = await bookingApi.getBookingById(bookingId);
        if (active) {
          setBooking(data);
          if (data.status === 'EXPIRED') setExpired(true);
        }
      } catch (err) {
        if (active) setError(getErrorMessage(err, 'Could not load booking details.'));
      } finally {
        if (active) setLoading(false);
      }
    }
    loadBooking();
    return () => {
      active = false;
    };
  }, [bookingId]);

  const handleTimerExpire = useCallback(() => {
    setExpired(true);
  }, []);

  const handleConfirmPayment = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      const updated = await bookingApi.confirmBooking(bookingId, {
        paymentMethod,
        simulateFailure,
      });
      setBooking(updated);
    } catch (err) {
      setError(getErrorMessage(err, 'Payment failed.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleCancelHold = async () => {
    setSubmitting(true);
    setError('');
    try {
      await bookingApi.cancelBooking(bookingId);
      navigate(`/events/${booking.eventId}/seats`);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not release seats.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-12 text-center text-sm text-slate-500">
        Loading checkout...
      </div>
    );
  }

  if (!booking) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-12">
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
          {error || 'Booking not found'}
        </div>
      </div>
    );
  }

  if (booking.status === 'CONFIRMED') {
    return (
      <div className="mx-auto max-w-2xl px-4 py-10">
        <div className="rounded-3xl border border-emerald-200 bg-white p-8 shadow-sm">
          <div className="inline-flex rounded-full bg-emerald-100 px-3 py-1 text-xs font-bold text-emerald-700">
            BOOKING CONFIRMED
          </div>
          <h1 className="mt-3 text-2xl font-extrabold text-slate-900">You&apos;re going to {booking.eventTitle}!</h1>
          <p className="mt-1 text-sm text-slate-600">
            Booking Reference:{' '}
            <span className="font-mono font-bold text-slate-900">{booking.bookingReference}</span>
          </p>

          <div className="mt-6 rounded-2xl bg-slate-50 p-5 text-sm">
            <p className="font-semibold text-slate-900">{booking.venueName} · {booking.city}</p>
            <p className="text-slate-600">{formatDateTime(booking.eventDate)}</p>
            <div className="mt-3 flex flex-wrap gap-2">
              {booking.seats.map((s) => (
                <span
                  key={s.eventSeatId}
                  className="rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-800"
                >
                  {s.section} {s.rowLabel}{s.seatNumber}
                </span>
              ))}
            </div>
            {booking.payment && (
              <p className="mt-4 text-xs text-slate-600">
                Paid {formatCurrency(booking.payment.amount)} via {booking.payment.paymentMethod} ·{' '}
                <span className="font-mono">{booking.payment.transactionId}</span>
              </p>
            )}
          </div>

          <div className="mt-6 flex flex-wrap gap-3">
            <Link
              to="/my-bookings"
              className="rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-500"
            >
              View My Bookings
            </Link>
            <Link
              to="/"
              className="rounded-xl border border-slate-300 px-5 py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-100"
            >
              Browse More Events
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-3xl px-4 py-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900">Complete Your Booking</h1>
          <p className="text-sm text-slate-600">
            Reference: <span className="font-mono font-semibold">{booking.bookingReference}</span>
          </p>
        </div>

        {booking.status === 'PENDING' && booking.lockExpiresAt && (
          <LockCountdownTimer expiresAt={booking.lockExpiresAt} onExpire={handleTimerExpire} />
        )}
      </div>

      {error && (
        <div className="mb-6 rounded-2xl border border-rose-200 bg-rose-50 p-4 text-sm font-medium text-rose-700">
          {error}
        </div>
      )}

      {(expired || booking.status !== 'PENDING') && (
        <div className="mb-6 rounded-2xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-900">
          <p className="font-bold">This seat hold is no longer active ({expired ? 'EXPIRED' : booking.status}).</p>
          <p className="mt-1">Please return to the seat map to pick available seats again.</p>
          <Link
            to={`/events/${booking.eventId}/seats`}
            className="mt-3 inline-block rounded-xl bg-amber-700 px-4 py-2 text-xs font-semibold text-white hover:bg-amber-600"
          >
            Return to Seat Map
          </Link>
        </div>
      )}

      <div className="grid gap-6 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="text-base font-bold text-slate-900">Order Summary</h2>
          <p className="mt-1 text-sm font-medium text-slate-700">{booking.eventTitle}</p>
          <p className="text-xs text-slate-500">
            {booking.venueName}, {booking.city} · {formatDateTime(booking.eventDate)}
          </p>

          <ul className="mt-4 divide-y divide-slate-100">
            {booking.seats.map((s) => (
              <li key={s.eventSeatId} className="flex justify-between py-2.5 text-sm">
                <span>
                  {s.section} · Row {s.rowLabel} Seat {s.seatNumber}
                </span>
                <span className="font-semibold">{formatCurrency(s.price)}</span>
              </li>
            ))}
          </ul>

          <div className="mt-4 flex justify-between border-t border-slate-200 pt-4 text-base font-bold text-slate-900">
            <span>Total Payable</span>
            <span>{formatCurrency(booking.totalAmount)}</span>
          </div>
        </div>

        <form onSubmit={handleConfirmPayment} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="text-base font-bold text-slate-900">Simulated Payment</h2>
          <p className="mt-1 text-xs text-slate-500">
            No real money is charged. Choose a method below to test checkout.
          </p>

          <div className="mt-4 space-y-2">
            {PAYMENT_METHODS.map((method) => (
              <label
                key={method}
                className={`flex cursor-pointer items-center justify-between rounded-xl border px-4 py-3 text-sm font-medium transition ${
                  paymentMethod === method
                    ? 'border-indigo-600 bg-indigo-50 text-indigo-900'
                    : 'border-slate-200 hover:bg-slate-50'
                }`}
              >
                <span>{method.replace('_', ' ')}</span>
                <input
                  type="radio"
                  name="paymentMethod"
                  value={method}
                  checked={paymentMethod === method}
                  onChange={() => setPaymentMethod(method)}
                />
              </label>
            ))}
          </div>

          <label className="mt-4 flex items-center gap-2 text-xs text-slate-600">
            <input
              type="checkbox"
              checked={simulateFailure}
              onChange={(e) => setSimulateFailure(e.target.checked)}
            />
            Simulate declined payment (tests retry while hold stays active)
          </label>

          <button
            type="submit"
            disabled={submitting || expired || booking.status !== 'PENDING'}
            className="mt-6 w-full rounded-xl bg-indigo-600 py-3 text-sm font-semibold text-white transition hover:bg-indigo-500 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {submitting ? 'Processing...' : `Pay ${formatCurrency(booking.totalAmount)} & Confirm`}
          </button>

          {booking.status === 'PENDING' && !expired && (
            <button
              type="button"
              disabled={submitting}
              onClick={handleCancelHold}
              className="mt-3 w-full rounded-xl border border-slate-300 py-2.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
            >
              Cancel Hold & Release Seats
            </button>
          )}
        </form>
      </div>
    </div>
  );
}
