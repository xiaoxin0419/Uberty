const colors = ['#3d83a6', '#4b9f76', '#dda137', '#c35a38', '#8271a5', '#527c6b', '#c379a4', '#667ba3']
export const genusName = node => node.genus || 'Unknown genus'
// 阶段3展示：本次Top20共用属颜色，切换组合不改变同属颜色；本文件不参与排名。
export function genusPalette(communities) {
  const genera = [...new Set(communities.flatMap(c => c.nodes.map(genusName)))].sort()
  return Object.fromEntries(genera.map((g, i) => [g, colors[i % colors.length]]))
}
const fmt = value => Number(value).toFixed(3)
const scoreLabel = (value, missing) => missing ? "0 (missing, counted as zero)" : fmt(value)

// 子流程A：有值且MIP>0画合作边；任一指标缺失画白色占位边，提示仍区分两项缺失。
export function metabolicNetworkOptions(community, palette, mipMax) {
  return {
    tooltip: { renderMode: 'richText', formatter: p => p.dataType === 'edge'
      ? `${p.data.source} – ${p.data.target}\nMIP: ${scoreLabel(p.data.mip, p.data.mipMissing)}\nMRO: ${scoreLabel(p.data.mro, p.data.mroMissing)}`
      : `${p.data.name}\n${p.data.scientificName || ''}\n${p.data.genus}\nNode strength: ${fmt(p.data.value)}` },
    series: [{ type: 'graph', layout: 'circular', roam: false,
      label: { show: true, position: 'bottom' },
      data: community.nodes.map(n => ({
        id: n.number, name: n.number, scientificName: n.scientificName, genus: genusName(n), value: n.strength,
        symbolSize: 25 + 35 * Math.sqrt(n.strength / Math.max(1, 4 * mipMax)),
        itemStyle: { color: palette[genusName(n)] }
      })),
      links: community.pairs.filter(p => p.mip > 0 || p.mipMissing || p.mroMissing).map(p => ({
        source: p.numberA, target: p.numberB, mip: p.mip, mro: p.mro, mipMissing: p.mipMissing, mroMissing: p.mroMissing,
        lineStyle: { color: p.mipMissing || p.mroMissing ? '#fff' : '#558c83', width: p.mipMissing || p.mroMissing ? 2 : 1 + 5 * p.mip / Math.max(1, mipMax), opacity: 1, shadowBlur: 2, shadowColor: '#aab8b5' }
      }))
    }]
  }
}

// 子流程B：沿用后端属/编号顺序；正常值、对角线、属色条、缺失格分别渲染。
// 非对角null显示浅色0*，不混同实测0；MIP共用上限，MRO固定0到1。
export function metabolicHeatmapOptions(community, metric, mipMax, palette) {
  const matrix = metric === 'mip' ? community.mipMatrix : community.mroMatrix
  const labels = community.nodes.map(n => n.number)
  const data = [], diagonal = [], missing = []
  for (let row = 0; row < labels.length; row++) for (let col = 0; col < labels.length; col++) {
    if (row === col) diagonal.push([col, row, 0])
    else if (matrix[row][col] == null) missing.push([col, row, 0])
    else data.push([col, row, matrix[row][col]])
  }
  const strip = community.nodes.map((node, i) => ({
    value: [i, 0, i], itemStyle: { color: palette[genusName(node)] }
  }))
  return {
    title: { text: metric === 'mip' ? 'MIP · Cooperation potential' : 'MRO · Resource overlap',
      left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { renderMode: 'richText', formatter: p => {
      if (p.seriesIndex === 1) return `${labels[p.value[0]]}: self (not scored)`
      if (p.seriesIndex === 4) return `${labels[p.value[0]]} ? ${labels[p.value[1]]}\n${metric.toUpperCase()}: missing, counted as zero`
      if (p.seriesIndex > 1) {
        const index = p.seriesIndex === 2 ? p.value[0] : p.value[1]
        return `${labels[index]}: ${genusName(community.nodes[index])}`
      }
      return `${labels[p.value[0]]} – ${labels[p.value[1]]}\n${metric.toUpperCase()}: ${fmt(p.value[2])}`
    } },
    grid: [{ left: 80, right: 20, top: 85, bottom: 85 },
      { left: 80, right: 20, top: 62, height: 14 },
      { left: 56, width: 14, top: 85, bottom: 85 }],
    xAxis: [{ type: 'category', data: labels, gridIndex: 0, axisLabel: { interval: 0 }, splitArea: { show: true } },
      { type: 'category', data: labels, gridIndex: 1, show: false },
      { type: 'category', data: ['genus'], gridIndex: 2, show: false }],
    yAxis: [{ type: 'category', data: labels, gridIndex: 0, inverse: true, axisLabel: { interval: 0, margin: 28 }, splitArea: { show: true } },
      { type: 'category', data: ['genus'], gridIndex: 1, show: false },
      { type: 'category', data: labels, gridIndex: 2, inverse: true, show: false }],
    visualMap: [{ min: 0, max: metric === 'mip' ? mipMax : 1, seriesIndex: 0, dimension: 2,
      orient: 'horizontal', left: 'center', bottom: 8, calculable: false,
      text: [fmt(metric === 'mip' ? mipMax : 1), '0'],
      inRange: { color: metric === 'mip' ? ['#f7fbff', '#a8d0e5', '#3385bf', '#08306b'] : ['#ffffcc', '#ffcf65', '#fd7834', '#bd0026'] } },
      { show: false, min: 0, max: 1, seriesIndex: 1, dimension: 2, inRange: { color: ['#fff', '#fff'] } },
      { type: 'piecewise', show: false, seriesIndex: [2, 3], dimension: 2,
        pieces: community.nodes.map((node, i) => ({ value: i, color: palette[genusName(node)] })) },
      { show: false, min: 0, max: 1, seriesIndex: 4, dimension: 2, inRange: { color: ['#f5f5f5', '#f5f5f5'] } }],
    series: [
      { type: 'heatmap', data, label: { show: true, formatter: p => Number(p.value[2]).toFixed(2) },
        itemStyle: { borderWidth: 1, borderColor: '#ddd' } },
      { type: 'heatmap', data: diagonal, itemStyle: { color: '#fff', borderWidth: 1, borderColor: '#ddd' },
        label: { show: true, formatter: '—', color: '#aaa' } },
      { type: 'heatmap', xAxisIndex: 1, yAxisIndex: 1, data: strip },
      { type: 'heatmap', xAxisIndex: 2, yAxisIndex: 2,
        data: strip.map(s => ({ ...s, value: [0, s.value[0], s.value[2]] })) },
      { type: 'heatmap', data: missing, itemStyle: { borderWidth: 1, borderColor: '#ddd' },
        label: { show: true, formatter: '0*', color: '#999' } }
    ]
  }
}
