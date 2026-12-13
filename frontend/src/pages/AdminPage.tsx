import { useState } from 'react'
import type { NewEventInput } from '../api/client'
import type { Event } from '../api/types'
import { useApi } from '../auth/AuthContext'
import { AddSeatsDialog } from '../components/AddSeatsDialog'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { Dialog } from '../components/Dialog'
import { EventForm } from '../components/EventForm'
import { LoadError, Notice } from '../components/Notice'
import { ShowMore } from '../components/ShowMore'
import { categoryOf } from '../lib/categories'
import { formatDateTime, formatPrice } from '../lib/format'
import { usePagedList } from '../lib/usePagedList'

type Panel =
  | { kind: 'create' }
  | { kind: 'edit'; event: Event }
  | { kind: 'seats'; event: Event }
  | { kind: 'delete'; event: Event }

export function AdminPage() {
  const api = useApi()
  const events = usePagedList((...page) => api.listEvents(...page))
  const [panel, setPanel] = useState<Panel | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  function done(message: string) {
    setPanel(null)
    setNotice(message)
    void events.reload()
  }

  async function create(values: NewEventInput) {
    const created = await api.createEvent(values)
    done(`Added ${created.name}.`)
  }

  async function update(event: Event, values: NewEventInput) {
    const { seatsAvailable: _ignored, ...details } = values // seats only change through "Add seats"
    const saved = await api.updateEvent(event.id, details)
    done(`Saved ${saved.name}.`)
  }

  async function addSeats(event: Event, seats: number, idempotencyKey: string) {
    const updated = await api.addSeats(event.id, seats, idempotencyKey)
    done(`${updated.name} now has ${updated.seatsAvailable} seats available.`)
  }

  async function remove(event: Event) {
    await api.deleteEvent(event.id)
    done(`Deleted ${event.name}.`)
  }

  return (
    <>
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-4xl font-bold sm:text-5xl">Manage events</h1>
        <button type="button" onClick={() => setPanel({ kind: 'create' })} className="bg-ink rounded-lg px-5 py-2.5 font-semibold text-white">
          New event
        </button>
      </div>
      {notice && <Notice message={notice} onDismiss={() => setNotice(null)} />}

      {events.error ? (
        <LoadError message={`Couldn’t load events. ${events.error}`} onRetry={() => void events.reload()} />
      ) : events.loading && !events.data ? (
        <p className="text-ink-soft">Loading events…</p>
      ) : events.data?.items.length === 0 ? (
        <p className="bg-paper rounded-2xl p-8">No upcoming events. Add the first one with New event.</p>
      ) : (
        <>
        <ul className="bg-paper divide-line divide-y rounded-2xl">
          {events.data?.items.map((event) => (
            <li key={event.id} className="flex flex-col gap-3 p-5 md:flex-row md:items-center">
              <div className="flex-1">
                <p className="text-sm font-semibold" style={{ color: categoryOf(event.category).colour }}>
                  {categoryOf(event.category).label}, {event.code}
                </p>
                <p className="font-display text-lg font-bold">{event.name}</p>
                <p className="text-ink-soft text-sm">{event.venue}, {formatDateTime(event.startsAt, event.timeZone)}</p>
              </div>
              <p className="text-sm md:w-40 md:text-right">
                {formatPrice(event.ticketPrice)} per ticket<br />{event.seatsAvailable} seats left
              </p>
              <div className="flex gap-2">
                <AdminAction label="Edit" description={`Edit ${event.name}`} onClick={() => setPanel({ kind: 'edit', event })} />
                <AdminAction label="Add seats" description={`Add seats to ${event.name}`} onClick={() => setPanel({ kind: 'seats', event })} />
                <AdminAction label="Delete" description={`Delete ${event.name}`} onClick={() => setPanel({ kind: 'delete', event })} danger />
              </div>
            </li>
          ))}
        </ul>
        {events.hasMore && <ShowMore onClick={() => void events.loadMore()} busy={events.loadingMore} error={events.loadMoreError} />}
        </>
      )}

      {panel?.kind === 'create' && (
        <Dialog title="New event" onClose={() => setPanel(null)}><EventForm onSubmit={create} /></Dialog>
      )}
      {panel?.kind === 'edit' && (
        <Dialog title={`Edit ${panel.event.name}`} onClose={() => setPanel(null)}>
          <EventForm event={panel.event} onSubmit={(values) => update(panel.event, values)} />
        </Dialog>
      )}
      {panel?.kind === 'seats' && (
        <AddSeatsDialog event={panel.event} onAdd={(seats, key) => addSeats(panel.event, seats, key)} onClose={() => setPanel(null)} />
      )}
      {panel?.kind === 'delete' && (
        <ConfirmDialog
          title={`Delete ${panel.event.name}?`}
          message="The event will be removed. Events with confirmed bookings can’t be deleted."
          confirmLabel="Delete event"
          cancelLabel="Keep event"
          onConfirm={() => remove(panel.event)}
          onClose={() => setPanel(null)}
        />
      )}
    </>
  )
}

function AdminAction({ label, description, onClick, danger = false }: {
  label: string
  description: string
  onClick: () => void
  danger?: boolean
}) {
  return (
    <button type="button" onClick={onClick} aria-label={description}
            className={`border-line rounded-lg border px-3 py-1.5 text-sm font-semibold hover:bg-ground ${danger ? 'text-danger' : ''}`}>
      {label}
    </button>
  )
}
