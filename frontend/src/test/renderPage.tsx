import { render } from '@testing-library/react'
import type { ReactElement } from 'react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { vi } from 'vitest'
import type { Api } from '../api/client'
import type { User } from '../api/types'
import { ApiContext, AuthContext, type Auth } from '../auth/AuthContext'

export type FakeApi = { [K in keyof Api]: ReturnType<typeof vi.fn> }

export function fakeApi(): FakeApi {
  const names: (keyof Api)[] = ['register', 'login', 'listEvents', 'searchEvents', 'createEvent', 'updateEvent',
    'deleteEvent', 'addSeats', 'bookTickets', 'myBookings', 'cancelBooking']
  return Object.fromEntries(names.map((n) => [n, vi.fn()])) as FakeApi
}

export const asha: User = { id: 2, name: 'Asha Rao', email: 'asha@example.com', role: 'USER' }
export const admin: User = { id: 1, name: 'Administrator', email: 'admin@example.com', role: 'ADMIN' }

/** Renders a page at a route with a fake API and (optionally) a signed-in user. Other routes show their path. */
export function renderPage(page: ReactElement, { api = fakeApi(), user = asha as User | null, path = '/' } = {}) {
  const auth: Auth = { user, token: user ? 'jwt' : null, signIn: vi.fn(), signOut: vi.fn() }
  const view = render(
    <ApiContext.Provider value={api as unknown as Api}>
      <AuthContext.Provider value={auth}>
        <MemoryRouter initialEntries={[path]}>
          <Routes>
            <Route path={path} element={page} />
            <Route path="*" element={<p>Now at another page</p>} />
          </Routes>
        </MemoryRouter>
      </AuthContext.Provider>
    </ApiContext.Provider>,
  )
  return { ...view, api, auth }
}
