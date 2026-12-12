import type { Category } from '../api/types'

export const CATEGORIES: { value: Category; label: string; colour: string }[] = [
  { value: 'CONCERT', label: 'Concert', colour: 'var(--color-concert)' },
  { value: 'CONFERENCE', label: 'Conference', colour: 'var(--color-conference)' },
  { value: 'SPORTS', label: 'Sports', colour: 'var(--color-sports)' },
  { value: 'THEATRE', label: 'Theatre', colour: 'var(--color-theatre)' },
]

export function categoryOf(value: Category) {
  return CATEGORIES.find((c) => c.value === value) ?? CATEGORIES[0]
}
