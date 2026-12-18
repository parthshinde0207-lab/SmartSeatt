import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { eventApi } from '../api/eventApi';
import { getErrorMessage } from '../api/axiosClient';
import { formatCurrency, formatDateTime } from '../utils/formatters';

export default function EventDetailsPage() {
  const { eventId } = useParams();
  const [event, setEvent] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      setError('');
      try {
        const data = await eventApi.getEventById(eventId);
        if (active) setEvent(data);
      } catch (err) {
        if (active) setError(getErrorMessage(err, 'Could not load event details.'));
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, [eventId]);

  if (loading) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12 text-center text-sm text-slate-500">
        Loading event details...
      </div>
    );
  }

  if (error || !event) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12">
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
          {error || 'Event not found'}
        </div>
        <Link to="/" className="mt-4 inline-block text-sm font-semibold text-indigo-600 hover:underline">
          ← Back to events
        </Link>
      </div>
    );
  }

  const priceRange =
    event.minPrice === event.maxPrice
      ? formatCurrency(event.minPrice)
      : `${formatCurrency(event.minPrice)} – ${formatCurrency(event.maxPrice)}`;

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <Link to="/" className="text-sm font-medium text-indigo-600 hover:underline">
        ← Back to all events
      </Link>

      <div className="mt-4 overflow-hidden rounded-3xl border border-slate-200 bg-white shadow-sm">
        <div className="bg-gradient-to-r from-indigo-700 via-violet-700 to-slate-900 px-8 py-10 text-white">
          <span className="inline-block rounded-full bg-white/15 px-3 py-1 text-xs font-semibold tracking-wide">
            {event.category}
          </span>
          <h1 className="mt-3 text-3xl font-extrabold">{event.title}</h1>
          <p className="mt-2 text-sm text-indigo-100">{formatDateTime(event.eventDate)}</p>
        </div>

        <div className="space-y-6 p-8">
          <p className="text-base leading-relaxed text-slate-700">
            {event.description || 'No description provided for this event.'}
          </p>

          <div className="grid gap-4 rounded-2xl bg-slate-50 p-5 sm:grid-cols-3">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Venue</p>
              <p className="mt-1 font-semibold text-slate-900">{event.venueName}</p>
              <p className="text-xs text-slate-600">
                {event.venueAddress}, {event.city}
              </p>
            </div>

            <div>
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Ticket Prices
              </p>
              <p className="mt-1 text-lg font-bold text-slate-900">{priceRange}</p>
            </div>

            <div>
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Availability
              </p>
              <p className="mt-1 text-lg font-bold text-emerald-600">
                {event.availableSeats} / {event.totalSeats} seats
              </p>
            </div>
          </div>

          <div className="flex items-center justify-end gap-4 pt-2">
            {event.status !== 'UPCOMING' ? (
              <span className="rounded-xl bg-rose-100 px-5 py-3 text-sm font-semibold text-rose-700">
                Event {event.status}
              </span>
            ) : (
              <Link
                to={`/events/${event.id}/seats`}
                className="rounded-xl bg-indigo-600 px-6 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-500"
              >
                Select Seats →
              </Link>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
