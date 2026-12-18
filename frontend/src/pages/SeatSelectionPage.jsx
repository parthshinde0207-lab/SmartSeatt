import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { eventApi } from '../api/eventApi';
import { bookingApi } from '../api/bookingApi';
import { getErrorMessage } from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';
import SeatGrid from '../components/SeatGrid';
import SeatLegend from '../components/SeatLegend';
import { formatCurrency, formatDateTime } from '../utils/formatters';

const MAX_SEATS_PER_BOOKING = 10;

export default function SeatSelectionPage() {
  const { eventId } = useParams();
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [seatMap, setSeatMap] = useState(null);
  const [selectedIds, setSelectedIds] = useState([]);
  const [loading, setLoading] = useState(true);
  const [locking, setLocking] = useState(false);
  const [error, setError] = useState('');

  const loadSeatMap = useCallback(async () => {
    setError('');
    try {
      const data = await eventApi.getEventSeats(eventId);
      setSeatMap(data);
      // Drop any selected IDs that became unavailable after a refresh.
      setSelectedIds((prev) =>
        prev.filter((id) => {
          const match = data.seats.find((s) => s.eventSeatId === id);
          return match && (match.status === 'AVAILABLE' || match.lockedByCurrentUser);
        })
      );
    } catch (err) {
      setError(getErrorMessage(err, 'Could not load seat map.'));
    } finally {
      setLoading(false);
    }
  }, [eventId]);

  useEffect(() => {
    loadSeatMap();
  }, [loadSeatMap]);

  const handleToggleSeat = (seat) => {
    setError('');
    setSelectedIds((prev) => {
      if (prev.includes(seat.eventSeatId)) {
        return prev.filter((id) => id !== seat.eventSeatId);
      }
      if (prev.length >= MAX_SEATS_PER_BOOKING) {
        setError(`You can select at most ${MAX_SEATS_PER_BOOKING} seats in one booking.`);
        return prev;
      }
      return [...prev, seat.eventSeatId];
    });
  };

  const selectedSeats = useMemo(() => {
    if (!seatMap) return [];
    return seatMap.seats.filter((s) => selectedIds.includes(s.eventSeatId));
  }, [seatMap, selectedIds]);

  const totalAmount = useMemo(
    () => selectedSeats.reduce((sum, s) => sum + Number(s.price), 0),
    [selectedSeats]
  );

  const handleLockAndProceed = async () => {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: location } });
      return;
    }
    if (selectedIds.length === 0) return;

    setLocking(true);
    setError('');
    try {
      const booking = await bookingApi.lockSeats({
        eventId: Number(eventId),
        eventSeatIds: selectedIds,
      });
      navigate(`/checkout/${booking.id}`);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not lock selected seats.'));
      // Refresh seat map immediately so newly taken seats show updated status.
      await loadSeatMap();
    } finally {
      setLocking(false);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12 text-center text-sm text-slate-500">
        Loading interactive seat map...
      </div>
    );
  }

  if (!seatMap) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12">
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
          {error || 'Seat map unavailable'}
        </div>
        <Link to="/" className="mt-4 inline-block text-sm font-semibold text-indigo-600 hover:underline">
          ← Back to events
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <Link to={`/events/${eventId}`} className="text-sm font-medium text-indigo-600 hover:underline">
            ← Back to event details
          </Link>
          <h1 className="mt-1 text-2xl font-extrabold text-slate-900">{seatMap.eventTitle}</h1>
          <p className="text-sm text-slate-600">
            {seatMap.venueName}, {seatMap.city} · {formatDateTime(seatMap.eventDate)}
          </p>
        </div>

        <button
          type="button"
          onClick={loadSeatMap}
          className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
        >
          ↻ Refresh Live Seats
        </button>
      </div>

      <div className="mb-6 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
        <SeatLegend />
        <span className="text-xs text-slate-500">Max {MAX_SEATS_PER_BOOKING} seats per booking</span>
      </div>

      {error && (
        <div className="mb-6 rounded-2xl border border-rose-200 bg-rose-50 p-4 text-sm font-medium text-rose-700">
          {error}
        </div>
      )}

      <div className="grid gap-8 lg:grid-cols-[1fr_320px]">
        <div>
          <SeatGrid seats={seatMap.seats} selectedIds={selectedIds} onToggleSeat={handleToggleSeat} />
        </div>

        <aside className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-sm lg:sticky lg:top-24">
          <h2 className="text-lg font-bold text-slate-900">Your Selection</h2>

          {selectedSeats.length === 0 ? (
            <p className="mt-3 text-sm text-slate-500">
              Click available green seats on the map to select them.
            </p>
          ) : (
            <ul className="mt-4 divide-y divide-slate-100">
              {selectedSeats.map((s) => (
                <li key={s.eventSeatId} className="flex items-center justify-between py-2.5 text-sm">
                  <span className="font-medium text-slate-800">
                    {s.section} · Row {s.rowLabel} Seat {s.seatNumber}
                  </span>
                  <span className="font-semibold text-slate-900">{formatCurrency(s.price)}</span>
                </li>
              ))}
            </ul>
          )}

          <div className="mt-5 border-t border-slate-200 pt-4">
            <div className="flex items-center justify-between text-base font-bold text-slate-900">
              <span>Total ({selectedSeats.length})</span>
              <span>{formatCurrency(totalAmount)}</span>
            </div>

            <button
              type="button"
              disabled={selectedSeats.length === 0 || locking || seatMap.eventStatus !== 'UPCOMING'}
              onClick={handleLockAndProceed}
              className="mt-5 w-full rounded-xl bg-indigo-600 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-500 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {locking
                ? 'Locking Seats...'
                : isAuthenticated
                  ? 'Hold Seats & Checkout →'
                  : 'Login to Reserve Seats'}
            </button>

            <p className="mt-3 text-center text-xs text-slate-500">
              Seats are held for 10 minutes once you proceed.
            </p>
          </div>
        </aside>
      </div>
    </div>
  );
}
