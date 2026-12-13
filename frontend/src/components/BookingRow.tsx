import type { Booking } from '../api/types'
import { formatDateTime, formatPrice, plural } from '../lib/format'

interface Props {
  booking: Booking
  onCancel: (booking: Booking) => void
}

export function BookingRow({ booking, onCancel }: Props) {
  const cancelled = booking.status === 'CANCELLED'

  return (
    <article className={`bg-paper flex flex-col gap-4 rounded-2xl p-5 sm:flex-row sm:items-center ${cancelled ? 'opacity-60' : ''}`}>
      <div className="flex-1">
        <h3 className={`text-lg font-bold ${cancelled ? 'line-through decoration-2' : ''}`}>{booking.eventName}</h3>
        <p className="text-ink-soft">{booking.venue}</p>
        <p className="text-ink-soft">
          <time dateTime={booking.eventStartsAt}>{formatDateTime(booking.eventStartsAt, booking.eventTimeZone)}</time>
        </p>
      </div>
      <div className="flex items-center gap-6 sm:text-right">
        <p className="flex flex-col">
          <span>{booking.tickets} {plural(booking.tickets, 'ticket', 'tickets')}</span>
          <span className="font-semibold">{formatPrice(booking.totalPrice)}</span>
        </p>
        <div className="ml-auto text-right">
          {booking.cancellable ? (
            <button type="button" onClick={() => onCancel(booking)}
                    className="border-ink rounded-lg border px-4 py-2 font-semibold whitespace-nowrap hover:bg-ground">
              Cancel booking
            </button>
          ) : (
            <span className="text-ink-soft font-semibold">{cancelled ? 'Cancelled' : 'Event started'}</span>
          )}
        </div>
      </div>
    </article>
  )
}
