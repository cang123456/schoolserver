<script setup>
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, default: 'home' },
  size: { type: [String, Number], default: 40 },
  color: { type: String, default: '#8A94A6' },
  stroke: { type: [String, Number], default: 1.8 }
})

const ICONS = {
  home: '<path d="M3.5 10.6 12 3.8l8.5 6.8"/><path d="M5.8 9.6V20.2h12.4V9.6"/><path d="M9.7 20.2v-5.3h4.6v5.3"/>',
  stats:
    '<path d="M4.4 20.2v-6.4"/><path d="M10 20.2V7.6"/><path d="M15.6 20.2v-4"/><path d="M3 20.2h18"/>',
  bell:
    '<path d="M6.5 10.2a5.5 5.5 0 0 1 11 0c0 4 1.5 5.6 1.5 5.6H5s1.5-1.6 1.5-5.6Z"/><path d="M10 18.8a2.2 2.2 0 0 0 4 0"/>',
  user:
    '<circle cx="12" cy="8.4" r="3.6"/><path d="M4.8 20c1.2-3.4 3.9-5.2 7.2-5.2s6 1.8 7.2 5.2"/>',
  'chevron-left': '<path d="M14.5 5.5 8 12l6.5 6.5"/>',
  'chevron-right': '<path d="M9.5 5.5 16 12l-6.5 6.5"/>',
  'chevron-down': '<path d="M5.5 9.5 12 16l6.5-6.5"/>',
  eye:
    '<path d="M2.6 12S6.2 5.8 12 5.8 21.4 12 21.4 12 17.8 18.2 12 18.2 2.6 12 2.6 12Z"/><circle cx="12" cy="12" r="2.9"/>',
  filter: '<path d="M3.6 5.4h16.8l-6.6 7.6v5.4l-3.6 1.8v-7.2L3.6 5.4Z"/>',
  search: '<circle cx="11" cy="11" r="6.4"/><path d="M15.8 15.8 20.5 20.5"/>',
  calendar:
    '<rect x="3.6" y="5.4" width="16.8" height="15" rx="3"/><path d="M8 3.6v3.4M16 3.6v3.4M3.6 10.4h16.8"/>',
  clock: '<circle cx="12" cy="12" r="8.4"/><path d="M12 7.6V12l3 1.9"/>',
  location:
    '<path d="M12 21s6.6-5.6 6.6-10.2A6.6 6.6 0 0 0 5.4 10.8C5.4 15.4 12 21 12 21Z"/><circle cx="12" cy="10.6" r="2.6"/>',
  scan:
    '<path d="M4 8.6V6a2 2 0 0 1 2-2h2.6M15.4 4H18a2 2 0 0 1 2 2v2.6M20 15.4V18a2 2 0 0 1-2 2h-2.6M8.6 20H6a2 2 0 0 1-2-2v-2.6"/><path d="M4 12h16"/>',
  face:
    '<rect x="4" y="4" width="16" height="16" rx="5"/><path d="M9 10v1.2M15 10v1.2"/><path d="M9 14.6c.9.9 1.8 1.3 3 1.3s2.1-.4 3-1.3"/>',
  check: '<path d="M5 12.6 9.6 17 19 6.8"/>',
  'check-circle':
    '<circle cx="12" cy="12" r="8.4"/><path d="M8.4 12.2 11 14.8l4.8-5"/>',
  list:
    '<rect x="5" y="3.8" width="14" height="16.4" rx="3"/><path d="M8.6 8.6h6.8M8.6 12h6.8M8.6 15.4h4"/>',
  alert:
    '<path d="M12 4.4 21 19.6H3L12 4.4Z"/><path d="M12 10v4.2"/><path d="M12 17.2h.01"/>',
  book:
    '<path d="M19.4 3.6H8.2A3.6 3.6 0 0 0 4.6 7.2v13.2h11.2a3.6 3.6 0 0 1 3.6 0V3.6Z"/><path d="M8.6 8.4h6.4M8.6 12h6.4"/>',
  settings:
    '<circle cx="12" cy="12" r="3.1"/><path d="M12 2.8v2.4M12 18.8v2.4M4.6 12H2.2M21.8 12h-2.4M6.4 6.4 4.7 4.7M19.3 19.3l-1.7-1.7M17.6 6.4l1.7-1.7M4.7 19.3l1.7-1.7"/>',
  wifi:
    '<path d="M3.4 9.4a13 13 0 0 1 17.2 0"/><path d="M6.8 13a8.2 8.2 0 0 1 10.4 0"/><path d="M10.2 16.6a3.4 3.4 0 0 1 3.6 0"/><path d="M12 20h.01"/>',
  message:
    '<path d="M4.2 6.6A2.6 2.6 0 0 1 6.8 4h10.4a2.6 2.6 0 0 1 2.6 2.6v7.6a2.6 2.6 0 0 1-2.6 2.6H10l-5.8 3.4V6.6Z"/>',
  award:
    '<circle cx="12" cy="9.2" r="5.6"/><path d="M8.6 13.8 7.2 21l4.8-2.6L16.8 21l-1.4-7.2"/>',
  export:
    '<path d="M12 15.6V3.8"/><path d="M7.6 8.2 12 3.8l4.4 4.4"/><path d="M4.6 15.4v3a2 2 0 0 0 2 2h10.8a2 2 0 0 0 2-2v-3"/>',
  question:
    '<circle cx="12" cy="12" r="8.4"/><path d="M9.6 9.6a2.5 2.5 0 1 1 3.6 2.2c-.7.4-1.2 1-1.2 1.8v.4"/><path d="M12 17.2h.01"/>',
  mic:
    '<rect x="9" y="3.4" width="6" height="10.4" rx="3"/><path d="M5.8 11.4a6.2 6.2 0 0 0 12.4 0"/><path d="M12 17.6v3"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  close: '<path d="M6.4 6.4 17.6 17.6M17.6 6.4 6.4 17.6"/>',
  temp:
    '<path d="M10.4 13.6V5.4a1.6 1.6 0 0 1 3.2 0v8.2a3.6 3.6 0 1 1-3.2 0Z"/>',
  school:
    '<path d="M3.6 20.4V9.8L12 5.2l8.4 4.6v10.6"/><path d="M3.6 20.4h16.8"/><path d="M9.6 20.4v-6h4.8v6"/>',
  users:
    '<circle cx="9" cy="8.6" r="3.2"/><path d="M3 19.4c1-2.9 3.2-4.4 6-4.4s5 1.5 6 4.4"/><path d="M16.2 6.2a3 3 0 0 1 0 5.6"/><path d="M17.4 15.4c1.6.6 2.7 1.9 3.3 3.8"/>',
  doc:
    '<path d="M13.6 3.6H7.2a2.6 2.6 0 0 0-2.6 2.6v11.6a2.6 2.6 0 0 0 2.6 2.6h9.6a2.6 2.6 0 0 0 2.6-2.6V9.4l-5.8-5.8Z"/><path d="M13.4 3.8v5.4h5.6"/><path d="M8.6 13.2h6.8M8.6 16.6h4.6"/>',
  trend: '<path d="M3.6 16.8 9 11.4l3.6 3 7.2-7.2"/><path d="M15.4 7.2h4.4v4.4"/>',
  'arrow-up': '<path d="M12 19.4V4.8M6.4 10.4 12 4.8l5.6 5.6"/>',
  sun:
    '<circle cx="12" cy="12" r="4"/><path d="M12 2.9v2.2M12 18.9v2.2M2.9 12h2.2M18.9 12h2.2M5.6 5.6l1.6 1.6M16.8 16.8l1.6 1.6M18.4 5.6l-1.6 1.6M7.2 16.8l-1.6 1.6"/>',
  edit:
    '<path d="M4.4 19.6l.9-4 10-10 3.1 3.1-10 10-4 .9Z"/><path d="M14.2 6.6l3.1 3.1"/>',
  star:
    '<path d="m12 3.8 2.6 5.4 5.9.8-4.3 4.2 1 5.9-5.2-2.8-5.2 2.8 1-5.9L3.5 10l5.9-.8L12 3.8Z"/>',
  camera:
    '<path d="M4 8.6h3l1.4-2.2h7.2L17 8.6h3v10.8H4V8.6Z"/><circle cx="12" cy="13.8" r="3.2"/>',
  grid:
    '<rect x="4" y="4" width="7" height="7" rx="2"/><rect x="13" y="4" width="7" height="7" rx="2"/><rect x="4" y="13" width="7" height="7" rx="2"/><rect x="13" y="13" width="7" height="7" rx="2"/>',
  seat:
    '<path d="M6.4 10.6V5.4a2 2 0 0 1 2-2h7.2a2 2 0 0 1 2 2v5.2"/><path d="M4.6 10.6h14.8v5.2H4.6z"/><path d="M7.4 15.8v3.6M16.6 15.8v3.6"/>'
}

const styleObj = computed(() => {
  const s = /^\d+(\.\d+)?$/.test(String(props.size)) ? `${props.size}rpx` : props.size
  return { width: s, height: s }
})

const src = computed(() => {
  const body = ICONS[props.name] || ICONS.question
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="${props.color}" stroke-width="${props.stroke}" stroke-linecap="round" stroke-linejoin="round">${body}</svg>`
  return `data:image/svg+xml,${encodeURIComponent(svg)}`
})
</script>

<template>
  <image class="app-icon" :src="src" :style="styleObj" mode="aspectFit" />
</template>

<style lang="scss" scoped>
.app-icon {
  display: block;
  flex-shrink: 0;
}
</style>