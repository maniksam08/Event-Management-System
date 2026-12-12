import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { aBooking } from '../test/fixtures'
import { fakeApi, renderPage } from '../test/renderPage'
import { MyBookingsPage } from './MyBookingsPage'

describe('MyBookingsPage', () => {
  it('cancels a booking after the user confirms, and marks it cancelled', async () => {
    const api = fakeApi()
    const booking = aBooking()
    api.myBookings.mockResolvedValue([booking])
    api.cancelBooking.mockResolvedValue({ ...booking, status: 'CANCELLED', cancellable: false })
    renderPage(<MyBookingsPage />, { api, path: '/bookings' })

    await userEvent.click(await screen.findByRole('button', { name: 'Cancel booking' }))
    const dialog = screen.getByRole('dialog')
    expect(dialog).toHaveTextContent('2 tickets for Arijit Singh Live will be released.')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Yes, cancel booking' }))

    expect(api.cancelBooking).toHaveBeenCalledWith(7)
    expect(await screen.findByText('Cancelled')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Cancel booking' })).not.toBeInTheDocument()
  })

  it('keeps the booking when the user changes their mind', async () => {
    const api = fakeApi()
    api.myBookings.mockResolvedValue([aBooking()])
    renderPage(<MyBookingsPage />, { api, path: '/bookings' })

    await userEvent.click(await screen.findByRole('button', { name: 'Cancel booking' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Keep booking' }))

    expect(api.cancelBooking).not.toHaveBeenCalled()
    expect(screen.getByRole('button', { name: 'Cancel booking' })).toBeInTheDocument()
  })

  it('invites the user to browse events when they have no bookings', async () => {
    const api = fakeApi()
    api.myBookings.mockResolvedValue([])
    renderPage(<MyBookingsPage />, { api, path: '/bookings' })

    expect(await screen.findByText('No bookings yet.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Find an event' })).toHaveAttribute('href', '/')
  })
})
