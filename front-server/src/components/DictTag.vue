<template>
  <el-tag v-if="item" :type="item.tagType" effect="light">{{ item.label }}</el-tag>
  <span v-else>{{ value ?? '' }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  /** useDict 返回的字典项 */
  options: {
    type: Array,
    default: () => []
  },
  value: {
    type: [String, Number],
    default: ''
  }
})

const item = computed(() =>
  props.options.find((option) => String(option.value) === String(props.value))
)
</script>