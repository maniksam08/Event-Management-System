/** A success message announced to screen readers; dismissable. */
export function Notice({ message, onDismiss }: { message: string; onDismiss: () => void }) {
  return (
    <div role="status" className="bg-ink mb-6 flex items-center justify-between gap-4 rounded-xl px-5 py-3 text-white">
      <span>{message}</span>
      <button type="button" onClick={onDismiss} aria-label="Dismiss" className="text-xl leading-none opacity-70 hover:opacity-100">×</button>
    </div>
  )
}

export function LoadError({ message, onRetry }: { message: string; onRetry: () => void }) {
  return (
    <div className="bg-paper rounded-2xl p-8">
      <p className="mb-4">{message}</p>
      <button type="button" onClick={onRetry} className="bg-ink rounded-lg px-4 py-2 font-semibold text-white">Try again</button>
    </div>
  )
}
