/** Shapes returned by the backend API. */

export type Role = 'USER' | 'ADMIN'
export type Category = 'CONCERT' | 'CONFERENCE' | 'SPORTS' | 'THEATRE'
export type BookingStatus = 'CONFIRMED' | 'CANCELLED'

export interface User {
  id: number
  name: string
  email: string
  role: Role
}

export interface AuthResponse {
  token: string
  expiresAt: string
  user: User
}

export interface Event {
  id: number
  code: string
  name: string
  venue: string
  category: Category
  /** The exact moment (UTC instant). */
  startsAt: string
  /** The venue's IANA time zone, e.g. Asia/Kolkata. */
  timeZone: string
  /** What the venue's clocks read at startsAt, e.g. 2027-01-10T19:30:00. */
  localStartsAt: string
  ticketPrice: number
  seatsAvailable: number
}

export interface Booking {
  id: number
  eventId: number
  eventCode: string
  eventName: string
  venue: string
  eventStartsAt: string
  eventTimeZone: string
  tickets: number
  totalPrice: number
  status: BookingStatus
  bookedAt: string
  cancelledAt: string | null
  cancellable: boolean
}
