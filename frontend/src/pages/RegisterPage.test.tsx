import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { ApiError } from '../api/client'
import { asha, fakeApi, renderPage } from '../test/renderPage'
import { RegisterPage } from './RegisterPage'

describe('RegisterPage', () => {
  it('creates the account and signs the user straight in', async () => {
    const api = fakeApi()
    const session = { token: 't', expiresAt: '2030-01-01T00:00:00Z', user: asha }
    api.register.mockResolvedValue(session)
    const { auth } = renderPage(<RegisterPage />, { api, user: null, path: '/register' })

    await userEvent.type(screen.getByLabelText('Name'), 'Asha Rao')
    await userEvent.type(screen.getByLabelText('Email'), 'asha@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 's3cret-pass')
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

    expect(api.register).toHaveBeenCalledWith('Asha Rao', 'asha@example.com', 's3cret-pass')
    expect(auth.signIn).toHaveBeenCalledWith(session)
  })

  it('shows the reason next to each field the server rejected', async () => {
    const api = fakeApi()
    api.register.mockRejectedValue(new ApiError(400, 'Some fields are invalid', { password: 'size must be between 8 and 72' }))
    renderPage(<RegisterPage />, { api, user: null, path: '/register' })

    await userEvent.type(screen.getByLabelText('Name'), 'Asha')
    await userEvent.type(screen.getByLabelText('Email'), 'asha@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'short')
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

    expect(await screen.findByText('size must be between 8 and 72')).toBeInTheDocument()
    expect(screen.getByLabelText('Password')).toHaveAttribute('aria-invalid', 'true')
  })
})
