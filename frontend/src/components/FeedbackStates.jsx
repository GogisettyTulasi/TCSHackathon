import { AlertTriangle, Loader2, RefreshCw } from 'lucide-react';

export function LoadingState({ message = 'Loading analytics and database records...' }) {
  return (
    <div className="flex flex-col items-center justify-center py-16 text-slate-500">
      <Loader2 className="w-7 h-7 animate-spin text-indigo-600 mb-3" />
      <p className="text-sm font-medium">{message}</p>
    </div>
  );
}

export function ErrorBanner({ error, onRetry }) {
  if (!error) return null;
  return (
    <div className="bg-rose-50 border border-rose-200 rounded-xl p-4 flex items-center justify-between gap-4">
      <div className="flex items-center gap-3 text-rose-800">
        <AlertTriangle className="w-5 h-5 text-rose-600 shrink-0" />
        <div>
          <p className="text-sm font-semibold">Action could not be completed</p>
          <p className="text-xs text-rose-700 mt-0.5">{error}</p>
        </div>
      </div>
      {onRetry && (
        <button
          onClick={onRetry}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-white border border-rose-300 text-rose-700 hover:bg-rose-100"
        >
          <RefreshCw className="w-3.5 h-3.5" />
          Retry
        </button>
      )}
    </div>
  );
}
