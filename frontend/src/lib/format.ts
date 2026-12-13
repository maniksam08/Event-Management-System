const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })
const rupeesAndPaise = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 2 })

/** ₹1,499 for whole amounts, ₹1,999.50 otherwise. */
export function formatPrice(amount: number): string {
  return Number.isInteger(amount) ? rupees.format(amount) : rupeesAndPaise.format(amount)
}

/**
 * "Wed 10 Mar 2027, 7:30 pm IST": the moment as the venue's clocks show it, with the zone,
 * so a ticket reads the same wherever the viewer is.
 */
export function formatDateTime(iso: string, timeZone: string): string {
  const date = new Date(iso)
  const day = date.toLocaleDateString('en-IN', { timeZone, weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' })
  const time = date.toLocaleTimeString('en-IN', { timeZone, hour: 'numeric', minute: '2-digit', timeZoneName: 'short' })
  return `${day.replace(/,/g, '')}, ${time}`
}

export function plural(count: number, one: string, many: string): string {
  return count === 1 ? one : many
}
