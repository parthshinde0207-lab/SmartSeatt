import { useEffect, useMemo, useState } from 'react';
import { adminApi } from '../api/adminApi';
import { eventApi } from '../api/eventApi';
import { getErrorMessage } from '../api/axiosClient';
import { formatCurrency, formatDateTime } from '../utils/formatters';

const DEFAULT_SECTION = { sectionName: 'VIP', seatType: 'VIP', rows: 2, seatsPerRow: 5 };

export default function AdminDashboardPage() {
  const [activeTab, setActiveTab] = useState('venues');
  const [venues, setVenues] = useState([]);
  const [events, setEvents] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  // Venue form state
  const [venueName, setVenueName] = useState('');
  const [venueAddress, setVenueAddress] = useState('');
  const [venueCity, setVenueCity] = useState('');
  const [sections, setSections] = useState([
    DEFAULT_SECTION,
    { sectionName: 'REGULAR', seatType: 'STANDARD', rows: 3, seatsPerRow: 6 },
  ]);
  const [savingVenue, setSavingVenue] = useState(false);

  // Event form state
  const [selectedVenueId, setSelectedVenueId] = useState('');
  const [eventTitle, setEventTitle] = useState('');
  const [eventCategory, setEventCategory] = useState('MUSIC');
  const [eventDateLocal, setEventDateLocal] = useState('');
  const [eventDescription, setEventDescription] = useState('');
  const [eventImageUrl, setEventImageUrl] = useState('');
  const [sectionPrices, setSectionPrices] = useState({});
  const [savingEvent, setSavingEvent] = useState(false);

  const loadDashboardData = async () => {
    setLoading(true);
    setError('');
    try {
      const [venuesData, upcomingEvents, cancelledEvents, bookingsData] = await Promise.all([
        adminApi.getVenues(),
        eventApi.getEvents({ status: 'UPCOMING' }),
        eventApi.getEvents({ status: 'CANCELLED' }),
        adminApi.getAllBookings(),
      ]);
      setVenues(venuesData);
      setEvents([...upcomingEvents, ...cancelledEvents]);
      setBookings(bookingsData);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not load admin dashboard data.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboardData();
  }, []);

  // Auto-populate section price inputs whenever the admin chooses a venue.
  useEffect(() => {
    const venue = venues.find((v) => String(v.id) === String(selectedVenueId));
    if (!venue) {
      setSectionPrices({});
      return;
    }
    const nextPrices = {};
    venue.sections.forEach((sec, idx) => {
      nextPrices[sec] = idx === 0 ? '1500' : '800';
    });
    setSectionPrices(nextPrices);
  }, [selectedVenueId, venues]);

  const stats = useMemo(() => {
    const confirmedBookings = bookings.filter((b) => b.status === 'CONFIRMED');
    const revenue = confirmedBookings.reduce((sum, b) => sum + Number(b.totalAmount), 0);
    const upcomingCount = events.filter((e) => e.status === 'UPCOMING').length;
    return {
      venueCount: venues.length,
      upcomingCount,
      confirmedCount: confirmedBookings.length,
      revenue,
    };
  }, [venues, events, bookings]);

  const venueCapacityPreview = useMemo(
    () => sections.reduce((sum, s) => sum + (Number(s.rows) || 0) * (Number(s.seatsPerRow) || 0), 0),
    [sections]
  );

  const handleSectionChange = (index, field, value) => {
    setSections((prev) =>
      prev.map((sec, i) => (i === index ? { ...sec, [field]: value } : sec))
    );
  };

  const handleCreateVenue = async (e) => {
    e.preventDefault();
    setSavingVenue(true);
    setError('');
    setSuccessMsg('');
    try {
      const payload = {
        name: venueName,
        address: venueAddress,
        city: venueCity,
        sections: sections.map((s) => ({
          sectionName: s.sectionName,
          seatType: s.seatType,
          rows: Number(s.rows),
          seatsPerRow: Number(s.seatsPerRow),
        })),
      };
      const created = await adminApi.createVenue(payload);
      setSuccessMsg(`Created venue "${created.name}" with ${created.totalCapacity} seats.`);
      setVenueName('');
      setVenueAddress('');
      setVenueCity('');
      await loadDashboardData();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to create venue.'));
    } finally {
      setSavingVenue(false);
    }
  };

  const handleCreateEvent = async (e) => {
    e.preventDefault();
    setSavingEvent(true);
    setError('');
    setSuccessMsg('');
    try {
      const numericPrices = {};
      Object.entries(sectionPrices).forEach(([sec, price]) => {
        numericPrices[sec] = Number(price);
      });
      const payload = {
        venueId: Number(selectedVenueId),
        title: eventTitle,
        category: eventCategory,
        description: eventDescription,
        imageUrl: eventImageUrl || null,
        eventDate: new Date(eventDateLocal).toISOString(),
        sectionPrices: numericPrices,
      };
      const created = await adminApi.createEvent(payload);
      setSuccessMsg(`Created event "${created.title}" (${created.totalSeats} seats ready).`);
      setEventTitle('');
      setEventDescription('');
      setEventImageUrl('');
      setEventDateLocal('');
      await loadDashboardData();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to create event.'));
    } finally {
      setSavingEvent(false);
    }
  };

  const handleCancelEvent = async (eventId) => {
    if (!window.confirm('Cancel this upcoming event?')) return;
    setError('');
    setSuccessMsg('');
    try {
      await adminApi.cancelEvent(eventId);
      setSuccessMsg('Event cancelled.');
      await loadDashboardData();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to cancel event.'));
    }
  };

  return (
    <div className="mx-auto max-w-6xl px-4 py-8">
      <div className="mb-6">
        <h1 className="text-2xl font-extrabold text-slate-900">Admin Dashboard</h1>
        <p className="text-sm text-slate-600">
          Create venues with seat maps, launch events, and monitor bookings.
        </p>
      </div>

      <div className="mb-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Venues</p>
          <p className="mt-1 text-2xl font-extrabold text-slate-900">{stats.venueCount}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Upcoming Events</p>
          <p className="mt-1 text-2xl font-extrabold text-slate-900">{stats.upcomingCount}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Confirmed Bookings</p>
          <p className="mt-1 text-2xl font-extrabold text-slate-900">{stats.confirmedCount}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Total Revenue</p>
          <p className="mt-1 text-2xl font-extrabold text-emerald-600">
            {formatCurrency(stats.revenue)}
          </p>
        </div>
      </div>

      {error && (
        <div className="mb-5 rounded-2xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          {error}
        </div>
      )}
      {successMsg && (
        <div className="mb-5 rounded-2xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-800">
          {successMsg}
        </div>
      )}

      <div className="mb-6 flex gap-2 border-b border-slate-200 pb-3">
        {[
          { id: 'venues', label: 'Venues & Seat Layouts' },
          { id: 'events', label: 'Events' },
          { id: 'bookings', label: 'All Bookings' },
        ].map((tab) => (
          <button
            key={tab.id}
            type="button"
            onClick={() => setActiveTab(tab.id)}
            className={`rounded-xl px-4 py-2 text-sm font-semibold transition ${
              activeTab === tab.id
                ? 'bg-indigo-600 text-white'
                : 'bg-white text-slate-700 hover:bg-slate-100'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="rounded-2xl bg-white p-8 text-center text-sm text-slate-500">
          Loading dashboard data...
        </div>
      ) : activeTab === 'venues' ? (
        <div className="grid gap-8 lg:grid-cols-2">
          <form onSubmit={handleCreateVenue} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <h2 className="text-lg font-bold text-slate-900">Create New Venue</h2>
            <div className="mt-4 space-y-3">
              <input
                type="text"
                required
                value={venueName}
                onChange={(e) => setVenueName(e.target.value)}
                placeholder="Venue name (e.g. Grand City Arena)"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <input
                type="text"
                required
                value={venueAddress}
                onChange={(e) => setVenueAddress(e.target.value)}
                placeholder="Street address"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
              <input
                type="text"
                required
                value={venueCity}
                onChange={(e) => setVenueCity(e.target.value)}
                placeholder="City (e.g. Bengaluru)"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />

              <div className="pt-2">
                <div className="mb-2 flex items-center justify-between">
                  <span className="text-xs font-bold uppercase text-slate-600">
                    Seating Sections (Total: {venueCapacityPreview} seats)
                  </span>
                  <button
                    type="button"
                    onClick={() =>
                      setSections((prev) => [
                        ...prev,
                        { sectionName: 'BALCONY', seatType: 'BALCONY', rows: 2, seatsPerRow: 5 },
                      ])
                    }
                    className="text-xs font-semibold text-indigo-600 hover:underline"
                  >
                    + Add Section
                  </button>
                </div>

                <div className="space-y-2.5">
                  {sections.map((sec, idx) => (
                    <div key={idx} className="grid grid-cols-4 gap-2 rounded-xl bg-slate-50 p-2.5">
                      <input
                        type="text"
                        required
                        value={sec.sectionName}
                        onChange={(e) => handleSectionChange(idx, 'sectionName', e.target.value)}
                        placeholder="Section"
                        className="rounded-lg border border-slate-300 bg-white px-2 py-1.5 text-xs"
                      />
                      <input
                        type="text"
                        required
                        value={sec.seatType}
                        onChange={(e) => handleSectionChange(idx, 'seatType', e.target.value)}
                        placeholder="Type"
                        className="rounded-lg border border-slate-300 bg-white px-2 py-1.5 text-xs"
                      />
                      <input
                        type="number"
                        min={1}
                        max={26}
                        required
                        value={sec.rows}
                        onChange={(e) => handleSectionChange(idx, 'rows', e.target.value)}
                        placeholder="Rows"
                        className="rounded-lg border border-slate-300 bg-white px-2 py-1.5 text-xs"
                      />
                      <div className="flex items-center gap-1">
                        <input
                          type="number"
                          min={1}
                          max={50}
                          required
                          value={sec.seatsPerRow}
                          onChange={(e) => handleSectionChange(idx, 'seatsPerRow', e.target.value)}
                          placeholder="Cols"
                          className="w-full rounded-lg border border-slate-300 bg-white px-2 py-1.5 text-xs"
                        />
                        {sections.length > 1 && (
                          <button
                            type="button"
                            onClick={() => setSections((prev) => prev.filter((_, i) => i !== idx))}
                            className="px-1 text-xs font-bold text-rose-600"
                            title="Remove section"
                          >
                            ×
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <button
                type="submit"
                disabled={savingVenue}
                className="mt-2 w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-500 disabled:opacity-50"
              >
                {savingVenue ? 'Creating Venue...' : 'Create Venue & Generate Seats'}
              </button>
            </div>
          </form>

          <div className="space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Existing Venues</h2>
            {venues.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
                No venues created yet.
              </div>
            ) : (
              venues.map((v) => (
                <div key={v.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <div className="flex items-center justify-between">
                    <h3 className="font-bold text-slate-900">{v.name}</h3>
                    <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">
                      {v.totalCapacity} seats
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-slate-600">
                    {v.address}, {v.city}
                  </p>
                  <div className="mt-3 flex flex-wrap gap-1.5">
                    {v.sections.map((s) => (
                      <span
                        key={s}
                        className="rounded-md bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-700"
                      >
                        {s}
                      </span>
                    ))}
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      ) : activeTab === 'events' ? (
        <div className="grid gap-8 lg:grid-cols-2">
          <form onSubmit={handleCreateEvent} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <h2 className="text-lg font-bold text-slate-900">Schedule New Event</h2>
            <div className="mt-4 space-y-3">
              <select
                required
                value={selectedVenueId}
                onChange={(e) => setSelectedVenueId(e.target.value)}
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm"
              >
                <option value="">Select a venue...</option>
                {venues.map((v) => (
                  <option key={v.id} value={v.id}>
                    {v.name} ({v.city} · {v.totalCapacity} seats)
                  </option>
                ))}
              </select>

              <input
                type="text"
                required
                value={eventTitle}
                onChange={(e) => setEventTitle(e.target.value)}
                placeholder="Event title (e.g. Acoustic Night)"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />

              <div className="grid grid-cols-2 gap-3">
                <select
                  value={eventCategory}
                  onChange={(e) => setEventCategory(e.target.value)}
                  className="rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm"
                >
                  {['MUSIC', 'TECH', 'SPORTS', 'COMEDY', 'THEATER'].map((cat) => (
                    <option key={cat} value={cat}>
                      {cat}
                    </option>
                  ))}
                </select>
                <input
                  type="datetime-local"
                  required
                  value={eventDateLocal}
                  onChange={(e) => setEventDateLocal(e.target.value)}
                  className="rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
                />
              </div>

              <textarea
                rows={3}
                value={eventDescription}
                onChange={(e) => setEventDescription(e.target.value)}
                placeholder="Event description"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />

              <input
                type="url"
                value={eventImageUrl}
                onChange={(e) => setEventImageUrl(e.target.value)}
                placeholder="Optional cover image URL"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />

              {Object.keys(sectionPrices).length > 0 && (
                <div className="rounded-xl bg-slate-50 p-3">
                  <p className="mb-2 text-xs font-bold uppercase text-slate-600">
                    Ticket Price per Section (₹)
                  </p>
                  <div className="space-y-2">
                    {Object.entries(sectionPrices).map(([sec, price]) => (
                      <div key={sec} className="flex items-center justify-between gap-3">
                        <span className="text-xs font-semibold text-slate-700">{sec}</span>
                        <input
                          type="number"
                          min={1}
                          required
                          value={price}
                          onChange={(e) =>
                            setSectionPrices((prev) => ({ ...prev, [sec]: e.target.value }))
                          }
                          className="w-32 rounded-lg border border-slate-300 bg-white px-2.5 py-1 text-xs"
                        />
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <button
                type="submit"
                disabled={savingEvent || venues.length === 0}
                className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-500 disabled:opacity-50"
              >
                {savingEvent ? 'Publishing Event...' : 'Publish Event'}
              </button>
            </div>
          </form>

          <div className="space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Scheduled Events</h2>
            {events.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
                No events created yet.
              </div>
            ) : (
              events.map((ev) => (
                <div key={ev.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <span className="text-xs font-bold text-indigo-600">{ev.category}</span>
                      <h3 className="font-bold text-slate-900">{ev.title}</h3>
                      <p className="text-xs text-slate-600">
                        {ev.venueName} · {formatDateTime(ev.eventDate)}
                      </p>
                      <p className="mt-1 text-xs text-slate-500">
                        {ev.availableSeats} / {ev.totalSeats} seats available
                      </p>
                    </div>
                    <div className="text-right">
                      <span
                        className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-bold ${
                          ev.status === 'UPCOMING'
                            ? 'bg-emerald-100 text-emerald-700'
                            : 'bg-rose-100 text-rose-700'
                        }`}
                      >
                        {ev.status}
                      </span>
                      {ev.status === 'UPCOMING' && (
                        <button
                          type="button"
                          onClick={() => handleCancelEvent(ev.id)}
                          className="mt-2 block text-xs font-semibold text-rose-600 hover:underline"
                        >
                          Cancel Event
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Ref</th>
                <th className="px-4 py-3">Customer</th>
                <th className="px-4 py-3">Event</th>
                <th className="px-4 py-3">Seats</th>
                <th className="px-4 py-3">Amount</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {bookings.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-4 py-8 text-center text-slate-500">
                    No customer bookings yet.
                  </td>
                </tr>
              ) : (
                bookings.map((b) => (
                  <tr key={b.id}>
                    <td className="px-4 py-3 font-mono text-xs font-semibold">{b.bookingReference}</td>
                    <td className="px-4 py-3">
                      <p className="font-medium text-slate-900">{b.customerName}</p>
                      <p className="text-xs text-slate-500">{b.customerEmail}</p>
                    </td>
                    <td className="px-4 py-3">{b.eventTitle}</td>
                    <td className="px-4 py-3 text-xs">
                      {b.seats.map((s) => `${s.section} ${s.rowLabel}${s.seatNumber}`).join(', ')}
                    </td>
                    <td className="px-4 py-3 font-semibold">{formatCurrency(b.totalAmount)}</td>
                    <td className="px-4 py-3">
                      <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-bold text-slate-700">
                        {b.status}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
