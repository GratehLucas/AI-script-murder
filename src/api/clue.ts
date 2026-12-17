// src/api/clue.ts
import request from './request'

export interface ScriptClue {
  clueId: number
  scriptId: number
  clueName: string
  clueDescription: string
  scene: number
  isPublic: number  // 0私有 1公开
  unlockCondition: string
  importanceLevel: number
  roleId: number | null
}

/** 获取所有线索（公开 + 自己的私有） */
export const getAllClues = (params: {
  roleId: number
  scene: number
  roomId: string
}) => {
  return request.get<ScriptClue[]>('/clue/all', { params })
}

/** 公开线索 */
export const openClue = (params: {
  roomId: string
  clueId: number
  userId: number
  roleId: number
  scene: number
}) => {
  return request.post<ScriptClue[]>('/clue/open', null, { params })
}