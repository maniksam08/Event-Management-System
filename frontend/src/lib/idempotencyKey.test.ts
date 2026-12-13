import { afterEach, describe, expect, it, vi } from 'vitest'
import { newIdempotencyKey } from './idempotencyKey'

const UUID_V4 = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/

describe('newIdempotencyKey', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('returns a random v4 UUID', () => {
    const key = newIdempotencyKey()
    expect(key).toMatch(UUID_V4)
    expect(newIdempotencyKey()).not.toBe(key)
  })

  it('still works where crypto.randomUUID is missing (plain http on a LAN address)', () => {
    const realCrypto = globalThis.crypto
    vi.stubGlobal('crypto', { getRandomValues: realCrypto.getRandomValues.bind(realCrypto) }) // no randomUUID

    expect(newIdempotencyKey()).toMatch(UUID_V4)
  })
})
