import { useCallback, useEffect, useRef, useState } from 'react'
import { isAbort } from '../api/client'

/**
 * Loads data on mount; exposes reload (also used for "Try again") and setData for local updates.
 * Each load gets an AbortSignal: starting a newer load, or leaving the page, cancels the one in flight,
 * so superseded requests stop using the network and can never overwrite newer data.
 */
export function useLoad<T>(load: (signal: AbortSignal) => Promise<T>) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const inFlight = useRef<AbortController | null>(null)
  const loaderRef = useRef(load)

  const reload = useCallback(async (next?: (signal: AbortSignal) => Promise<T>) => {
    if (next) loaderRef.current = next
    inFlight.current?.abort()
    const controller = new AbortController()
    inFlight.current = controller
    setLoading(true)
    setError(null)
    try {
      const result = await loaderRef.current(controller.signal)
      if (!controller.signal.aborted) setData(result)
    } catch (e) {
      if (!controller.signal.aborted && !isAbort(e)) setError(e instanceof Error ? e.message : 'Something went wrong.')
    } finally {
      if (inFlight.current === controller) {
        inFlight.current = null
        setLoading(false)
      }
    }
  }, [])

  useEffect(() => {
    void reload()
    return () => inFlight.current?.abort()
  }, [reload])

  return { data, error, loading, reload, setData }
}
