import { useState } from 'react'
import type { SearchFilters } from '../api/client'
import type { Event } from '../api/types'
import { useApi } from '../auth/AuthContext'
import { BookingDialog } from '../components/BookingDialog'
import { EventTicket } from '../components/EventTicket'
import { LoadError, Notice } from '../components/Notice'
import { hasAnyFilter, SearchForm } from '../components/SearchForm'
import { ShowMore } from '../components/ShowMore'
import { plural } from '../lib/format'
import { usePagedList, type FetchPage } from '../lib/usePagedList'
import { useNow } from '../lib/useNow'

export function EventsPage() {
  const api = useApi()
  const now = useNow()
  const listAll: FetchPage<Event> = (...page) => api.listEvents(...page)
  const events = usePagedList(listAll)
  const [searching, setSearching] = useState(false)
  const [booking, setBooking] = useState<Event | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  function search(filters: SearchFilters) {
    const filtered = hasAnyFilter(filters)
    setSearching(filtered)
    void events.setFetcher(filtered ? (...page) => api.searchEvents(filters, ...page) : listAll)
  }

  async function book(event: Event, tickets: number, idempotencyKey: string) {
    await api.bookTickets(event.id, tickets, idempotencyKey)
    setBooking(null)
    setNotice(`Booked ${tickets} ${plural(tickets, 'ticket', 'tickets')} for ${event.name}.`)
    // Show the seats this booking took without reloading every page the user has scrolled through.
    events.setData((page) => page && {
      ...page,
      items: page.items.map((e) => (e.id === event.id ? { ...e, seatsAvailable: e.seatsAvailable - tickets } : e)),
    })
  }

  const list = events.data?.items ?? []
  const total = events.data?.totalItems ?? 0
  const summary = searching
    ? `${total} ${plural(total, 'event', 'events')} found`
    : `${total} upcoming ${plural(total, 'event', 'events')}`

  return (
    <>
      <div className="mb-6 flex flex-wrap items-baseline justify-between gap-2">
        <h1 className="text-4xl font-bold sm:text-5xl">What’s on</h1>
        {events.data && <p className="text-ink-soft">{summary}</p>}
      </div>

      {notice && <Notice message={notice} onDismiss={() => setNotice(null)} />}
      <SearchForm onSearch={search} />

      {events.error ? (
        <LoadError message={`Couldn’t load events. ${events.error}`} onRetry={() => void events.reload()} />
      ) : events.loading && !events.data ? (
        <p className="text-ink-soft">Loading events…</p>
      ) : list.length === 0 ? (
        <p className="bg-paper rounded-2xl p-8">
          {searching ? 'No upcoming events match. Try fewer filters.' : 'No upcoming events yet. Check back soon.'}
        </p>
      ) : (
        <>
          <div className="grid gap-5 lg:grid-cols-2">
            {list.map((event) => <EventTicket key={event.id} event={event} now={now} onBook={setBooking} />)}
          </div>
          {events.hasMore && <ShowMore onClick={() => void events.loadMore()} busy={events.loadingMore} error={events.loadMoreError} />}
        </>
      )}

      {booking && (
        <BookingDialog event={booking} onConfirm={(tickets, key) => book(booking, tickets, key)} onClose={() => setBooking(null)} />
      )}
    </>
  )
}
