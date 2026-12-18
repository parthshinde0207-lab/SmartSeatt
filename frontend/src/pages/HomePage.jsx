import { useEffect, useState } from 'react';
import { eventApi } from '../api/eventApi';
import { getErrorMessage } from '../api/axiosClient';
import EventCard from '../components/EventCard';

const CATEGORIES = ['ALL', 'MUSIC', 'TECH', 'SPORTS', 'COMEDY', 'THEATER'];

export default function HomePage() {
  const [events, setEvents] = useState([]);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    const timer = setTimeout(async () => {
      setLoading(true);
      setError('');
      try {
        const params = {};
        if (search.trim()) params.search = search.trim();
        if (category !== 'ALL') params.category = category;
        const data = await eventApi.getEvents(params);
        if (active) setEvents(data);
      } catch (err) {
        if (active) setError(getErrorMessage(err, 'Could not load events. Is the backend running?'));
      } finally {
        if (active) setLoading(false);
      }
    }, 200);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [search, category]);

  return (
    <div className="mx-auto max-w-6xl px-4 py-8">
      <section className="rounded-3xl bg-slate-900 px-6 py-10 text-white shadow-lg sm:px-10">
        <h1 className="text-3xl font-extrabold tracking-tight sm:text-4xl">
          Book live events with real-time seat locking
        </h1>
        <p className="mt-2 max-w-2xl text-sm text-slate-300 sm:text-base">
          Browse upcoming concerts, conferences, and shows. Pick your exact seats and hold them for
          10 minutes while you check out.
        </p>

        <div className="mt-6 flex flex-col gap-3 sm:flex-row">
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by event name or city (e.g. Bengaluru, Jazz)..."
            className="w-full rounded-xl border border-slate-700 bg-slate-800 px-4 py-3 text-sm text-white placeholder-slate-400 focus:border-indigo-500 focus:outline-none"
          />
        </div>

        <div className="mt-5 flex flex-wrap gap-2">
          {CATEGORIES.map((cat) => (
            <button
              key={cat}
              onClick={() => setCategory(cat)}
              className={`rounded-full px-4 py-1.5 text-xs font-semibold transition ${
                category === cat
                  ? 'bg-indigo-600 text-white'
                  : 'bg-slate-800 text-slate-300 hover:bg-slate-700'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </section>

      <section className="mt-8">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-xl font-bold text-slate-900">Upcoming Events</h2>
          {!loading && !error && (
            <span className="text-sm text-slate-500">{events.length} event(s) found</span>
          )}
        </div>

        {loading && (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {[1, 2, 3].map((n) => (
              <div key={n} className="h-72 animate-pulse rounded-2xl bg-slate-200" />
            ))}
          </div>
        )}

        {!loading && error && (
          <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
            {error}
          </div>
        )}

        {!loading && !error && events.length === 0 && (
          <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center">
            <p className="text-base font-semibold text-slate-800">No upcoming events match your search.</p>
            <p className="mt-1 text-sm text-slate-500">
              Try clearing your filters or log in as an Admin to create your first venue and event.
            </p>
          </div>
        )}

        {!loading && !error && events.length > 0 && (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {events.map((event) => (
              <EventCard key={event.id} event={event} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
