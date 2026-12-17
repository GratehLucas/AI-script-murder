// src/api/user.ts
import request from './request'

export interface ApiResponse<T = any> {
  code: number
  msg: string
  data?: T
}

export interface UserInfo {
  userId: number
  username: string
  nickname: string | null
  avatar: string | null
  phone: string | null
  email: string | null
  gender: 0 | 1 | 2
  user_type: 1 | 2 | 3
  status: 0 | 1
  balance: string | number
  play_count: number
  create_time: string
  role_names?: string[]
}

/**
 *
 * GET /auth/profile
 */
export const getUserProfile = () => {
  return request.get<UserInfo>('/auth/profile')
}

/** 更新当前登录用户资料 */
export const updateUserProfile = (data: {
  nickname?: string
  phone?: string
  email?: string
  gender?: number
  avatar?: string
}) => {
  return request.put('/auth/profile', data)
}

/**
 * 上传头像
 * POST /file/image
 */
export const uploadAvatar = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', 'avatar')
  return request.post('/file/image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}