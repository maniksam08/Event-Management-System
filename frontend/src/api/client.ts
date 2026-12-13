import type { AuthResponse, Booking, Category, Event, EventInput, NewEventInput } from './types'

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

export type { EventInput, NewEventInput } from './types'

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

/** One page of a list, as the paged endpoints return it. */
export interface Page<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}

export const PAGE_SIZE = 20

interface RequestOptions {
  body?: unknown
  idempotencyKey?: string
  /** Lets the caller cancel a request that is no longer needed (e.g. superseded by a newer search). */
  signal?: AbortSignal
}

interface ApiOptions {
  fetch?: typeof fetch
  getToken: () => string | null
  /** Called when the server rejects our token, e.g. because it expired. */
  onUnauthorized: () => void
}

/** Checked by name: an AbortError is a DOMException, which isn't an Error subclass in every environment. */
export const isAbort = (error: unknown) => (error as { name?: unknown } | null)?.name === 'AbortError'

const NETWORK_ERROR = "Can't reach the server. Check your connection and try again."

export function createApi({ fetch: send = (...args) => fetch(...args), getToken, onUnauthorized }: ApiOptions) {
  async function request<T>(method: string, path: string, { body, idempotencyKey, signal }: RequestOptions = {}): Promise<T> {
    const token = getToken()
    const headers: Record<string, string> = {}
    if (body !== undefined) headers['Content-Type'] = 'application/json'
    if (token) headers.Authorization = `Bearer ${token}`
    if (idempotencyKey) headers['Idempotency-Key'] = idempotencyKey

    let response: Response
    try {
      response = await send(path, { method, headers, signal, body: body === undefined ? undefined : JSON.stringify(body) })
    } catch (error) {
      if (isAbort(error)) throw error // cancelled on purpose, not a network fault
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
      request<AuthResponse>('POST', '/api/auth/register', { body: { name, email, password } }),
    login: (email: string, password: string) =>
      request<AuthResponse>('POST', '/api/auth/login', { body: { email, password } }),

    listEvents: (page: number, signal?: AbortSignal) =>
      request<Page<Event>>('GET', `/api/events?page=${page}&size=${PAGE_SIZE}`, { signal }),
    searchEvents: (filters: SearchFilters, page: number, signal?: AbortSignal) => {
      const query = new URLSearchParams()
      for (const [key, value] of Object.entries(filters)) {
        if (value !== undefined && String(value).trim() !== '') query.set(key, String(value).trim())
      }
      query.set('page', String(page))
      query.set('size', String(PAGE_SIZE))
      return request<Page<Event>>('GET', `/api/events/search?${query}`, { signal })
    },
    createEvent: (input: NewEventInput) => request<Event>('POST', '/api/events', { body: input }),
    updateEvent: (id: number, input: EventInput) => request<Event>('PUT', `/api/events/${id}`, { body: input }),
    deleteEvent: (id: number) => request<void>('DELETE', `/api/events/${id}`),
    /** Send the same key on every retry of one action: the API then applies it at most once. */
    addSeats: (id: number, seats: number, idempotencyKey: string) =>
      request<Event>('POST', `/api/events/${id}/add-seats`, { body: { seats }, idempotencyKey }),

    bookTickets: (eventId: number, tickets: number, idempotencyKey: string) =>
      request<Booking>('POST', `/api/events/${eventId}/book`, { body: { tickets }, idempotencyKey }),
    myBookings: (signal?: AbortSignal) => request<Booking[]>('GET', '/api/bookings/me', { signal }),
    cancelBooking: (id: number) => request<Booking>('POST', `/api/bookings/${id}/cancel`),
  }
}

export type Api = ReturnType<typeof createApi>
