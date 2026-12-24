import { usePermissionStore } from '@/store/permission'

/**
 * v-permi 按钮权限指令
 * 用法：v-permi="'system:student:add'" 或 v-permi="['a', 'b']"（任一命中即显示）
 */
export default {
  mounted(el, binding) {
    const need = Array.isArray(binding.value) ? binding.value : [binding.value]
    const permission = usePermissionStore()
    const allowed = need.some((perm) => permission.hasPerm(perm))
    if (!allowed) {
      el.parentNode?.removeChild(el)
    }
  }
}