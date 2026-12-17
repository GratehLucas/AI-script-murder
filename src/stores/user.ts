import { defineStore } from 'pinia'
import { ref } from 'vue'
import wsService from '@/services/websocket'
import { logout as logoutApi } from '@/api/auth'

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

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('token') || '')

  // ✅ 从 localStorage 读取 userInfo
  const storedUserInfo = localStorage.getItem('userInfo')
  const userInfo = ref<any>(storedUserInfo ? JSON.parse(storedUserInfo) : null)

  // ✅ 新增：设置用户信息（登录/注册后调用）
  const setUserInfo = (info: any) => {
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
  }

  const login = async (phone: string, password: string) => {
    return new Promise((resolve, reject) => {
      setTimeout(() => {
        if (phone.length === 11 && password.length >= 6) {
          const mockToken = 'mock_token_' + Date.now()
          token.value = mockToken
          localStorage.setItem('token', mockToken)
          userInfo.value = {
            nickname: '玩家' + phone.slice(-4),
            phone,
            points: 100
          }
          localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
          resolve(true)
        } else {
          reject(new Error('手机号或密码错误'))
        }
      }, 800)
    })
  }

  const register = async (nickname: string, phone: string, password: string) => {
    return new Promise((resolve, reject) => {
      setTimeout(() => {
        if (nickname.length >= 2 && phone.length === 11 && password.length >= 6) {
          const mockToken = 'mock_token_' + Date.now()
          token.value = mockToken
          localStorage.setItem('token', mockToken)
          userInfo.value = {
            nickname,
            phone,
            points: 100
          }
          localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
          resolve(true)
        } else {
          reject(new Error('注册信息不完整'))
        }
      }, 800)
    })
  }

  const guestLogin = async () => {
    return new Promise((resolve) => {
      setTimeout(() => {
        const mockToken = 'guest_token_' + Date.now()
        token.value = mockToken
        localStorage.setItem('token', mockToken)
        userInfo.value = {
          nickname: '游客' + Math.floor(Math.random() * 10000).toString().padStart(4, '0'),
          phone: '',
          points: 50
        }
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        resolve(true)
      }, 500)
    })
  }

  const logout = async () => {
    // 通知后端标记离线
    try {
      await logoutApi()
    } catch {
      // 离线标记失败不影响前端退出
    }

    // 断开 WebSocket
    wsService.disconnect()

    // 清除缓存
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    localStorage.removeItem('userId')
  }

  return {
    token,
    userInfo,
    setUserInfo,  // ✅ 新增导出
    login,
    register,
    guestLogin,
    logout
  }
})