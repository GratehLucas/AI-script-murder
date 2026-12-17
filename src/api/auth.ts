// src/api/auth.ts
import request from './request'

// ============================================================
// 类型定义
// ============================================================
export interface LoginParams {
  username: string
  password: string
}

export interface RegisterParams {
  username: string
  password: string
  nickname?: string
  phone?: string | null
  email?: string | null
  gender?: number
  code?: string  // ✅ 添加验证码字段
}

export interface UserInfo {
  userId: number
  username: string
  nickname: string | null
  avatar: string | null
  phone: string | null
  email: string | null
  gender: 0 | 1 | 2
  userType: 1 | 2 | 3
  status: 0 | 1
  balance: string | number
  playCount: number
  createTime: string
  role_names?: string[]
}

export interface LoginResponse extends UserInfo {
  refreshToken: string
}

// ============================================================
// 接口
// ============================================================

/** 登录 */
export const login = (data: LoginParams) => {
  return request.post<LoginResponse>('/auth/login', data)
}

/** 注册 */
export const register = (data: RegisterParams) => {
  return request.post<null>('/auth/register', data)
}

/** 发送验证码 - 后端接口路径是 /auth/code */
export const sendCode = (data: { username: string }) => {
  // 后端接收 Map<String, String>，key 是 "username"
  return request.post('/auth/code', data)
}

/** 游客登录 */
export const guestLogin = () => {
  return request.post<LoginResponse>('/auth/guest')
}

/** 退出登录 */
export const logout = () => {
  return request.post('/auth/logout')
}