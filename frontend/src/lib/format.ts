const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })
const rupeesAndPaise = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 2 })

/** ₹1,499 for whole amounts, ₹1,999.50 otherwise. */
export function formatPrice(amount: number): string {
  return Number.isInteger(amount) ? rupees.format(amount) : rupeesAndPaise.format(amount)
}

/** "Wed 10 Mar 2027, 7:30 pm" in the viewer's own time zone. */
export function formatDateTime(iso: string): string {
  const date = new Date(iso)
  const day = date.toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' })
  const time = date.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit' })
  return `${day.replace(/,/g, '')}, ${time}`
}

export function plural(count: number, one: string, many: string): string {
  return count === 1 ? one : many
}
