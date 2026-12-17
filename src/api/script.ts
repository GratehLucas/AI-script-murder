// src/api/script.ts
import request from './request'
// ============================================================
// 类型定义 - 对齐后端 ScriptPO 驼峰命名
// ============================================================

export interface ApiResponse<T = any> {
  code: number
  msg: string
  data: T
}

export interface Script {
  scriptId: number
  scriptName: string
  coverImage: string | null
  scriptType: string
  difficulty: number
  playerCount: number
  maleCount: number
  femaleCount: number
  duration: number
  description: string
  backgroundStory: string
  price: string
  author: string
  isAiGenerated: 0 | 1
  status: number
  playCount: number
  rating: number
  coverBg?: string
  isNew?: boolean
}

export interface ScriptRole {
  roleInfo: {
    roleId: number
    scriptId: number
    roleName: string
    gender: string | null
    age: number | null
    characterStory: string | null
    secretInfo: string | null
  }
  stageContents: Array<{
    id: number
    stageId: number
    stageNo?: number
    mainContent: string
    hintContent: string | null
    unlockStage: string | null
  }>
}

export interface ScriptClue {
  clueId: number
  scriptId: number
  roleId: number | null
  clueName: string
  clueDescription: string | null
  scene: number
  isPublic: number
  unlockCondition: string | null
  actOrder: number | null
  importanceLevel: number
}

export interface ScriptFullDetail {
  scriptInfo: Script
  stages: Array<{ stageId: number; stageNo: number; stageName: string; unlockStage: string }>
  roles: ScriptRole[]
  clues: ScriptClue[]
  hints: unknown[]
  questions: unknown[]
  review: unknown | null
}

export interface PageVO<T> {
  records: T[]
  total: number
  pages: number
  current: number
  size: number
}

// ============================================================
// 接口
// ============================================================

/** 获取剧本列表 - 返回 PageVO */
export const getScriptList = () => {
  return request.get<PageVO<Script>>('/script/list')
}

/** 获取剧本详情 */
export const getScriptFullDetail = (scriptId: number) => {
  return request.get<ScriptFullDetail>(`/script/detail/${scriptId}`)
}

/** 获取剧本角色列表 */
export const getScriptRoles = (scriptId: number) => {
  return request.get<ScriptRole[]>(`/script/roles/${scriptId}`)
}

/** 获取剧本线索列表 */
export const getScriptClues = (scriptId: number) => {
  return request.get<ScriptClue[]>(`/script/clues/${scriptId}`)
}

/** 购买剧本 */
export const buyScript = (scriptId: number) => {
  return request.post<{ success: boolean }>('/script/buy', { scriptId })
}

/** 检查是否已购买 */
export const checkScriptOwnership = (scriptId: number) => {
  return request.get<{ owned: boolean }>(`/script/check-ownership/${scriptId}`)
}

/** 新增剧本 */
export const addScript = (data: any) => {
  return request.post<null>('/script/add', data)
}
/** 上传剧本封面 */
export const uploadScriptCover = (file: File, scriptId: number) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', 'coverImage')
  formData.append('bizId', String(scriptId))
  return request.post('/file/image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
/** 新增分幕 */
export const addScriptStage = (data: {
  scriptId: number
  stageNo: number
  stageName: string
  stageDescription?: string
  unlockStage: string
}) => {
  return request.post('/script/stage/stage', data)
}

/** 新增角色 */
export const addScriptRole = (data: {
  scriptId: number
  roleName: string
  gender: string
  age: number
  characterStory: string
  secretInfo: string
}) => {
  return request.post('/script/stage/role/add', data)
}

/** 新增角色分幕内容 */
export const addRoleStageContent = (data: {
  scriptId: number
  roleId: number
  stageId: number
  mainContent: string
  hintContent?: string
  unlockStage?: string
}) => {
  return request.post('/script/stage/role-content', data)
}

/** 新增单条线索 */
export const addClue = (data: {
  scriptId: number
  clueName: string
  clueDescription: string
  roleId?: number | null
  scene: number
  isPublic?: number
  unlockCondition?: string
  importanceLevel?: number
}) => {
  return request.post('/clue/add', data)
}
// 获取玩家分幕剧本
export const getUserScript = (data: { roomId: string; userId: number }) => {
  return request.post<RoleScriptVO>('/roomScript/getUserScript', data)
}

// 类型定义
export interface RoleScriptVO {
  title: string
  roleName: string
  background: string
  chapters: ChapterVO[]
  privateInfo: PrivateInfoVO[]
}

export interface ChapterVO {
  chapter: number
  title: string
  content: string
  unlockStage: string
  isUnlocked?: boolean  // 前端计算
}

export interface PrivateInfoVO {
  label: string
  content: string
  unlockStage: string
  isUnlocked?: boolean  // 前端计算

  
}
/** 获取我的剧本列表 */
export const getMyScripts = () => {
  return request.get<Script[]>('/script/my/list')
}

/** 获取已购买的剧本ID列表 */
export const getPurchasedScriptIds = () => {
  return request.get<number[]>('/script/purchased/ids')
}

/** 获取已购买的剧本记录列表 */
export const getPurchasedList = () => {
  return request.get<any[]>('/script/purchased/list')
}

/** 全量更新剧本（编辑提交用） */ 
export const fullUpdateScript = (scriptId: number, data: any) => {
  return request.put<number>(`/script/${scriptId}/full/update`, data)
}
/** 删除剧本 */
export const deleteScript = (scriptId: number) => {
  return request.delete<null>(`/script/${scriptId}`)
}

/** 新增扶车提示（创建模式用） */
export const addHint = (data: {
  scriptId: number
  hintLevel: number
  hintContent: string
  triggerCondition: string
  actOrder: number
  targetRoleId?: number | null
}) => {
  return request.post('/script/hint/add', data)
}

/** 新增复盘（创建模式用） */
export const addReview = (data: {
  scriptId: number
  murdererRoleId?: number | null
  fullReview: string
  correctEnding: string
  wrongEnding: string
  trickExplanation: string
  timeline: string
  motivation: string
}) => {
  return request.post('/script/review/add', data)
}
export const getScriptDetail = (scriptId: number) => {
  return request.get<any>(`/script/detail/${scriptId}`)
}