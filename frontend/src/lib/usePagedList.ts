import { useCallback, useRef, useState } from 'react'
import { ApiError, type Page } from '../api/client'
import { useLoad } from './useLoad'

export type FetchPage<T> = (page: number, signal?: AbortSignal) => Promise<Page<T>>

/**
 * A list shown page by page: the first page loads on mount, "show more" appends the next one.
 * setFetcher switches to another query (e.g. a search) and starts again from its first page.
 */
export function usePagedList<T>(initial: FetchPage<T>) {
  const fetcher = useRef(initial)
  const list = useLoad((signal) => fetcher.current(0, signal))
  const [loadingMore, setLoadingMore] = useState(false)
  const [loadMoreError, setLoadMoreError] = useState<string | null>(null)

  const setFetcher = useCallback((next: FetchPage<T>) => {
    fetcher.current = next
    setLoadMoreError(null)
    return list.reload()
  }, [list])

  async function loadMore() {
    if (!list.data) return
    const query = fetcher.current
    setLoadingMore(true)
    setLoadMoreError(null)
    try {
      const more = await query(list.data.page + 1)
      // If the user started another search meanwhile, this page belongs to the old one: drop it.
      if (fetcher.current === query) {
        list.setData((current) => current && { ...more, items: [...current.items, ...more.items] })
      }
    } catch (e) {
      setLoadMoreError(e instanceof ApiError ? e.message : 'Couldn’t load more. Please try again.')
    } finally {
      setLoadingMore(false)
    }
  }

  const hasMore = list.data !== null && list.data.page + 1 < list.data.totalPages
  return { ...list, setFetcher, loadMore, loadingMore, loadMoreError, hasMore }
}
