import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/client'
import { useApi, useAuth } from '../auth/AuthContext'
import { TextField } from '../components/Field'
import { AuthCard } from './AuthCard'

export function RegisterPage() {
  const api = useApi()
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState<ApiError | null>(null)
  const [busy, setBusy] = useState(false)
  const update = (field: keyof typeof form) => (e: { target: { value: string } }) => setForm({ ...form, [field]: e.target.value })

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      signIn(await api.register(form.name, form.email, form.password))
      navigate('/', { replace: true })
    } catch (err) {
      setError(err instanceof ApiError ? err : new ApiError(0, 'Registration failed. Please try again.'))
      setBusy(false)
    }
  }

  const fieldError = (name: string) => error?.fieldErrors[name]
  const hasFieldErrors = error && Object.keys(error.fieldErrors).length > 0

  return (
    <AuthCard title="Create an account" intro="It takes a minute. You can book straight after.">
      <form onSubmit={submit} noValidate className="flex flex-col gap-4">
        <TextField label="Name" autoComplete="name" value={form.name} onChange={update('name')} error={fieldError('name')} />
        <TextField label="Email" type="email" autoComplete="email" value={form.email} onChange={update('email')} error={fieldError('email')} />
        <TextField label="Password" type="password" autoComplete="new-password" value={form.password} onChange={update('password')}
                   error={fieldError('password')} placeholder="At least 8 characters" />
        {error && !hasFieldErrors && <p role="alert" className="text-danger">{error.message}</p>}
        <button type="submit" disabled={busy} className="bg-ink mt-2 rounded-lg py-3 font-semibold text-white disabled:opacity-50">
          {busy ? 'Creating account…' : 'Create account'}
        </button>
      </form>
      <p className="text-ink-soft mt-6 text-center">
        Already have an account? <Link to="/login" className="text-ink font-semibold underline underline-offset-4">Sign in</Link>
      </p>
    </AuthCard>
  )
}
