import { describe, expect, it } from 'vitest'
import type { Event } from '../api/types'
import { bookingAvailability, validateTicketCount } from './bookingRules'

const now = new Date('2027-03-01T10:00:00Z')
const event = (overrides: Partial<Event> = {}): Event => ({
  id: 1, code: 'ARJ-01', name: 'Arijit Singh Live', venue: 'JLN Stadium', category: 'CONCERT',
  startsAt: '2027-03-10T14:00:00Z', timeZone: 'Asia/Kolkata', localStartsAt: '2027-03-10T19:30:00',
  ticketPrice: 1499, seatsAvailable: 20, ...overrides,
})

describe('bookingAvailability', () => {
  it('allows booking an upcoming event with seats left', () => {
    expect(bookingAvailability(event(), now)).toEqual({ canBook: true })
  })

  it('refuses a sold-out event', () => {
    expect(bookingAvailability(event({ seatsAvailable: 0 }), now)).toEqual({ canBook: false, reason: 'Sold out' })
  })

  it('refuses an event that has started, even at the exact start time', () => {
    expect(bookingAvailability(event({ startsAt: now.toISOString() }), now))
      .toEqual({ canBook: false, reason: 'Already started' })
  })

  it('reports "already started" before "sold out" when both are true', () => {
    expect(bookingAvailability(event({ startsAt: '2027-02-01T00:00:00Z', seatsAvailable: 0 }), now))
      .toEqual({ canBook: false, reason: 'Already started' })
  })
})

describe('validateTicketCount', () => {
  it('accepts a whole number from 1 up to the seats available', () => {
    expect(validateTicketCount('1', 5)).toBeNull()
    expect(validateTicketCount('5', 5)).toBeNull()
  })

  it.each(['', '0', '-2', '2.5', 'abc', '1e2', ' '])('rejects %j as not a whole number of at least 1', (input) => {
    expect(validateTicketCount(input, 5)).toBe('Enter a whole number of tickets, at least 1')
  })

  it('rejects more tickets than seats available', () => {
    expect(validateTicketCount('6', 5)).toBe('Only 5 seats are available')
  })
})
