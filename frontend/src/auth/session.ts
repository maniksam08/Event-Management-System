import type { AuthResponse } from '../api/types'

/** localStorage key; other tabs watch it to follow sign-in and sign-out. */
export const SESSION_KEY = 'stub.session'

/**
 * The session lives in localStorage so a refresh keeps the user signed in.
 * Storage can be unavailable (private mode, blocked cookies), so every access is guarded.
 */
export function loadSession(now = new Date()): AuthResponse | null {
  try {
    const raw = localStorage.getItem(SESSION_KEY)
    if (!raw) return null
    const session = JSON.parse(raw) as AuthResponse
    return new Date(session.expiresAt) > now ? session : null
  } catch {
    return null
  }
}

export function saveSession(session: AuthResponse | null): void {
  try {
    if (session) localStorage.setItem(SESSION_KEY, JSON.stringify(session))
    else localStorage.removeItem(SESSION_KEY)
  } catch {
    // Not persisted; the user simply signs in again next visit.
  }
}
