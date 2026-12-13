import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { anEvent } from '../test/fixtures'
import { EventTicket } from './EventTicket'

const now = new Date('2027-03-01T10:00:00Z')

describe('EventTicket', () => {
  it('shows what, where, how much and how many seats are left', () => {
    render(<EventTicket event={anEvent()} now={now} onBook={() => {}} />)

    expect(screen.getByRole('heading', { name: 'Arijit Singh Live' })).toBeInTheDocument()
    expect(screen.getByText('JLN Stadium, Delhi')).toBeInTheDocument()
    expect(screen.getByText('₹1,499')).toBeInTheDocument()
    expect(screen.getByText('Wed 10 Mar 2027, 7:30 pm IST')).toBeInTheDocument()
    expect(screen.getByText('20')).toBeInTheDocument()
    expect(screen.getByText('seats left')).toBeInTheDocument()
  })

  it('opens booking for this event when Book is pressed', async () => {
    const onBook = vi.fn()
    const event = anEvent()
    render(<EventTicket event={event} now={now} onBook={onBook} />)

    await userEvent.click(screen.getByRole('button', { name: 'Book' }))

    expect(onBook).toHaveBeenCalledWith(event)
  })

  it('disables booking and says why when the event is sold out', () => {
    render(<EventTicket event={anEvent({ seatsAvailable: 0 })} now={now} onBook={() => {}} />)

    expect(screen.getByRole('button', { name: 'Sold out' })).toBeDisabled()
  })

  it('disables booking and says why when the event has started', () => {
    render(<EventTicket event={anEvent({ startsAt: '2027-02-28T10:00:00Z' })} now={now} onBook={() => {}} />)

    expect(screen.getByRole('button', { name: 'Already started' })).toBeDisabled()
  })

  it('uses the singular for the last seat', () => {
    render(<EventTicket event={anEvent({ seatsAvailable: 1 })} now={now} onBook={() => {}} />)

    expect(screen.getByText('seat left')).toBeInTheDocument()
  })
})
