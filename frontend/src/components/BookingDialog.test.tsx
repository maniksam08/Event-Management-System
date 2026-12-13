import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '../api/client'
import { anEvent } from '../test/fixtures'
import { BookingDialog } from './BookingDialog'

const ticketsField = () => screen.getByLabelText('Tickets')

describe('BookingDialog', () => {
  it('starts at one ticket and shows the total', () => {
    render(<BookingDialog event={anEvent()} onConfirm={vi.fn()} onClose={vi.fn()} />)

    expect(ticketsField()).toHaveValue('1')
    expect(screen.getByText('₹1,499')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Book 1 ticket' })).toBeEnabled()
  })

  it('updates the total as the number of tickets changes', async () => {
    render(<BookingDialog event={anEvent()} onConfirm={vi.fn()} onClose={vi.fn()} />)

    await userEvent.clear(ticketsField())
    await userEvent.type(ticketsField(), '3')

    expect(screen.getByText('₹4,497')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Book 3 tickets' })).toBeEnabled()
  })

  it('the + and − buttons stay within 1 and the seats available', async () => {
    render(<BookingDialog event={anEvent({ seatsAvailable: 2 })} onConfirm={vi.fn()} onClose={vi.fn()} />)

    await userEvent.click(screen.getByRole('button', { name: 'One fewer ticket' }))
    expect(ticketsField()).toHaveValue('1')
    await userEvent.click(screen.getByRole('button', { name: 'One more ticket' }))
    await userEvent.click(screen.getByRole('button', { name: 'One more ticket' }))
    expect(ticketsField()).toHaveValue('2')
  })

  it('explains an invalid count and does not allow booking', async () => {
    render(<BookingDialog event={anEvent({ seatsAvailable: 5 })} onConfirm={vi.fn()} onClose={vi.fn()} />)

    await userEvent.clear(ticketsField())
    await userEvent.type(ticketsField(), '2.5')

    expect(screen.getByText('Enter a whole number of tickets, at least 1')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /^Book/ })).toBeDisabled()
  })

  it('books the chosen number of tickets', async () => {
    const onConfirm = vi.fn().mockResolvedValue(undefined)
    render(<BookingDialog event={anEvent()} onConfirm={onConfirm} onClose={vi.fn()} />)

    await userEvent.clear(ticketsField())
    await userEvent.type(ticketsField(), '2')
    await userEvent.click(screen.getByRole('button', { name: 'Book 2 tickets' }))

    expect(onConfirm).toHaveBeenCalledWith(2, expect.stringMatching(/^[0-9a-f-]{36}$/))
  })

  it('retries after a lost connection with the same key, so a booking that did go through is not repeated', async () => {
    const onConfirm = vi.fn()
      .mockRejectedValueOnce(new ApiError(0, "Can't reach the server. Check your connection and try again."))
      .mockResolvedValueOnce(undefined)
    render(<BookingDialog event={anEvent()} onConfirm={onConfirm} onClose={vi.fn()} />)

    await userEvent.click(screen.getByRole('button', { name: 'Book 1 ticket' }))
    await screen.findByRole('alert')
    await userEvent.click(screen.getByRole('button', { name: 'Book 1 ticket' }))

    expect(onConfirm).toHaveBeenCalledTimes(2)
    expect(onConfirm.mock.calls[1][1]).toBe(onConfirm.mock.calls[0][1])
  })

  it('uses a fresh key for each new booking', async () => {
    const onConfirm = vi.fn().mockResolvedValue(undefined)
    const { unmount } = render(<BookingDialog event={anEvent()} onConfirm={onConfirm} onClose={vi.fn()} />)
    await userEvent.click(screen.getByRole('button', { name: 'Book 1 ticket' }))
    unmount()
    render(<BookingDialog event={anEvent()} onConfirm={onConfirm} onClose={vi.fn()} />)
    await userEvent.click(screen.getByRole('button', { name: 'Book 1 ticket' }))

    expect(onConfirm.mock.calls[1][1]).not.toBe(onConfirm.mock.calls[0][1])
  })

  it("shows the server's reason when booking fails", async () => {
    const onConfirm = vi.fn().mockRejectedValue(new ApiError(409, 'Only 1 seats are available'))
    render(<BookingDialog event={anEvent()} onConfirm={onConfirm} onClose={vi.fn()} />)

    await userEvent.click(screen.getByRole('button', { name: 'Book 1 ticket' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Only 1 seats are available')
  })
})
