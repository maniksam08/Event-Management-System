import { createContext, useCallback, useContext, useMemo, useRef, useState, type ReactNode } from 'react'
import { createApi, type Api } from '../api/client'
import type { AuthResponse, User } from '../api/types'
import { loadSession, saveSession } from './session'

export interface Auth {
  user: User | null
  token: string | null
  signIn: (session: AuthResponse) => void
  signOut: () => void
}

export const AuthContext = createContext<Auth | null>(null)
export const ApiContext = createContext<Api | null>(null)

export function useAuth(): Auth {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth must be used inside <AuthProvider>')
  return auth
}

export function useApi(): Api {
  const api = useContext(ApiContext)
  if (!api) throw new Error('useApi must be used inside <AuthProvider>')
  return api
}

/** Holds the signed-in session and the API client that uses its token. */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthResponse | null>(() => loadSession())
  const token = useRef(session?.token ?? null)

  const signIn = useCallback((next: AuthResponse) => {
    token.current = next.token
    saveSession(next)
    setSession(next)
  }, [])

  const signOut = useCallback(() => {
    token.current = null
    saveSession(null)
    setSession(null)
  }, [])

  const api = useMemo(() => createApi({ getToken: () => token.current, onUnauthorized: signOut }), [signOut])
  const auth = useMemo<Auth>(
    () => ({ user: session?.user ?? null, token: session?.token ?? null, signIn, signOut }),
    [session, signIn, signOut],
  )

  return (
    <ApiContext.Provider value={api}>
      <AuthContext.Provider value={auth}>{children}</AuthContext.Provider>
    </ApiContext.Provider>
  )
}
