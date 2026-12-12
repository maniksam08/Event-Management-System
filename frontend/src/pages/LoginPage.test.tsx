import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { ApiError } from '../api/client'
import { asha, fakeApi, renderPage } from '../test/renderPage'
import { LoginPage } from './LoginPage'

describe('LoginPage', () => {
  it('signs the user in and moves on to the events', async () => {
    const api = fakeApi()
    const session = { token: 't', expiresAt: '2030-01-01T00:00:00Z', user: asha }
    api.login.mockResolvedValue(session)
    const { auth } = renderPage(<LoginPage />, { api, user: null, path: '/login' })

    await userEvent.type(screen.getByLabelText('Email'), 'asha@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 's3cret-pass')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(api.login).toHaveBeenCalledWith('asha@example.com', 's3cret-pass')
    expect(auth.signIn).toHaveBeenCalledWith(session)
    expect(await screen.findByText('Now at another page')).toBeInTheDocument()
  })

  it('shows why signing in failed', async () => {
    const api = fakeApi()
    api.login.mockRejectedValue(new ApiError(401, 'Invalid email or password'))
    renderPage(<LoginPage />, { api, user: null, path: '/login' })

    await userEvent.type(screen.getByLabelText('Email'), 'asha@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-pass')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password')
  })
})
