import test from 'node:test'
import assert from 'node:assert/strict'
import * as echarts from 'echarts'
import { genusPalette, metabolicHeatmapOptions, metabolicNetworkOptions } from './metabolicCharts.mjs'

const community = {
  nodes: [{ number: '9007199254740993', genus: 'Bacillus', strength: 2 }, { number: '2', genus: 'Other', strength: 2 }],
  pairs: [{ numberA: '9007199254740993', numberB: '2', mip: 2, mro: .3 }, { numberA: 'x', numberB: 'y', mip: 0, mro: .8 }],
  mipMatrix: [[null, 2], [2, null]], mroMatrix: [[null, .3], [.3, null]]
}
test('ECharts renders every heatmap series, including diagonal and annotation strips', () => {
  for (const metric of ['mip', 'mro']) {
    const chart = echarts.init(null, null, { renderer: 'svg', ssr: true, width: 550, height: 430 })
    try {
      chart.setOption(metabolicHeatmapOptions(community, metric, 7, genusPalette([community])))
      assert.match(chart.renderToSVGString(), /<svg/)
    } finally { chart.dispose() }
  }
})
test('heatmaps share taxonomy order, leave diagonals white, and use distinct scales', () => {
  const palette = genusPalette([community])
  const mip = metabolicHeatmapOptions(community, 'mip', 7, palette)
  const mro = metabolicHeatmapOptions(community, 'mro', 7, palette)
  assert.deepEqual(mip.xAxis[0].data, mro.xAxis[0].data)
  assert.deepEqual(mip.xAxis[0].data, mip.yAxis[0].data)
  assert.equal(mip.yAxis[0].inverse, true)
  assert.equal(mip.visualMap[0].max, 7); assert.equal(mro.visualMap[0].max, 1)
  assert.equal(mip.series[0].data.length, 2)
  assert.equal(mip.series[1].data.length, 2)
  assert.equal(mip.series[1].itemStyle.color, '#fff')
  assert.equal(mip.series[2].data[0].itemStyle.color, palette.Bacillus)
})
test('network uses number strings, positive MIP edges and genus colors', () => {
  const palette = genusPalette([community])
  const graph = metabolicNetworkOptions(community, palette, 7).series[0]
  assert.equal(graph.links.length, 1)
  assert.equal(graph.links[0].source, '9007199254740993')
  assert.equal(graph.data[0].itemStyle.color, palette.Bacillus)
  assert.equal(graph.data[0].value, 2)
})
test('switching community rebuilds values and membership without reusing previous matrices', () => {
  const other = { ...community, nodes: community.nodes.map(n => ({ ...n, number: 'new-' + n.number })), mipMatrix: [[null, 6], [6, null]] }
  const options = metabolicHeatmapOptions(other, 'mip', 7, genusPalette([community, other]))
  assert.equal(options.series[0].data[0][2], 6)
  assert.equal(options.xAxis[0].data[0], 'new-9007199254740993')
})

test('missing metrics have white edges and pale zero-labelled cells while known metrics remain', () => {
  const missing = { ...community,
    pairs: [{ numberA: community.nodes[0].number, numberB: '2', mip: 2, mro: 0, mipMissing: false, mroMissing: true }],
    mroMatrix: [[null, null], [null, null]] }
  const palette = genusPalette([missing])
  const network = metabolicNetworkOptions(missing, palette, 7)
  assert.equal(network.series[0].links[0].lineStyle.color, '#fff')
  assert.match(network.tooltip.formatter({ dataType: 'edge', data: network.series[0].links[0] }), /missing/)
  const mip = metabolicHeatmapOptions(missing, 'mip', 7, palette)
  const mro = metabolicHeatmapOptions(missing, 'mro', 7, palette)
  assert.equal(mip.series[0].data.length, 2)
  assert.equal(mro.series[0].data.length, 0)
  assert.equal(mro.series[4].data.length, 2)
  assert.equal(mro.series[4].label.formatter, '0*')
  const chart = echarts.init(null, null, { renderer: 'svg', ssr: true, width: 550, height: 430 })
  try {
    chart.setOption(mro)
    const svg = chart.renderToSVGString()
    assert.match(svg, /0\*/)
    assert.match(svg, /(?:#f5f5f5|rgb\(245,245,245\))/i)
  } finally { chart.dispose() }
  const allMissing = { ...missing, pairs: missing.pairs.map(p => ({ ...p, mip: 0, mipMissing: true })) }
  assert.equal(metabolicNetworkOptions(allMissing, palette, 7).series[0].links.length, 1)
})

test('replacing a scored community with an all-missing community clears old axes and values', () => {
  const empty = {
    nodes: ['696', '382', '688', '1133', '1423'].map(number => ({ number, genus: 'Other', strength: 0 })),
    pairs: [], mipMatrix: Array.from({ length: 5 }, () => Array(5).fill(null)),
    mroMatrix: Array.from({ length: 5 }, () => Array(5).fill(null))
  }
  for (let i = 0; i < 5; i++) for (let j = i + 1; j < 5; j++) empty.pairs.push({
    numberA: empty.nodes[i].number, numberB: empty.nodes[j].number,
    mip: 0, mro: 0, mipMissing: true, mroMissing: true
  })
  for (const metric of ['mip', 'mro']) {
    const chart = echarts.init(null, null, { renderer: 'svg', ssr: true, width: 550, height: 430 })
    try {
      chart.setOption(metabolicHeatmapOptions(community, metric, 7, genusPalette([community])))
      chart.setOption(metabolicHeatmapOptions(empty, metric, 7, genusPalette([empty])), { notMerge: true })
      const option = chart.getOption()
      assert.deepEqual(option.xAxis[0].data, empty.nodes.map(n => n.number))
      assert.equal(option.series[0].data.length, 0)
      assert.equal(option.series[4].data.length, 20)
      const svg = chart.renderToSVGString()
      assert.doesNotMatch(svg, /9007199254740993/)
      assert.match(svg, /1133/)
      assert.match(svg, /0\*/)
    } finally { chart.dispose() }
  }
})
