import { useCallback, useEffect, useRef, useState } from 'react'

/** Loads data on mount; exposes reload (also used for "Try again") and setData for local updates. */
export function useLoad<T>(load: () => Promise<T>) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const latest = useRef(0)

  const run = useCallback(async (loader: () => Promise<T>) => {
    const call = ++latest.current // ignore answers to requests that were superseded
    setLoading(true)
    setError(null)
    try {
      const result = await loader()
      if (call === latest.current) setData(result)
    } catch (e) {
      if (call === latest.current) setError(e instanceof Error ? e.message : 'Something went wrong.')
    } finally {
      if (call === latest.current) setLoading(false)
    }
  }, [])

  const loaderRef = useRef(load)
  const reload = useCallback((next?: () => Promise<T>) => {
    if (next) loaderRef.current = next
    return run(loaderRef.current)
  }, [run])

  useEffect(() => {
    void reload()
  }, [reload])

  return { data, error, loading, reload, setData }
}
