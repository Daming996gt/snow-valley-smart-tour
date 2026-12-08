import request from '@/utils/request'

/**
 * 管理员登录。成功返回 { adminId, username, role, token, tokenType, expiresIn }。
 * 登录接口自身的 401 表示账号或密码错误，不触发全局登录失效跳转。
 */
export function login(payload) {
  return request.post('/admin/login', payload)
}
