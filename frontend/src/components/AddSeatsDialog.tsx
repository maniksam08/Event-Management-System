import { useState, type FormEvent } from 'react'
import { ApiError } from '../api/client'
import type { Event } from '../api/types'
import { newIdempotencyKey } from '../lib/idempotencyKey'
import { Dialog } from './Dialog'
import { TextField } from './Field'

const WHOLE_NUMBER = /^\d+$/

export function AddSeatsDialog({ event, onAdd, onClose }: {
  event: Event
  onAdd: (seats: number, idempotencyKey: string) => Promise<void>
  onClose: () => void
}) {
  const [input, setInput] = useState('')
  const [idempotencyKey] = useState(newIdempotencyKey) // reused on retry, see BookingDialog
  const [error, setError] = useState<string | null>(null)
  const valid = WHOLE_NUMBER.test(input.trim()) && Number(input) >= 1

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!valid) return
    setError(null)
    try {
      await onAdd(Number(input), idempotencyKey)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Adding seats failed. Please try again.')
    }
  }

  return (
    <Dialog title={`Add seats to ${event.name}`} onClose={onClose}>
      <form onSubmit={submit} noValidate className="flex flex-col gap-4">
        <p className="text-ink-soft">{event.seatsAvailable} seats are available now.</p>
        <TextField label="Seats to add" inputMode="numeric" value={input} onChange={(e) => setInput(e.target.value)}
                   error={input && !valid ? 'Enter a whole number, at least 1' : undefined} />
        {error && <p role="alert" className="text-danger">{error}</p>}
        <button type="submit" disabled={!valid} className="bg-ink rounded-lg py-3 font-semibold text-white disabled:opacity-40">Add seats</button>
      </form>
    </Dialog>
  )
}
