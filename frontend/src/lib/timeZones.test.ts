import { afterEach, describe, expect, it, vi } from 'vitest'
import { timeZoneOptions } from './timeZones'

describe('timeZoneOptions', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('lists region zones sorted, without fixed-offset Etc/ zones', () => {
    const zones = timeZoneOptions()

    expect(zones).toContain('Europe/London')
    expect(zones).toContain('Asia/Kolkata')
    expect(zones.some((z) => z.startsWith('Etc/') || !z.includes('/'))).toBe(false)
    expect(zones).toEqual([...zones].sort())
  })

  it("still offers Indian time and the event's own zone in browsers without a zone list", () => {
    vi.stubGlobal('Intl', { ...Intl, supportedValuesOf: undefined })

    expect(timeZoneOptions('Europe/London')).toEqual(['Asia/Kolkata', 'Europe/London'])
  })

  it('never lists a zone twice', () => {
    const zones = timeZoneOptions('Asia/Kolkata', 'Asia/Kolkata')

    expect(zones.filter((z) => z === 'Asia/Kolkata')).toHaveLength(1)
  })
})
