import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, createApi } from './client'

const fetchMock = vi.fn()
const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

describe('API client', () => {
  let token: string | null
  const onUnauthorized = vi.fn()
  const api = createApi({ fetch: fetchMock, getToken: () => token, onUnauthorized })

  beforeEach(() => {
    fetchMock.mockReset()
    onUnauthorized.mockReset()
    token = 'jwt-123'
  })

  it('sends the bearer token and a JSON body', async () => {
    fetchMock.mockResolvedValue(json(201, { id: 9 }))

    const booking = await api.bookTickets(4, 2, 'key-1')

    expect(booking).toEqual({ id: 9 })
    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/events/4/book')
    expect(init.method).toBe('POST')
    expect(init.headers.Authorization).toBe('Bearer jwt-123')
    expect(JSON.parse(init.body)).toEqual({ tickets: 2 })
  })

  it('sends the idempotency key with bookings and seat additions, so retries are safe', async () => {
    fetchMock.mockImplementation(async () => json(200, {}))

    await api.bookTickets(4, 2, 'booking-key')
    await api.addSeats(4, 50, 'seats-key')

    expect(fetchMock.mock.calls[0][1].headers['Idempotency-Key']).toBe('booking-key')
    expect(fetchMock.mock.calls[1][1].headers['Idempotency-Key']).toBe('seats-key')
  })

  it('leaves out search filters that are empty', async () => {
    fetchMock.mockResolvedValue(json(200, []))

    await api.searchEvents({ name: 'summit', venue: '', category: undefined, minPrice: '100' }, 0)

    expect(fetchMock.mock.calls[0][0]).toBe('/api/events/search?name=summit&minPrice=100&page=0&size=20')
  })

  it('asks for one page of events at a time', async () => {
    fetchMock.mockResolvedValue(json(200, { items: [], page: 1, size: 20, totalItems: 25, totalPages: 2 }))

    const page = await api.listEvents(1)

    expect(fetchMock.mock.calls[0][0]).toBe('/api/events?page=1&size=20')
    expect(page.totalItems).toBe(25)
  })

  it('passes an abort signal through, and an aborted request stays an abort rather than a network error', async () => {
    const controller = new AbortController()
    fetchMock.mockRejectedValue(new DOMException('The user aborted a request.', 'AbortError'))

    const error = await api.listEvents(0, controller.signal).catch((e: unknown) => e)

    expect(fetchMock.mock.calls[0][1].signal).toBe(controller.signal)
    expect(error).toMatchObject({ name: 'AbortError' })
  })

  it('treats 204 No Content as success with no body', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

    await expect(api.deleteEvent(3)).resolves.toBeUndefined()
  })

  it("turns an API problem into an ApiError carrying the server's message and field errors", async () => {
    fetchMock.mockResolvedValue(json(400, { detail: 'Some fields are invalid', errors: { code: 'must be 3-20 letters' } }))

    const error = await api.createEvent({} as never).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 400, message: 'Some fields are invalid', fieldErrors: { code: 'must be 3-20 letters' } })
  })

  it('explains a network failure in plain words', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(api.listEvents(0)).rejects.toMatchObject({
      status: 0, message: "Can't reach the server. Check your connection and try again.",
    })
  })

  it('signs the user out when a signed-in request comes back 401 (expired session)', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 401 }))

    await expect(api.myBookings()).rejects.toMatchObject({ status: 401 })
    expect(onUnauthorized).toHaveBeenCalledOnce()
  })

  it('does not sign anyone out when a login attempt is refused', async () => {
    token = null
    fetchMock.mockResolvedValue(json(401, { detail: 'Invalid email or password' }))

    await expect(api.login('a@b.c', 'nope')).rejects.toMatchObject({ message: 'Invalid email or password' })
    expect(onUnauthorized).not.toHaveBeenCalled()
  })
})
