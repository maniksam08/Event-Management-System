import { useState, type FormEvent } from 'react'
import type { SearchFilters } from '../api/client'
import type { Category } from '../api/types'
import { CATEGORIES } from '../lib/categories'
import { SelectField, TextField } from './Field'

interface FormState {
  name: string
  venue: string
  category: '' | Category
  fromDate: string
  toDate: string
  minPrice: string
  maxPrice: string
}

const EMPTY: FormState = { name: '', venue: '', category: '', fromDate: '', toDate: '', minPrice: '', maxPrice: '' }

/** Dates are picked as local days; the range covers the whole of both days in the viewer's time zone. */
function toFilters(form: FormState): SearchFilters {
  return {
    name: form.name,
    venue: form.venue,
    category: form.category || undefined,
    from: form.fromDate ? new Date(`${form.fromDate}T00:00:00`).toISOString() : undefined,
    to: form.toDate ? new Date(`${form.toDate}T23:59:59.999`).toISOString() : undefined,
    minPrice: form.minPrice,
    maxPrice: form.maxPrice,
  }
}

export function hasAnyFilter(filters: SearchFilters): boolean {
  return Object.values(filters).some((v) => v !== undefined && String(v).trim() !== '')
}

export function SearchForm({ onSearch }: { onSearch: (filters: SearchFilters) => void }) {
  const [form, setForm] = useState<FormState>(EMPTY)
  const [showAll, setShowAll] = useState(false) // small screens show only the name search until asked
  const set = (field: keyof FormState) => (e: { target: { value: string } }) => setForm({ ...form, [field]: e.target.value })

  function submit(e: FormEvent) {
    e.preventDefault()
    onSearch(toFilters(form))
  }

  function clear() {
    setForm(EMPTY)
    onSearch({})
  }

  return (
    <form onSubmit={submit} role="search" className="bg-paper mb-8 grid gap-4 rounded-2xl p-5 sm:grid-cols-2 lg:grid-cols-4">
      <TextField label="Event name" value={form.name} onChange={set('name')} placeholder="e.g. summit" />
      <div className={`${showAll ? 'contents' : 'hidden'} lg:contents`}>
      <TextField label="Venue" value={form.venue} onChange={set('venue')} placeholder="e.g. stadium" />
      <SelectField label="Category" value={form.category} onChange={set('category')}>
        <option value="">Any category</option>
        {CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
      </SelectField>
      <div className="grid grid-cols-2 gap-3">
        <TextField label="Min price (₹)" type="number" min={0} inputMode="decimal" value={form.minPrice} onChange={set('minPrice')} />
        <TextField label="Max price (₹)" type="number" min={0} inputMode="decimal" value={form.maxPrice} onChange={set('maxPrice')} />
      </div>
      <TextField label="From" type="date" value={form.fromDate} onChange={set('fromDate')} />
      <TextField label="To" type="date" value={form.toDate} onChange={set('toDate')} />
      </div>
      <div className="flex flex-wrap items-end gap-3 sm:col-span-2">
        <button type="submit" className="bg-ink rounded-lg px-6 py-2.5 font-semibold text-white">Search</button>
        <button type="button" onClick={clear} className="text-ink-soft px-2 py-2.5 font-semibold underline-offset-4 hover:underline">
          Clear filters
        </button>
        <button type="button" onClick={() => setShowAll(!showAll)} aria-expanded={showAll}
                className="text-ink-soft ml-auto px-2 py-2.5 font-semibold lg:hidden">
          {showAll ? 'Fewer filters' : 'More filters'}
        </button>
      </div>
    </form>
  )
}
