/**
 * API shapes, taken from the types generated out of api/openapi.json (npm run gen:api),
 * so the frontend can't drift from what the backend actually sends.
 */
import type { components } from './schema'

type Schemas = components['schemas']

export type User = Schemas['UserResponse']
export type AuthResponse = Schemas['AuthResponse']
export type Event = Schemas['EventResponse']
export type Booking = Schemas['BookingResponse']
export type Role = User['role']
export type Category = Event['category']
export type BookingStatus = Booking['status']

/** Venue wall-clock time (localStartsAt, e.g. 2027-01-10T19:30) is read by the server in timeZone. */
export type NewEventInput = Schemas['CreateEventRequest']
export type EventInput = Schemas['UpdateEventRequest']
