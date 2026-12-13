import type { AuthResponse, Booking, Category, Event } from './types'

/** A failed API call, carrying the server's own explanation when it gave one. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

export interface EventInput {
  code: string
  name: string
  venue: string
  category: Category
  /** Wall-clock time at the venue, e.g. 2027-01-10T19:30; the server reads it in timeZone. */
  localStartsAt: string
  timeZone: string
  ticketPrice: number
}

export interface NewEventInput extends EventInput {
  seatsAvailable: number
}

/** Search filters as typed in the form; blank ones are ignored. Dates (yyyy-MM-dd) are venue dates. */
export interface SearchFilters {
  name?: string
  venue?: string
  category?: Category
  from?: string
  to?: string
  minPrice?: string
  maxPrice?: string
}

interface ApiOptions {
  fetch?: typeof fetch
  getToken: () => string | null
  /** Called when the server rejects our token, e.g. because it expired. */
  onUnauthorized: () => void
}

const NETWORK_ERROR = "Can't reach the server. Check your connection and try again."

export function createApi({ fetch: send = (...args) => fetch(...args), getToken, onUnauthorized }: ApiOptions) {
  async function request<T>(method: string, path: string, body?: unknown, idempotencyKey?: string): Promise<T> {
    const token = getToken()
    const headers: Record<string, string> = {}
    if (body !== undefined) headers['Content-Type'] = 'application/json'
    if (token) headers.Authorization = `Bearer ${token}`
    if (idempotencyKey) headers['Idempotency-Key'] = idempotencyKey

    let response: Response
    try {
      response = await send(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
    } catch {
      throw new ApiError(0, NETWORK_ERROR)
    }

    if (response.status === 204) return undefined as T
    const payload = await response.json().catch(() => null)
    if (response.ok) return payload as T

    if (response.status === 401 && token) onUnauthorized()
    throw new ApiError(
      response.status,
      payload?.detail ?? `Request failed (${response.status})`,
      payload?.errors ?? {},
    )
  }

  return {
    register: (name: string, email: string, password: string) =>
      request<AuthResponse>('POST', '/api/auth/register', { name, email, password }),
    login: (email: string, password: string) =>
      request<AuthResponse>('POST', '/api/auth/login', { email, password }),

    listEvents: () => request<Event[]>('GET', '/api/events'),
    searchEvents: (filters: SearchFilters) => {
      const query = new URLSearchParams()
      for (const [key, value] of Object.entries(filters)) {
        if (value !== undefined && String(value).trim() !== '') query.set(key, String(value).trim())
      }
      return request<Event[]>('GET', `/api/events/search?${query}`)
    },
    createEvent: (input: NewEventInput) => request<Event>('POST', '/api/events', input),
    updateEvent: (id: number, input: EventInput) => request<Event>('PUT', `/api/events/${id}`, input),
    deleteEvent: (id: number) => request<void>('DELETE', `/api/events/${id}`),
    /** Send the same key on every retry of one action: the API then applies it at most once. */
    addSeats: (id: number, seats: number, idempotencyKey: string) =>
      request<Event>('POST', `/api/events/${id}/add-seats`, { seats }, idempotencyKey),

    bookTickets: (eventId: number, tickets: number, idempotencyKey: string) =>
      request<Booking>('POST', `/api/events/${eventId}/book`, { tickets }, idempotencyKey),
    myBookings: () => request<Booking[]>('GET', '/api/bookings/me'),
    cancelBooking: (id: number) => request<Booking>('POST', `/api/bookings/${id}/cancel`),
  }
}

export type Api = ReturnType<typeof createApi>
