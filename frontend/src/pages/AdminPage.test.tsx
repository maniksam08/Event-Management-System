import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { ApiError } from '../api/client'
import { anEvent, pageOf } from '../test/fixtures'
import { admin, fakeApi, renderPage } from '../test/renderPage'
import { AdminPage } from './AdminPage'

const concert = anEvent({
  id: 1, code: 'ARJ-01', startsAt: '2099-03-10T14:00:00Z', localStartsAt: '2099-03-10T19:30:00', seatsAvailable: 20,
})

async function fillNewEvent() {
  await userEvent.type(screen.getByLabelText('Event code'), 'JAVA-01')
  await userEvent.type(screen.getByLabelText('Name'), 'Java Summit')
  await userEvent.type(screen.getByLabelText('Venue'), 'Bangalore International Centre')
  await userEvent.selectOptions(screen.getByLabelText('Category'), 'CONFERENCE')
  await userEvent.type(screen.getByLabelText('Starts at (venue time)'), '2099-05-01T10:00')
  await userEvent.selectOptions(screen.getByLabelText('Venue time zone'), 'Europe/London')
  await userEvent.type(screen.getByLabelText('Ticket price (₹)'), '4999')
  await userEvent.type(screen.getByLabelText('Seats'), '300')
}

describe('AdminPage', () => {
  it('loads more events on request', async () => {
    const api = fakeApi()
    const later = anEvent({ id: 2, code: 'LATER-01', name: 'Later Show', startsAt: '2099-09-10T14:00:00Z' })
    api.listEvents.mockResolvedValueOnce(pageOf([concert], { size: 1, totalItems: 2 }))
      .mockResolvedValueOnce(pageOf([later], { page: 1, size: 1, totalItems: 2 }))
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'Show more events' }))

    expect(await screen.findByText('Later Show')).toBeInTheDocument()
    expect(screen.getByText('Arijit Singh Live')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Show more events' })).not.toBeInTheDocument()
  })

  it('offers Indian time even where the browser only knows it by its old name', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([]))
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'New event' }))

    expect(screen.getByRole('option', { name: 'Asia/Kolkata' })).toBeInTheDocument()
  })

  it('adds a new event', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([]))
    api.createEvent.mockResolvedValue(anEvent({ id: 5, name: 'Java Summit' }))
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'New event' }))
    await fillNewEvent()
    await userEvent.click(screen.getByRole('button', { name: 'Add event' }))

    expect(api.createEvent).toHaveBeenCalledWith({
      code: 'JAVA-01', name: 'Java Summit', venue: 'Bangalore International Centre', category: 'CONFERENCE',
      localStartsAt: '2099-05-01T10:00', timeZone: 'Europe/London', ticketPrice: 4999, seatsAvailable: 300,
    })
    expect(await screen.findByRole('status')).toHaveTextContent('Added Java Summit.')
  })

  it("shows the server's reason, e.g. a duplicate event code", async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([]))
    api.createEvent.mockRejectedValue(new ApiError(409, 'Event code JAVA-01 is already in use'))
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'New event' }))
    await fillNewEvent()
    await userEvent.click(screen.getByRole('button', { name: 'Add event' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Event code JAVA-01 is already in use')
  })

  it('edits an event without touching its seats', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert]))
    api.updateEvent.mockResolvedValue({ ...concert, venue: 'New Venue' })
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'Edit Arijit Singh Live' }))
    expect(screen.queryByLabelText('Seats')).not.toBeInTheDocument()
    expect(screen.getByLabelText('Starts at (venue time)')).toHaveValue('2099-03-10T19:30')
    expect(screen.getByLabelText('Venue time zone')).toHaveValue('Asia/Kolkata')
    await userEvent.clear(screen.getByLabelText('Venue'))
    await userEvent.type(screen.getByLabelText('Venue'), 'New Venue')
    await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))

    expect(api.updateEvent).toHaveBeenCalledWith(1, expect.objectContaining({
      venue: 'New Venue', code: 'ARJ-01', localStartsAt: '2099-03-10T19:30', timeZone: 'Asia/Kolkata',
    }))
    expect(await screen.findByRole('status')).toHaveTextContent('Saved Arijit Singh Live.')
  })

  it('adds seats to an event', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert]))
    api.addSeats.mockResolvedValue({ ...concert, seatsAvailable: 70 })
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'Add seats to Arijit Singh Live' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.type(within(dialog).getByLabelText('Seats to add'), '50')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Add seats' }))

    expect(api.addSeats).toHaveBeenCalledWith(1, 50, expect.any(String))
    expect(await screen.findByRole('status')).toHaveTextContent('Arijit Singh Live now has 70 seats available.')
  })

  it('retries adding seats with the same key after a failure', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert]))
    api.addSeats.mockRejectedValueOnce(new ApiError(503, 'This event is very busy right now. Please try again.'))
      .mockResolvedValueOnce({ ...concert, seatsAvailable: 70 })
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'Add seats to Arijit Singh Live' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.type(within(dialog).getByLabelText('Seats to add'), '50')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Add seats' }))
    await within(dialog).findByRole('alert')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Add seats' }))

    expect(api.addSeats).toHaveBeenCalledTimes(2)
    expect(api.addSeats.mock.calls[1][2]).toBe(api.addSeats.mock.calls[0][2])
  })

  it('deletes an event after confirmation, or explains why it cannot', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert]))
    api.deleteEvent.mockRejectedValue(new ApiError(409, 'Event has 3 confirmed booking(s) and cannot be deleted'))
    renderPage(<AdminPage />, { api, user: admin, path: '/admin' })

    await userEvent.click(await screen.findByRole('button', { name: 'Delete Arijit Singh Live' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Delete event' }))

    expect(api.deleteEvent).toHaveBeenCalledWith(1)
    expect(await screen.findByRole('alert')).toHaveTextContent('Event has 3 confirmed booking(s) and cannot be deleted')
  })
})
