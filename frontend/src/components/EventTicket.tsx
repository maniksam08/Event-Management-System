import type { Event } from '../api/types'
import { bookingAvailability } from '../lib/bookingRules'
import { categoryOf } from '../lib/categories'
import { formatDateTime, formatPrice, plural } from '../lib/format'

interface Props {
  event: Event
  now: Date
  onBook: (event: Event) => void
}

export function EventTicket({ event, now, onBook }: Props) {
  const category = categoryOf(event.category)
  const availability = bookingAvailability(event, now)

  return (
    <article className="ticket" aria-labelledby={`event-${event.id}`}>
      <div className="flex flex-col gap-1.5 p-5">
        <p className="text-sm font-semibold" style={{ color: category.colour }}>{category.label}</p>
        <h3 id={`event-${event.id}`} className="text-xl leading-tight font-bold sm:text-2xl">{event.name}</h3>
        <p className="text-ink-soft">{event.venue}</p>
        <p className="text-ink-soft">
          <time dateTime={event.startsAt}>{formatDateTime(event.startsAt, event.timeZone)}</time>
        </p>
        <p className="mt-auto pt-3">
          <span className="text-lg font-semibold">{formatPrice(event.ticketPrice)}</span>
          <span className="text-ink-soft text-sm"> per ticket</span>
        </p>
      </div>

      <div
        className="ticket-stub flex items-center justify-between gap-4 p-5 sm:flex-col sm:items-stretch sm:justify-center"
        style={{ backgroundColor: `color-mix(in srgb, ${category.colour} 8%, white)` }}
      >
        <p className="flex items-baseline gap-1.5 sm:flex-col sm:items-center sm:gap-0">
          <span className="font-display text-3xl font-bold tabular-nums" style={{ color: category.colour }}>
            {event.seatsAvailable}
          </span>
          <span className="text-ink-soft text-sm">{plural(event.seatsAvailable, 'seat left', 'seats left')}</span>
        </p>
        <button
          type="button"
          disabled={!availability.canBook}
          onClick={() => onBook(event)}
          className="bg-ink rounded-lg px-5 py-2.5 font-semibold text-white transition-opacity
                     disabled:bg-line disabled:text-ink-soft disabled:cursor-not-allowed hover:opacity-90"
        >
          {availability.canBook ? 'Book' : availability.reason}
        </button>
      </div>
    </article>
  )
}
