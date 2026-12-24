<script setup>
import { computed } from 'vue'

const props = defineProps({
  series: { type: Array, default: () => [] },
  categories: { type: Array, default: () => [] },
  width: { type: Number, default: 686 },
  height: { type: Number, default: 300 },
  min: { type: Number, default: null },
  max: { type: Number, default: null },
  area: { type: Boolean, default: true },
  smooth: { type: Boolean, default: true },
  showY: { type: Boolean, default: true },
  decimals: { type: Number, default: 0 },
  dualDecimals: { type: Number, default: 1 }
})

function rangeOf(arr) {
  let mn = Math.min.apply(null, arr)
  let mx = Math.max.apply(null, arr)
  let r = mx - mn
  if (r === 0) r = mx === 0 ? 1 : Math.abs(mx) * 0.5
  return { mn: Math.max(0, mn - r * 0.35), mx: mx + r * 0.16 }
}

function fmt(v, d) {
  if (d > 0) return Number(v).toFixed(d)
  return String(Math.round(v))
}

const chartSrc = computed(() => {
  const list = (props.series || []).filter((s) => s && s.data && s.data.length)
  if (!list.length) return ''

  const W = props.width
  const H = props.height
  const hasDual = list.some((s) => s.dual)
  const padL = 56
  const padR = hasDual ? 54 : 20
  const leftSeries = list.filter((s) => !s.dual)
  const dualSeries = list.filter((s) => s.dual)
  const innerW = W - padL - padR
  const innerH = H - 24 - 34
  const cats = props.categories || []
  const n = Math.max.apply(null, list.map((s) => s.data.length))

  const leftAll = leftSeries.reduce((a, s) => a.concat(s.data), [])
  const leftRange = rangeOf(leftAll.length ? leftAll : list[0].data)
  const leftMn = props.min !== null ? props.min : leftRange.mn
  const leftMx = props.max !== null ? props.max : leftRange.mx

  const dualAll = dualSeries.reduce((a, s) => a.concat(s.data), [])
  const rightRange = rangeOf(dualAll.length ? dualAll : [0, 1])

  const px = (i) => padL + (innerW * i) / Math.max(1, n - 1)
  const pyLeft = (v) => 24 + innerH * (1 - (v - leftMn) / (leftMx - leftMn || 1))
  const pyRight = (v) =>
    24 + innerH * (1 - (v - rightRange.mn) / (rightRange.mx - rightRange.mn || 1))

  let svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" preserveAspectRatio="none">`

  const ticks = 5
  for (let i = 0; i < ticks; i++) {
    const ratio = i / (ticks - 1)
    const y = (24 + innerH * (1 - ratio)).toFixed(1)
    svg += `<line x1="${padL}" y1="${y}" x2="${W - padR}" y2="${y}" stroke="#EFF3F0" stroke-width="1" stroke-dasharray="4 6"/>`
    if (props.showY) {
      const lv = leftMn + (leftMx - leftMn) * ratio
      svg += `<text x="${padL - 10}" y="${Number(y) + 6}" font-size="17" fill="#B4BCC8" text-anchor="end">${fmt(lv, props.decimals)}</text>`
      if (hasDual) {
        const rv = rightRange.mn + (rightRange.mx - rightRange.mn) * ratio
        svg += `<text x="${W - padR + 10}" y="${Number(y) + 6}" font-size="17" fill="${dualSeries[0].color || '#3981ED'}" text-anchor="start">${fmt(rv, props.dualDecimals)}</text>`
      }
    }
  }

  const step = n > 7 ? 2 : 1
  for (let i = 0; i < n; i += step) {
    if (!cats[i]) continue
    svg += `<text x="${px(i).toFixed(1)}" y="${H - 8}" font-size="17" fill="#B4BCC8" text-anchor="middle">${cats[i]}</text>`
  }

  list.forEach((s, si) => {
    const py = s.dual ? pyRight : pyLeft
    const pts = s.data.map((v, i) => [px(i), py(v)])
    let d = `M${pts[0][0].toFixed(1)},${pts[0][1].toFixed(1)}`
    for (let i = 0; i < pts.length - 1; i++) {
      const p0 = pts[i - 1] || pts[i]
      const p1 = pts[i]
      const p2 = pts[i + 1]
      const p3 = pts[i + 2] || pts[i + 1]
      if (props.smooth) {
        const c1x = p1[0] + (p2[0] - p0[0]) / 6
        const c1y = p1[1] + (p2[1] - p0[1]) / 6
        const c2x = p2[0] - (p3[0] - p1[0]) / 6
        const c2y = p2[1] - (p3[1] - p1[1]) / 6
        d += ` C${c1x.toFixed(1)},${c1y.toFixed(1)} ${c2x.toFixed(1)},${c2y.toFixed(1)} ${p2[0].toFixed(1)},${p2[1].toFixed(1)}`
      } else {
        d += ` L${p2[0].toFixed(1)},${p2[1].toFixed(1)}`
      }
    }

    const color = s.color || '#3AAC6E'
    if (props.area) {
      const base = (24 + innerH).toFixed(1)
      const gid = `g${si}`
      svg += `<defs><linearGradient id="${gid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="${color}" stop-opacity="0.3"/><stop offset="100%" stop-color="${color}" stop-opacity="0.02"/></linearGradient></defs>`
      svg += `<path d="${d} L${pts[pts.length - 1][0].toFixed(1)},${base} L${pts[0][0].toFixed(1)},${base} Z" fill="url(#${gid})"/>`
    }
    svg += `<path d="${d}" fill="none" stroke="${color}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>`

    if (s.data.length <= 12) {
      pts.forEach((p) => {
        svg += `<circle cx="${p[0].toFixed(1)}" cy="${p[1].toFixed(1)}" r="2.8" fill="#FFFFFF" stroke="${color}" stroke-width="1.8"/>`
      })
    }
  })

  svg += '</svg>'
  return `data:image/svg+xml,${encodeURIComponent(svg)}`
})
</script>

<template>
  <view class="line-chart" :style="{ height: height + 'rpx' }">
    <image v-if="chartSrc" class="line-chart__img" :src="chartSrc" mode="scaleToFill" />
    <view v-else class="line-chart__empty">暂无数据</view>
  </view>
</template>

<style lang="scss" scoped>
.line-chart {
  position: relative;
  width: 100%;
}

.line-chart__img {
  width: 100%;
  height: 100%;
  display: block;
}

.line-chart__empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26rpx;
  color: $c-text-placeholder;
}
</style>