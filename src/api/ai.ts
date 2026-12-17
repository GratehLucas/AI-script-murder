import request from './request'
import type { ApiResponse } from './script'

// 抽离公共鉴权请求头，两处接口共用
const getAuthHeaders = () => ({
  'refreshToken': localStorage.getItem('token') || '',
  'userId': localStorage.getItem('userId') || '',
})

/**
 * AI 扩写 - 流式输出
 * @param text 原始文本
 * @param label 字段标签（可选）
 * @param onDelta 选填：流式回调，每收到一段增量就调用一次，用于实时更新UI
 * @returns 完整扩写结果
 */
export const aiExpand = async (
  text: string,
  label?: string,
  onDelta?: (delta: string) => void
): Promise<string> => {
  let prompt = text
  if (label) {
    prompt = `请扩写以下「${label}」内容，只输出扩写后的内容，不要加任何前缀后缀：\n${text}`
  }

  const response = await fetch(`/ai/expand?text=${encodeURIComponent(prompt)}`, {
    method: 'POST',
    headers: {
      Accept: 'text/event-stream',
      ...getAuthHeaders(),
    },
  })
  if (!response.ok) {
    throw new Error(`AI扩写请求失败 (${response.status})`)
  }
  const reader = response.body?.getReader()
  const decoder = new TextDecoder()
  let result = ''
  let buffer = ''

  while (true) {
    const { done, value } = await reader!.read()
    if (done) break
    buffer += decoder.decode(value)
    const lines = buffer.split('\n')
    buffer = lines.pop() || ''

    for (const line of lines) {
      const trimmed = line.trim()
      if (!trimmed) continue
      
      if (trimmed.startsWith('data:')) {
        const jsonStr = trimmed.slice(5).trim()
        if (!jsonStr) continue
        try {
          const json = JSON.parse(jsonStr)
          if (json.finished) {
            break
          }
          const delta = json.delta || ''
          result += delta
          // 流式回调：每收到一段增量就通知调用方
          onDelta?.(delta)
        } catch (e) {
          result += jsonStr
          onDelta?.(jsonStr)
        }
      } else if (trimmed.startsWith('{')) {
        try {
          const json = JSON.parse(trimmed)
          if (json.finished) {
            break
          }
          const delta = json.delta || ''
          result += delta
          onDelta?.(delta)
        } catch (e) {}
      }
    }
  }

  return result
}

export interface AiGenerateParams {
  userId: number
  theme: string
  scriptType: string
  playerCount: number
  description: string
  difficulty: string
}

export const aiGenerateScript = (params: AiGenerateParams) => {
  return request.post<ApiResponse<any>>('/AiScript/ai/generate', params, {
    headers: getAuthHeaders()
  })
}