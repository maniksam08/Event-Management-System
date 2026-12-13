import { act, renderHook, waitFor } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { useLoad } from './useLoad'

const never = () => new Promise<never>(() => {})

describe('useLoad', () => {
  it('gives the loader an abort signal and aborts it when a newer request replaces it', async () => {
    const signals: AbortSignal[] = []
    const loader = vi.fn((signal: AbortSignal) => {
      signals.push(signal)
      return never()
    })
    const { result } = renderHook(() => useLoad(loader))
    await waitFor(() => expect(signals).toHaveLength(1))

    act(() => {
      void result.current.reload()
    })

    expect(signals).toHaveLength(2)
    expect(signals[0].aborted).toBe(true)
    expect(signals[1].aborted).toBe(false)
  })

  it('aborts the request in flight when the page is left', async () => {
    let signal: AbortSignal | undefined
    const { unmount } = renderHook(() => useLoad((s) => {
      signal = s
      return never()
    }))
    await waitFor(() => expect(signal).toBeDefined())

    unmount()

    expect(signal?.aborted).toBe(true)
  })

  it('never reports an aborted request as an error', async () => {
    const loader = vi.fn((signal: AbortSignal) => new Promise<string>((_, reject) => {
      signal.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError')))
    }))
    const { result } = renderHook(() => useLoad(loader))
    await waitFor(() => expect(loader).toHaveBeenCalledTimes(1))

    loader.mockImplementationOnce(async () => 'fresh')
    await act(() => result.current.reload())

    expect(result.current.error).toBeNull()
    expect(result.current.data).toBe('fresh')
  })
})
