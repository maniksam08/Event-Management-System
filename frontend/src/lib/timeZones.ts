/** The zone this browser is in, e.g. Asia/Kolkata. */
export function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone
}

/**
 * IANA region zones to offer in the event form, sorted. Some browsers' lists only contain the old name
 * Asia/Calcutta, so Asia/Kolkata is always added, as are any zones passed in (the event's current zone).
 */
export function timeZoneOptions(...alwaysInclude: string[]): string[] {
  const known = typeof Intl.supportedValuesOf === 'function' ? Intl.supportedValuesOf('timeZone') : []
  const regions = known.filter((zone) => zone.includes('/') && !zone.startsWith('Etc/'))
  return [...new Set([...regions, 'Asia/Kolkata', ...alwaysInclude])].sort()
}
