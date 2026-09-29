import test from 'node:test'
import assert from 'node:assert/strict'
import { cropSalinityEstimate as estimate } from './salinityConversion.mjs'

test('converts sunflower threshold with percent units and retains zero', () => {
  assert.equal(estimate({ salinityThresholdRaw: '2.3' }).percent, .1472)
  assert.equal(estimate({ salinityThresholdMin: 0, salinityThresholdMax: 0 }).percent, 0)
  assert.equal(estimate({ salinityThresholdRaw: '8 dS/m' }).percent, .512)
})
test('uses numeric bounds or strict range text and marks midpoint estimates', () => {
  assert.deepEqual(estimate({ salinityThresholdRaw: '2–4' }), { ec: 3, percent: .192, isRange: true, label: '2–4' })
  assert.equal(estimate({ salinityThresholdMin: '2.3', salinityThresholdMax: '2.3', salinityThresholdRaw: '--' }).label, '2.3')
})
test('missing, qualitative, open-ended and invalid thresholds are not converted', () => {
  for (const raw of [null, '', '--', 'moderate', '>4', '-2', 'NaN', '4-2']) {
    assert.equal(estimate({ salinityThresholdRaw: raw }), null)
  }
  assert.equal(estimate(null), null)
})
