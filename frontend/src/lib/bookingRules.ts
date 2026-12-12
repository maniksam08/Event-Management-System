import type { Event } from '../api/types'

export type Availability = { canBook: true } | { canBook: false; reason: 'Sold out' | 'Already started' }

/**
 * Mirrors the API's rules so the Book button can be disabled up front.
 * The API still enforces them; this only saves the user a failed request.
 */
export function bookingAvailability(event: Event, now: Date): Availability {
  if (new Date(event.startsAt).getTime() <= now.getTime()) {
    return { canBook: false, reason: 'Already started' }
  }
  if (event.seatsAvailable === 0) {
    return { canBook: false, reason: 'Sold out' }
  }
  return { canBook: true }
}

const WHOLE_NUMBER = /^\d+$/

/** Returns an error message for the ticket field, or null when the value is acceptable. */
export function validateTicketCount(input: string, seatsAvailable: number): string | null {
  const text = input.trim()
  if (!WHOLE_NUMBER.test(text) || Number(text) < 1) {
    return 'Enter a whole number of tickets, at least 1'
  }
  if (Number(text) > seatsAvailable) {
    return `Only ${seatsAvailable} seats are available`
  }
  return null
}
