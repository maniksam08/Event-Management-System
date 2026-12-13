import { act, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import type { AuthResponse } from '../api/types'
import { AuthProvider, useAuth } from './AuthContext'
import { saveSession } from './session'

const session: AuthResponse = {
  token: 't', expiresAt: '2099-01-01T00:00:00Z', user: { id: 2, name: 'Asha Rao', email: 'asha@example.com', role: 'USER' },
}

function WhoIsSignedIn() {
  const { user } = useAuth()
  return <p>{user ? `Signed in as ${user.name}` : 'Signed out'}</p>
}

/** What the browser does in every other tab when one tab changes localStorage. */
function anotherTabChangesTheSession(newValue: string | null) {
  act(() => {
    window.dispatchEvent(new StorageEvent('storage', { key: 'stub.session', newValue }))
  })
}

describe('AuthProvider across tabs', () => {
  afterEach(() => saveSession(null))

  it('signs this tab out when the user signs out in another tab', () => {
    saveSession(session)
    render(<AuthProvider><WhoIsSignedIn /></AuthProvider>)
    expect(screen.getByText('Signed in as Asha Rao')).toBeInTheDocument()

    saveSession(null)
    anotherTabChangesTheSession(null)

    expect(screen.getByText('Signed out')).toBeInTheDocument()
  })

  it('picks up a sign-in made in another tab', () => {
    render(<AuthProvider><WhoIsSignedIn /></AuthProvider>)

    saveSession(session)
    anotherTabChangesTheSession(JSON.stringify(session))

    expect(screen.getByText('Signed in as Asha Rao')).toBeInTheDocument()
  })
})
