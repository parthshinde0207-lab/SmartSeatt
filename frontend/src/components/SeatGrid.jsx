import { formatCurrency } from '../utils/formatters';

export default function SeatGrid({ seats, selectedIds, onToggleSeat }) {
  // Group seats by section -> rowLabel while preserving backend ordering.
  const sectionsMap = new Map();
  for (const seat of seats) {
    if (!sectionsMap.has(seat.section)) {
      sectionsMap.set(seat.section, {
        section: seat.section,
        price: seat.price,
        rows: new Map(),
      });
    }
    const sectionGroup = sectionsMap.get(seat.section);
    if (!sectionGroup.rows.has(seat.rowLabel)) {
      sectionGroup.rows.set(seat.rowLabel, []);
    }
    sectionGroup.rows.get(seat.rowLabel).push(seat);
  }

  const sections = Array.from(sectionsMap.values());

  return (
    <div className="space-y-8">
      <div className="mx-auto max-w-md rounded-b-3xl border-b-4 border-indigo-500 bg-slate-900 py-2 text-center text-xs font-bold tracking-[0.25em] text-slate-200 uppercase shadow">
        Stage / Screen This Way
      </div>

      {sections.map((sectionGroup) => (
        <div key={sectionGroup.section} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between border-b border-slate-100 pb-3">
            <h3 className="text-sm font-bold tracking-wide text-slate-900 uppercase">
              {sectionGroup.section} Section
            </h3>
            <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">
              {formatCurrency(sectionGroup.price)} / seat
            </span>
          </div>

          <div className="space-y-3 overflow-x-auto">
            {Array.from(sectionGroup.rows.entries()).map(([rowLabel, rowSeats]) => (
              <div key={rowLabel} className="flex items-center gap-3">
                <span className="w-7 shrink-0 text-center text-xs font-bold text-slate-500">
                  {rowLabel}
                </span>

                <div className="flex flex-wrap gap-2">
                  {rowSeats.map((seat) => {
                    const isSelected = selectedIds.includes(seat.eventSeatId);
                    const isBooked = seat.status === 'BOOKED';
                    const isLockedByOther = seat.status === 'LOCKED' && !seat.lockedByCurrentUser;
                    const isLockedByMe = seat.status === 'LOCKED' && seat.lockedByCurrentUser;
                    const disabled = isBooked || isLockedByOther;

                    let styleClass =
                      'border-emerald-400 bg-emerald-50 text-emerald-800 hover:bg-emerald-100';
                    if (isBooked) {
                      styleClass = 'cursor-not-allowed border-slate-300 bg-slate-200 text-slate-400 line-through';
                    } else if (isLockedByOther) {
                      styleClass = 'cursor-not-allowed border-amber-400 bg-amber-100 text-amber-700';
                    } else if (isSelected) {
                      styleClass = 'border-indigo-600 bg-indigo-600 text-white shadow-sm';
                    } else if (isLockedByMe) {
                      styleClass =
                        'border-amber-500 bg-amber-50 text-amber-900 ring-2 ring-indigo-400 hover:bg-amber-100';
                    }

                    const title = isBooked
                      ? `${seat.rowLabel}${seat.seatNumber} — Booked`
                      : isLockedByOther
                        ? `${seat.rowLabel}${seat.seatNumber} — Held by another user`
                        : isLockedByMe
                          ? `${seat.rowLabel}${seat.seatNumber} — Held by you (${formatCurrency(seat.price)})`
                          : `${seat.rowLabel}${seat.seatNumber} — ${formatCurrency(seat.price)}`;

                    return (
                      <button
                        key={seat.eventSeatId}
                        type="button"
                        disabled={disabled}
                        onClick={() => onToggleSeat(seat)}
                        title={title}
                        className={`flex h-9 w-10 items-center justify-center rounded-lg border text-xs font-semibold transition ${styleClass}`}
                      >
                        {seat.rowLabel}
                        {seat.seatNumber}
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        </div>
      ))}
    </div>
  );
}
