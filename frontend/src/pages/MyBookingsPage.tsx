import { useState } from 'react'
import { Link } from 'react-router-dom'
import type { Booking } from '../api/types'
import { useApi } from '../auth/AuthContext'
import { BookingRow } from '../components/BookingRow'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { LoadError, Notice } from '../components/Notice'
import { plural } from '../lib/format'
import { useLoad } from '../lib/useLoad'

export function MyBookingsPage() {
  const api = useApi()
  const bookings = useLoad((signal) => api.myBookings(signal))
  const [cancelling, setCancelling] = useState<Booking | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  async function cancel(booking: Booking) {
    const updated = await api.cancelBooking(booking.id)
    bookings.setData((list) => list?.map((b) => (b.id === updated.id ? updated : b)) ?? null)
    setCancelling(null)
    setNotice(`Booking for ${booking.eventName} cancelled.`)
  }

  return (
    <>
      <h1 className="mb-6 text-4xl font-bold sm:text-5xl">My bookings</h1>
      {notice && <Notice message={notice} onDismiss={() => setNotice(null)} />}

      {bookings.error ? (
        <LoadError message={`Couldn’t load your bookings. ${bookings.error}`} onRetry={() => void bookings.reload()} />
      ) : bookings.loading && !bookings.data ? (
        <p className="text-ink-soft">Loading bookings…</p>
      ) : bookings.data?.length === 0 ? (
        <div className="bg-paper rounded-2xl p-8">
          <p className="mb-4">No bookings yet.</p>
          <Link to="/" className="bg-ink inline-block rounded-lg px-4 py-2 font-semibold text-white">Find an event</Link>
        </div>
      ) : (
        <div className="flex flex-col gap-3">
          {bookings.data?.map((b) => <BookingRow key={b.id} booking={b} onCancel={setCancelling} />)}
        </div>
      )}

      {cancelling && (
        <ConfirmDialog
          title="Cancel this booking?"
          message={`${cancelling.tickets} ${plural(cancelling.tickets, 'ticket', 'tickets')} for ${cancelling.eventName} will be released.`}
          confirmLabel="Yes, cancel booking"
          cancelLabel="Keep booking"
          onConfirm={() => cancel(cancelling)}
          onClose={() => setCancelling(null)}
        />
      )}
    </>
  )
}
