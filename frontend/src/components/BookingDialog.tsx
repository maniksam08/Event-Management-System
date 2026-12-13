import { useState, type FormEvent } from 'react'
import { ApiError } from '../api/client'
import type { Event } from '../api/types'
import { validateTicketCount } from '../lib/bookingRules'
import { formatPrice, plural } from '../lib/format'
import { newIdempotencyKey } from '../lib/idempotencyKey'
import { Dialog } from './Dialog'

interface Props {
  event: Event
  /** Called with the same idempotency key on every attempt made from this dialog. */
  onConfirm: (tickets: number, idempotencyKey: string) => Promise<void>
  onClose: () => void
}

export function BookingDialog({ event, onConfirm, onClose }: Props) {
  const [input, setInput] = useState('1')
  // One key per dialog: retries after an error reuse it, so a booking that did go through isn't made twice.
  const [idempotencyKey] = useState(newIdempotencyKey)
  const [submitting, setSubmitting] = useState(false)
  const [serverError, setServerError] = useState<string | null>(null)

  const validationError = validateTicketCount(input, event.seatsAvailable)
  const tickets = validationError ? null : Number(input.trim())

  const step = (delta: number) => {
    const current = tickets ?? 1
    setInput(String(Math.min(event.seatsAvailable, Math.max(1, current + delta))))
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (tickets === null) return
    setSubmitting(true)
    setServerError(null)
    try {
      await onConfirm(tickets, idempotencyKey)
    } catch (error) {
      setServerError(error instanceof ApiError ? error.message : 'Booking failed. Please try again.')
      setSubmitting(false)
    }
  }

  return (
    <Dialog title={event.name} onClose={onClose}>
      <form onSubmit={submit} noValidate className="flex flex-col gap-4">
        <div>
          <label htmlFor="tickets" className="mb-1.5 block font-semibold">Tickets</label>
          <div className="flex items-stretch gap-2">
            <button type="button" aria-label="One fewer ticket" onClick={() => step(-1)}
                    className="border-line w-11 rounded-lg border text-xl">−</button>
            <input
              id="tickets"
              inputMode="numeric"
              autoComplete="off"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              aria-invalid={validationError !== null}
              aria-describedby="tickets-hint"
              className="border-line w-20 rounded-lg border px-3 py-2 text-center text-lg tabular-nums"
            />
            <button type="button" aria-label="One more ticket" onClick={() => step(1)}
                    className="border-line w-11 rounded-lg border text-xl">+</button>
          </div>
          <p id="tickets-hint" aria-live="polite" className={`mt-1.5 text-sm ${validationError ? 'text-danger' : 'text-ink-soft'}`}>
            {validationError ?? `${event.seatsAvailable} ${plural(event.seatsAvailable, 'seat', 'seats')} available, ${formatPrice(event.ticketPrice)} each`}
          </p>
        </div>

        <p className="border-line flex items-baseline justify-between border-t pt-4">
          <span className="text-ink-soft">Total</span>
          <span className="font-display text-2xl font-bold">{tickets === null ? '–' : formatPrice(event.ticketPrice * tickets)}</span>
        </p>

        {serverError && <p role="alert" className="text-danger">{serverError}</p>}

        <button
          type="submit"
          disabled={tickets === null || submitting}
          className="bg-ink rounded-lg py-3 font-semibold text-white disabled:opacity-40"
        >
          {submitting ? 'Booking…' : tickets === null ? 'Book' : `Book ${tickets} ${plural(tickets, 'ticket', 'tickets')}`}
        </button>
      </form>
    </Dialog>
  )
}
