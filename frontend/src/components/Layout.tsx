import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

const link = ({ isActive }: { isActive: boolean }) =>
  `rounded-lg px-2.5 py-2 font-semibold sm:px-3 ${isActive ? 'bg-paper text-ink' : 'text-ink-soft hover:text-ink'}`

export function Layout() {
  const { user, signOut } = useAuth()

  return (
    <div className="min-h-screen">
      <header className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-3 gap-y-2 px-5 py-5 sm:gap-x-6">
        <NavLink to="/" className="font-display text-2xl font-bold">Stub</NavLink>
        <nav aria-label="Main" className="order-last flex w-full flex-wrap gap-1 sm:order-none sm:w-auto">
          <NavLink to="/" end className={link}>Events</NavLink>
          <NavLink to="/bookings" className={link}>My bookings</NavLink>
          {user?.role === 'ADMIN' && <NavLink to="/admin" className={link}>Manage events</NavLink>}
        </nav>
        <div className="ml-auto flex items-center gap-3">
          <span className="text-ink-soft hidden sm:inline">{user?.name}</span>
          <button type="button" onClick={signOut} className="border-line rounded-lg border px-3 py-1.5 font-semibold">Sign out</button>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-5 pb-16">
        <Outlet />
      </main>
    </div>
  )
}
