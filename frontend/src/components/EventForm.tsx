import { useState, type FormEvent } from 'react'
import { ApiError, type NewEventInput } from '../api/client'
import type { Category, Event } from '../api/types'
import { CATEGORIES } from '../lib/categories'
import { SelectField, TextField } from './Field'

interface Props {
  /** The event being edited; omitted when adding a new one. */
  event?: Event
  onSubmit: (values: NewEventInput) => Promise<void>
}

/** ISO instant -> the "yyyy-MM-ddTHH:mm" local value a datetime-local input expects. */
function toLocalInput(iso: string): string {
  const d = new Date(iso)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** Empty fields become null so the API reports them as missing instead of reading them as 0. */
const numberOrNull = (text: string) => (text.trim() === '' ? null : Number(text))

export function EventForm({ event, onSubmit }: Props) {
  const [form, setForm] = useState({
    code: event?.code ?? '',
    name: event?.name ?? '',
    venue: event?.venue ?? '',
    category: (event?.category ?? 'CONCERT') as Category,
    startsAt: event ? toLocalInput(event.startsAt) : '',
    ticketPrice: event ? String(event.ticketPrice) : '',
    seatsAvailable: '',
  })
  const [error, setError] = useState<ApiError | null>(null)
  const [busy, setBusy] = useState(false)
  const set = (field: keyof typeof form) => (e: { target: { value: string } }) => setForm({ ...form, [field]: e.target.value })

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    const startsAt = form.startsAt ? new Date(form.startsAt) : null
    try {
      await onSubmit({
        code: form.code,
        name: form.name,
        venue: form.venue,
        category: form.category,
        startsAt: startsAt && !Number.isNaN(startsAt.getTime()) ? startsAt.toISOString() : (null as unknown as string),
        ticketPrice: numberOrNull(form.ticketPrice) as number,
        seatsAvailable: numberOrNull(form.seatsAvailable) as number,
      })
    } catch (err) {
      setError(err instanceof ApiError ? err : new ApiError(0, 'Saving failed. Please try again.'))
      setBusy(false)
    }
  }

  const fieldError = (name: string) => error?.fieldErrors[name]

  return (
    <form onSubmit={submit} noValidate className="grid gap-4 sm:grid-cols-2">
      <TextField label="Event code" value={form.code} onChange={set('code')} error={fieldError('code')} placeholder="e.g. JAVA-2027" />
      <SelectField label="Category" value={form.category} onChange={set('category')} error={fieldError('category')}>
        {CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
      </SelectField>
      <div className="sm:col-span-2"><TextField label="Name" value={form.name} onChange={set('name')} error={fieldError('name')} /></div>
      <div className="sm:col-span-2"><TextField label="Venue" value={form.venue} onChange={set('venue')} error={fieldError('venue')} /></div>
      <TextField label="Starts at" type="datetime-local" value={form.startsAt} onChange={set('startsAt')} error={fieldError('startsAt')} />
      <TextField label="Ticket price (₹)" type="number" min={0} step="0.01" inputMode="decimal" value={form.ticketPrice}
                 onChange={set('ticketPrice')} error={fieldError('ticketPrice')} />
      {!event && (
        <TextField label="Seats" type="number" min={0} step={1} inputMode="numeric" value={form.seatsAvailable}
                   onChange={set('seatsAvailable')} error={fieldError('seatsAvailable')} />
      )}
      {error && Object.keys(error.fieldErrors).length === 0 && (
        <p role="alert" className="text-danger sm:col-span-2">{error.message}</p>
      )}
      <button type="submit" disabled={busy} className="bg-ink rounded-lg py-3 font-semibold text-white disabled:opacity-50 sm:col-span-2">
        {event ? 'Save changes' : 'Add event'}
      </button>
    </form>
  )
}
