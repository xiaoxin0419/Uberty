export const hasDetailValue = value => value != null &&
  (typeof value !== 'string' || (value.trim() !== '' && !['-', '—', '–'].includes(value.trim())))
