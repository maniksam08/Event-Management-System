import { describe, expect, it } from 'vitest'
import { formatDateTime, formatPrice } from './format'

describe('formatDateTime', () => {
  it("shows the time on the venue's clock, with the zone, whatever the viewer's own zone", () => {
    expect(formatDateTime('2027-07-10T14:00:00Z', 'Asia/Kolkata')).toBe('Sat 10 Jul 2027, 7:30 pm IST')
    expect(formatDateTime('2027-07-10T14:00:00Z', 'Europe/London')).toBe('Sat 10 Jul 2027, 3:00 pm GMT+1')
  })
})

describe('formatPrice', () => {
  it('shows whole rupees without paise and keeps paise when there are any', () => {
    expect(formatPrice(1499)).toBe('₹1,499')
    expect(formatPrice(1999.5)).toBe('₹1,999.50')
  })
})
