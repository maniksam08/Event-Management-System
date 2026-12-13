import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { aBooking } from '../test/fixtures'
import { BookingRow } from './BookingRow'

describe('BookingRow', () => {
  it('shows the event, tickets and amount paid', () => {
    render(<BookingRow booking={aBooking()} onCancel={vi.fn()} />)

    expect(screen.getByRole('heading', { name: 'Arijit Singh Live' })).toBeInTheDocument()
    expect(screen.getByText('2 tickets')).toBeInTheDocument()
    expect(screen.getByText('Wed 10 Mar 2027, 7:30 pm IST')).toBeInTheDocument()
    expect(screen.getByText('₹2,998')).toBeInTheDocument()
  })

  it('offers Cancel on a booking that can still be cancelled', async () => {
    const onCancel = vi.fn()
    const booking = aBooking()
    render(<BookingRow booking={booking} onCancel={onCancel} />)

    await userEvent.click(screen.getByRole('button', { name: 'Cancel booking' }))

    expect(onCancel).toHaveBeenCalledWith(booking)
  })

  it('has no Cancel button once the booking is cancelled, and says so', () => {
    render(<BookingRow booking={aBooking({ status: 'CANCELLED', cancellable: false })} onCancel={vi.fn()} />)

    expect(screen.queryByRole('button', { name: 'Cancel booking' })).not.toBeInTheDocument()
    expect(screen.getByText('Cancelled')).toBeInTheDocument()
  })

  it('has no Cancel button once the event has started', () => {
    render(<BookingRow booking={aBooking({ cancellable: false })} onCancel={vi.fn()} />)

    expect(screen.queryByRole('button', { name: 'Cancel booking' })).not.toBeInTheDocument()
    expect(screen.getByText('Event started')).toBeInTheDocument()
  })
})
