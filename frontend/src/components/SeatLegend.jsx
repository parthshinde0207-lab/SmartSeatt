export default function SeatLegend() {
  const items = [
    { label: 'Available', boxClass: 'border-emerald-400 bg-emerald-50 text-emerald-700' },
    { label: 'Selected', boxClass: 'border-indigo-600 bg-indigo-600 text-white' },
    { label: 'Held / Locked', boxClass: 'border-amber-400 bg-amber-100 text-amber-800' },
    { label: 'Booked', boxClass: 'border-slate-300 bg-slate-200 text-slate-500' },
  ];

  return (
    <div className="flex flex-wrap items-center gap-4 text-xs font-medium text-slate-700">
      {items.map((item) => (
        <div key={item.label} className="flex items-center gap-2">
          <span className={`inline-block h-4 w-4 rounded border ${item.boxClass}`} />
          <span>{item.label}</span>
        </div>
      ))}
    </div>
  );
}
