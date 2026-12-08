import { useAuthStore } from '@/stores/auth'

/**
 * 按钮级权限：菜单与按钮只做展示控制，后端仍独立鉴权。
 * 用法：v-permission="'ADMIN_MANAGE'"。
 */
function apply(el, binding) {
  const auth = useAuthStore()
  if (!auth.hasRole(binding.value)) {
    el.style.display = 'none'
  } else {
    el.style.display = ''
  }
}

export const permissionDirective = {
  mounted(el, binding) {
    apply(el, binding)
  },
  updated(el, binding) {
    apply(el, binding)
  }
}

export default permissionDirective
