import { ref } from 'vue'
import { getDictData } from '@/api/system'

/** 字典缓存：同一类型只请求一次 */
const cache = new Map()

const toOptions = (list) =>
  (list || []).map((item) => ({
    label: item.dictLabel,
    value: item.dictValue,
    tagType: item.tagType || 'info'
  }))

/**
 * 字典组合式函数：返回字典项与取值方法
 * 用法：const { options, label, tagType } = useDict('leave_status')
 */
export function useDict(type) {
  const options = ref(cache.get(type) || [])

  if (!cache.has(type)) {
    cache.set(type, [])
    getDictData(type)
      .then((list) => {
        const items = toOptions(list)
        cache.set(type, items)
        options.value = items
      })
      .catch(() => {
        // 字典接口异常时保持空列表，页面回退显示原始值
      })
  }

  const find = (value) => options.value.find((item) => String(item.value) === String(value))

  return {
    options,
    label: (value) => find(value)?.label ?? value,
    tagType: (value) => find(value)?.tagType || 'info'
  }
}