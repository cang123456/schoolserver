<template>
  <div ref="chartRef" class="chart-box" :style="{ height: heightStyle }"></div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, shallowRef, watch, nextTick } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import {
  GridComponent,
  LegendComponent,
  TitleComponent,
  TooltipComponent,
  MarkLineComponent,
  GraphicComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

echarts.use([
  BarChart,
  LineChart,
  PieChart,
  GridComponent,
  LegendComponent,
  TitleComponent,
  TooltipComponent,
  MarkLineComponent,
  GraphicComponent,
  CanvasRenderer
])

const props = defineProps({
  option: {
    type: Object,
    default: () => ({})
  },
  height: {
    type: [String, Number],
    default: 300
  }
})

const DEFAULT_COLORS = ['#3AAC6E', '#3981ED', '#F5A93C', '#E4584F', '#8B9AAB']

const chartRef = ref(null)
const chart = shallowRef(null)
let observer = null

const heightStyle = computed(() =>
  typeof props.height === 'number' ? `${props.height}px` : props.height
)

const render = () => {
  if (!chart.value) return
  const option = { color: DEFAULT_COLORS, ...props.option }
  chart.value.setOption(option, true)
}

onMounted(async () => {
  await nextTick()
  chart.value = echarts.init(chartRef.value)
  render()
  if (typeof ResizeObserver !== 'undefined') {
    observer = new ResizeObserver(() => chart.value && chart.value.resize())
    observer.observe(chartRef.value)
  } else {
    window.addEventListener('resize', handleResize)
  }
})

const handleResize = () => chart.value && chart.value.resize()

watch(
  () => props.option,
  () => render(),
  { deep: true }
)

onBeforeUnmount(() => {
  if (observer) {
    observer.disconnect()
    observer = null
  } else {
    window.removeEventListener('resize', handleResize)
  }
  if (chart.value) {
    chart.value.dispose()
    chart.value = null
  }
})
</script>

<style scoped>
.chart-box {
  width: 100%;
}
</style>