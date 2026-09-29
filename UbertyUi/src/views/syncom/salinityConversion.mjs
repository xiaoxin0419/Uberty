// FAO AquaCrop v4, §5.1: global approximation 1 dS/m = 0.64 g/L.
// https://www.fao.org/fileadmin/user_upload/faowater/docs/AquaCropV40Note.pdf
// 1% w/v = 10 g/L. This estimates dissolved salts, not measured field salinity
// or an exact NaCl-equivalent concentration. Crop thresholds are scenario defaults.
const numeric = value => {
  if (value == null || String(value).trim() === '') return null
  const n = Number(value)
  return Number.isFinite(n) && n >= 0 ? n : null
}

export function cropSalinityEstimate(crop) {
  if (!crop) return null
  let min = numeric(crop.salinityThresholdMin)
  let max = numeric(crop.salinityThresholdMax)
  if (min == null || max == null) {
    const raw = String(crop.salinityThresholdRaw ?? '').trim()
    const match = raw.match(/^(\d+(?:\.\d+)?)\s*(?:[-–—~～]\s*(\d+(?:\.\d+)?))?\s*(?:dS\/m)?$/i)
    if (match) {
      min = Number(match[1]); max = Number(match[2] ?? match[1])
    } else if (min != null && max == null) max = min
    else if (max != null && min == null) min = max
  }
  if (min == null || max == null || min > max) return null
  const ec = (min + max) / 2
  const percent = Number((ec * 0.064).toFixed(4))
  if (percent > 100) return null
  return { ec, percent, isRange: min !== max, label: min === max ? String(min) : `${min}–${max}` }
}
