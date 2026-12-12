import { useState } from 'react'
import { ApiError } from '../api/client'
import { Dialog } from './Dialog'

interface Props {
  title: string
  message: string
  confirmLabel: string
  cancelLabel: string
  onConfirm: () => Promise<void>
  onClose: () => void
}

/** Asks before an action that can't be undone; shows the server's reason if the action is refused. */
export function ConfirmDialog({ title, message, confirmLabel, cancelLabel, onConfirm, onClose }: Props) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function confirm() {
    setBusy(true)
    setError(null)
    try {
      await onConfirm()
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'That didn’t work. Please try again.')
      setBusy(false)
    }
  }

  return (
    <Dialog title={title} onClose={onClose}>
      <p className="mb-5">{message}</p>
      {error && <p role="alert" className="text-danger mb-4">{error}</p>}
      <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <button type="button" onClick={onClose} className="border-line rounded-lg border px-4 py-2.5 font-semibold">{cancelLabel}</button>
        <button type="button" onClick={confirm} disabled={busy} className="bg-danger rounded-lg px-4 py-2.5 font-semibold text-white disabled:opacity-50">
          {confirmLabel}
        </button>
      </div>
    </Dialog>
  )
}
