import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/client'
import { useApi, useAuth } from '../auth/AuthContext'
import { TextField } from '../components/Field'
import { AuthCard } from './AuthCard'

export function LoginPage() {
  const api = useApi()
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/'
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      signIn(await api.login(email, password))
      navigate(from, { replace: true })
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Signing in failed. Please try again.')
      setBusy(false)
    }
  }

  return (
    <AuthCard title="Sign in" intro="Book tickets and keep track of them in one place.">
      <form onSubmit={submit} className="flex flex-col gap-4">
        <TextField label="Email" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        <TextField label="Password" type="password" autoComplete="current-password" required value={password} onChange={(e) => setPassword(e.target.value)} />
        {error && <p role="alert" className="text-danger">{error}</p>}
        <button type="submit" disabled={busy} className="bg-ink mt-2 rounded-lg py-3 font-semibold text-white disabled:opacity-50">
          {busy ? 'Signing in…' : 'Sign in'}
        </button>
      </form>
      <p className="text-ink-soft mt-6 text-center">
        New here? <Link to="/register" className="text-ink font-semibold underline underline-offset-4">Create an account</Link>
      </p>
    </AuthCard>
  )
}
