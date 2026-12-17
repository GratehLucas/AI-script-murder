// src/api/request.ts
import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

let isRedirecting = false

const request = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '',
  timeout: 10000,
})

function handleTokenExpired(msg?: string) {
  if (isRedirecting) return
  isRedirecting = true
  ElMessage.error(msg || '登录已过期，请重新登录')
  localStorage.removeItem('token')
  localStorage.removeItem('userId')
  localStorage.removeItem('userInfo')
  const currentPath = window.location.pathname + window.location.search
  if (currentPath && currentPath !== '/login' && currentPath !== '/register') {
    sessionStorage.setItem('redirectAfterLogin', currentPath)
  }
  // 强制跳转登录页（全量刷新，避免 Vue 状态残留）
  window.location.href = '/login'
}

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const refreshToken = localStorage.getItem('token')  // 存的是 refreshToken
    if (refreshToken) {
      // 后端用的是 refreshToken 头
      config.headers.refreshToken = refreshToken
    }

    // 添加 userId 请求头
    const userId = localStorage.getItem('userId')
    if (userId) {
      config.headers.userId = userId
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const res = response.data

    // token 过期 / 未认证 → 自动跳转登录（排除登录接口，防止密码错误也被跳转）
    if (res.code === 401) {
      if (response.config.url?.includes('/auth/login')) {
        // 登录接口的 401 是密码错误，由 Login.vue 的 catch 统一处理
        return Promise.reject(res)
      }
      handleTokenExpired(res.msg)
      return Promise.reject(res)
    }

    // ✅ 后端 R 类格式：{ code, msg, data }
    if (res.code === 200) {
      // ✅ 直接返回完整的 res 对象，让业务层自己取 data
      return res
    }

    ElMessage.error(res.msg || '请求失败')
    return Promise.reject(res)
  },
  (error) => {
    // 错误处理
    if (error.response) {
      const { status, data } = error.response
      if (status === 401) {
        handleTokenExpired(data?.msg || '登录已过期，请重新登录')
      } else if (status === 403) {
        ElMessage.error(data?.msg || '权限不足')
      } else if (status === 404) {
        ElMessage.error('接口不存在')
      } else if (status >= 500) {
        ElMessage.error('服务器内部错误，请稍后重试')
      } else {
        ElMessage.error(data?.msg || error.message || '请求失败')
      }
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请稍后重试')
    } else {
      ElMessage.error(error.message || '网络错误，请检查连接')
    }
    return Promise.reject(error)
  }
)

// The response interceptor unwraps AxiosResponse.data, leaving the backend R envelope.
interface ApiEnvelope<T = any> { code: number; msg: string; data: T }
interface ApiClient {
  <T = any>(config: AxiosRequestConfig): Promise<T>
  get<T = any>(url: string, config?: AxiosRequestConfig): Promise<ApiEnvelope<T>>
  delete<T = any>(url: string, config?: AxiosRequestConfig): Promise<ApiEnvelope<T>>
  post<T = any>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<ApiEnvelope<T>>
  put<T = any>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<ApiEnvelope<T>>
  patch<T = any>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<ApiEnvelope<T>>
}

export default request as unknown as ApiClient