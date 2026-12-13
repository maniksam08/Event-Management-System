/** "Show more" for a paged list, with its own busy state and error. */
export function ShowMore({ onClick, busy, error }: { onClick: () => void; busy: boolean; error: string | null }) {
  return (
    <div className="mt-6 flex flex-col items-center gap-2">
      {error && <p role="alert" className="text-danger">{error}</p>}
      <button type="button" onClick={onClick} disabled={busy}
              className="border-ink rounded-lg border px-5 py-2.5 font-semibold hover:bg-paper disabled:opacity-50">
        {busy ? 'Loading…' : 'Show more events'}
      </button>
    </div>
  )
}
