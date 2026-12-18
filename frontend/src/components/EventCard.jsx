import { Link } from 'react-router-dom';
import { formatCurrency, formatDateTime } from '../utils/formatters';

export default function EventCard({ event }) {
  const soldOut = event.availableSeats === 0;
  const priceLabel =
    event.minPrice === event.maxPrice
      ? formatCurrency(event.minPrice)
      : `${formatCurrency(event.minPrice)} - ${formatCurrency(event.maxPrice)}`;

  return (
    <article className="flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm transition hover:-translate-y-0.5 hover:shadow-md">
      <div className="relative h-44 w-full bg-gradient-to-br from-indigo-600 via-violet-600 to-slate-900">
        {event.imageUrl ? (
          <img src={event.imageUrl} alt={event.title} className="h-full w-full object-cover" />
        ) : (
          <div className="flex h-full items-center justify-center px-6 text-center text-lg font-bold text-white/90">
            {event.title}
          </div>
        )}
        <span className="absolute top-3 left-3 rounded-full bg-slate-950/75 px-3 py-1 text-xs font-semibold tracking-wide text-white backdrop-blur">
          {event.category}
        </span>
      </div>

      <div className="flex flex-1 flex-col justify-between p-5">
        <div>
          <h3 className="text-lg font-bold text-slate-900">{event.title}</h3>
          <p className="mt-1 text-sm text-slate-600">{formatDateTime(event.eventDate)}</p>
          <p className="mt-1 text-sm font-medium text-slate-700">
            {event.venueName} · {event.city}
          </p>
        </div>

        <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
          <div>
            <p className="text-xs text-slate-500">From</p>
            <p className="text-base font-bold text-slate-900">{priceLabel}</p>
            <p className={`text-xs font-medium ${soldOut ? 'text-rose-600' : 'text-emerald-600'}`}>
              {soldOut ? 'Sold out' : `${event.availableSeats} / ${event.totalSeats} seats left`}
            </p>
          </div>

          <Link
            to={`/events/${event.id}`}
            className="rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-indigo-500"
          >
            View Event
          </Link>
        </div>
      </div>
    </article>
  );
}
