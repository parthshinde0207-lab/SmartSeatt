import { useEffect, useState } from 'react';

export default function LockCountdownTimer({ expiresAt, onExpire }) {
  const [secondsLeft, setSecondsLeft] = useState(() => {
    if (!expiresAt) return 0;
    return Math.max(0, Math.floor((new Date(expiresAt).getTime() - Date.now()) / 1000));
  });

  useEffect(() => {
    if (!expiresAt) {
      setSecondsLeft(0);
      return undefined;
    }

    const computeRemaining = () =>
      Math.max(0, Math.floor((new Date(expiresAt).getTime() - Date.now()) / 1000));

    const initial = computeRemaining();
    setSecondsLeft(initial);
    if (initial <= 0) {
      onExpire?.();
      return undefined;
    }

    const interval = setInterval(() => {
      const remaining = computeRemaining();
      setSecondsLeft(remaining);
      if (remaining <= 0) {
        clearInterval(interval);
        onExpire?.();
      }
    }, 1000);

    return () => clearInterval(interval);
  }, [expiresAt, onExpire]);

  const minutes = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const seconds = String(secondsLeft % 60).padStart(2, '0');
  const urgent = secondsLeft > 0 && secondsLeft < 120;

  return (
    <div
      className={`inline-flex items-center gap-2 rounded-xl border px-3.5 py-2 text-sm font-bold ${
        secondsLeft === 0
          ? 'border-rose-300 bg-rose-50 text-rose-700'
          : urgent
            ? 'border-amber-300 bg-amber-50 text-amber-800'
            : 'border-indigo-200 bg-indigo-50 text-indigo-800'
      }`}
    >
      <span>Hold Timer:</span>
      <span className="font-mono text-base">
        {minutes}:{seconds}
      </span>
    </div>
  );
}
