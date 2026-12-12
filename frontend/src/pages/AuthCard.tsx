import type { ReactNode } from 'react'

/** Shared frame for the sign-in and registration pages. */
export function AuthCard({ title, intro, children }: { title: string; intro: string; children: ReactNode }) {
  return (
    <main className="mx-auto flex min-h-screen max-w-md flex-col justify-center px-5 py-12">
      <p className="font-display mb-10 text-2xl font-bold">Stub</p>
      <h1 className="mb-2 text-4xl font-bold">{title}</h1>
      <p className="text-ink-soft mb-8">{intro}</p>
      <div className="bg-paper rounded-2xl p-6 sm:p-8">{children}</div>
    </main>
  )
}
