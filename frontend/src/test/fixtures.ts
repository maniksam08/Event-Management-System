import type { Booking, Event } from '../api/types'
import type { Page } from '../api/client'

export const anEvent = (overrides: Partial<Event> = {}): Event => ({
  id: 1, code: 'ARJ-01', name: 'Arijit Singh Live', venue: 'JLN Stadium, Delhi', category: 'CONCERT',
  startsAt: '2027-03-10T14:00:00Z', timeZone: 'Asia/Kolkata', localStartsAt: '2027-03-10T19:30:00',
  ticketPrice: 1499, seatsAvailable: 20, ...overrides,
})

export const aBooking = (overrides: Partial<Booking> = {}): Booking => ({
  id: 7, eventId: 1, eventCode: 'ARJ-01', eventName: 'Arijit Singh Live', venue: 'JLN Stadium, Delhi',
  eventStartsAt: '2027-03-10T14:00:00Z', eventTimeZone: 'Asia/Kolkata', tickets: 2, totalPrice: 2998, status: 'CONFIRMED',
  bookedAt: '2027-02-01T09:00:00Z', cancelledAt: null, cancellable: true, ...overrides,
})

/** One page of results, as the paged list endpoints return them. */
export const pageOf = <T>(items: T[], { page = 0, size = 20, totalItems = items.length } = {}): Page<T> => ({
  items, page, size, totalItems, totalPages: Math.ceil(totalItems / size),
})
