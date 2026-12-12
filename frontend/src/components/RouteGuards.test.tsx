import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import type { User } from '../api/types'
import { AuthContext } from '../auth/AuthContext'
import { admin, asha } from '../test/renderPage'
import { RequireAdmin, RequireUser } from './RouteGuards'

function visit(path: string, user: User | null) {
  render(
    <AuthContext.Provider value={{ user, token: user ? 't' : null, signIn: vi.fn(), signOut: vi.fn() }}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/login" element={<p>Sign-in page</p>} />
          <Route element={<RequireUser />}>
            <Route path="/" element={<p>Events page</p>} />
            <Route element={<RequireAdmin />}>
              <Route path="/admin" element={<p>Admin page</p>} />
            </Route>
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('route guards', () => {
  it('sends a visitor who is not signed in to the sign-in page', () => {
    visit('/', null)
    expect(screen.getByText('Sign-in page')).toBeInTheDocument()
  })

  it('lets a signed-in user see the events', () => {
    visit('/', asha)
    expect(screen.getByText('Events page')).toBeInTheDocument()
  })

  it('keeps regular users out of the admin pages', () => {
    visit('/admin', asha)
    expect(screen.getByText('Events page')).toBeInTheDocument()
  })

  it('lets an admin into the admin pages', () => {
    visit('/admin', admin)
    expect(screen.getByText('Admin page')).toBeInTheDocument()
  })
})
