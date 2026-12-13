import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { anEvent, aBooking, pageOf } from '../test/fixtures'
import { fakeApi, renderPage } from '../test/renderPage'
import { EventsPage } from './EventsPage'

const concert = anEvent({ id: 1, name: 'Arijit Singh Live', startsAt: '2099-03-10T14:00:00Z', seatsAvailable: 20 })
const summit = anEvent({ id: 2, name: 'Java Summit', category: 'CONFERENCE', startsAt: '2099-04-10T04:00:00Z' })

describe('EventsPage', () => {
  it('lists the upcoming events', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert, summit]))
    renderPage(<EventsPage />, { api })

    expect(await screen.findByRole('heading', { name: 'Arijit Singh Live' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Java Summit' })).toBeInTheDocument()
  })

  it('searches with the filters the user filled in', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert, summit]))
    api.searchEvents.mockResolvedValue(pageOf([summit]))
    renderPage(<EventsPage />, { api })
    await screen.findByRole('heading', { name: 'Arijit Singh Live' })

    await userEvent.type(screen.getByLabelText('Event name'), 'summit')
    await userEvent.selectOptions(screen.getByLabelText('Category'), 'CONFERENCE')
    await userEvent.type(screen.getByLabelText('From'), '2099-04-10')
    await userEvent.type(screen.getByLabelText('To'), '2099-04-12')
    await userEvent.click(screen.getByRole('button', { name: 'Search' }))

    // dates go as plain calendar dates: the server matches them against each event's venue-local date
    expect(api.searchEvents).toHaveBeenCalledWith(expect.objectContaining({
      name: 'summit', category: 'CONFERENCE', from: '2099-04-10', to: '2099-04-12',
    }), 0, expect.any(AbortSignal))
    expect(await screen.findByText('1 event found')).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Arijit Singh Live' })).not.toBeInTheDocument()
  })

  it('shows the first page with the full count, and loads more on request until the last page', async () => {
    const first = Array.from({ length: 20 }, (_, i) => anEvent({ id: i + 1, name: `Show ${i + 1}`, startsAt: '2099-05-01T14:00:00Z' }))
    const rest = Array.from({ length: 5 }, (_, i) => anEvent({ id: i + 21, name: `Show ${i + 21}`, startsAt: '2099-06-01T14:00:00Z' }))
    const api = fakeApi()
    api.listEvents.mockResolvedValueOnce(pageOf(first, { totalItems: 25 }))
      .mockResolvedValueOnce(pageOf(rest, { page: 1, totalItems: 25 }))
    renderPage(<EventsPage />, { api })

    expect(await screen.findByText('25 upcoming events')).toBeInTheDocument()
    expect(screen.getAllByRole('article')).toHaveLength(20)
    await userEvent.click(screen.getByRole('button', { name: 'Show more events' }))

    expect(api.listEvents).toHaveBeenLastCalledWith(1)
    expect(await screen.findByRole('heading', { name: 'Show 25' })).toBeInTheDocument()
    expect(screen.getAllByRole('article')).toHaveLength(25)
    expect(screen.queryByRole('button', { name: 'Show more events' })).not.toBeInTheDocument()
  })

  it('says so plainly when there are no events at all', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([]))
    renderPage(<EventsPage />, { api })

    expect(await screen.findByText('No upcoming events yet. Check back soon.')).toBeInTheDocument()
  })

  it('suggests loosening the filters when a search finds nothing', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert]))
    api.searchEvents.mockResolvedValue(pageOf([]))
    renderPage(<EventsPage />, { api })
    await screen.findByRole('heading', { name: 'Arijit Singh Live' })

    await userEvent.type(screen.getByLabelText('Venue'), 'moon')
    await userEvent.click(screen.getByRole('button', { name: 'Search' }))

    expect(await screen.findByText('No upcoming events match. Try fewer filters.')).toBeInTheDocument()
  })

  it('books tickets, confirms it and shows the new seat count', async () => {
    const api = fakeApi()
    api.listEvents.mockResolvedValue(pageOf([concert]))
    api.bookTickets.mockResolvedValue(aBooking({ tickets: 2 }))
    renderPage(<EventsPage />, { api })

    await userEvent.click(await screen.findByRole('button', { name: 'Book' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.clear(within(dialog).getByLabelText('Tickets'))
    await userEvent.type(within(dialog).getByLabelText('Tickets'), '2')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Book 2 tickets' }))

    expect(api.bookTickets).toHaveBeenCalledWith(1, 2, expect.any(String))
    expect(await screen.findByRole('status')).toHaveTextContent('Booked 2 tickets for Arijit Singh Live.')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(await screen.findByText('18')).toBeInTheDocument()
  })

  it('shows an error with a way to retry when events fail to load', async () => {
    const api = fakeApi()
    api.listEvents.mockRejectedValueOnce(new Error('down')).mockResolvedValueOnce(pageOf([concert]))
    renderPage(<EventsPage />, { api })

    await userEvent.click(await screen.findByRole('button', { name: 'Try again' }))

    expect(await screen.findByRole('heading', { name: 'Arijit Singh Live' })).toBeInTheDocument()
  })
})
