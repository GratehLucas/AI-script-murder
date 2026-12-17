// src/api/admin.ts
import request from './request'

// ============================================================
// 类型定义
// ============================================================

/** 剧本审核列表查询参数 */
export interface AdminScriptQueryParams {
  status?: 0 | 1 | 2  // 0待审核 1已通过 2已驳回，不传查全部
  keyword?: string     // 剧本名称关键词
  scriptType?: string  // 剧本类型
  difficulty?: number  // 难度
  pageNum?: number
  pageSize?: number
}

/** 剧本基本信息（审核用） */
export interface ScriptInfoForAdmin {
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
  status: 0 | 1 | 2
  playCount: number
  rating: number
  creatorId: number
  createTime: string
  updateTime: string
}

/** 剧本完整详情（含所有子表） */
export interface ScriptFullDetail {
  scriptInfo: ScriptInfoForAdmin
  stages: ScriptStage[]
  roles: ScriptRoleWithContent[]
  clues: ScriptClue[]
  hints: ScriptHint[]
  review: ScriptReview | null
}

export interface ScriptStage {
  stageId: number
  stageNo: number
  stageName: string
  unlockStage: string
}

export interface ScriptRoleWithContent {
  roleInfo: {
    roleId: number
    roleName: string
    gender: string
    age: number
    characterStory: string
    secretInfo: string
  }
  stageContents: RoleStageContent[]
}

export interface RoleStageContent {
  id: number
  mainContent: string
  hintContent: string
  unlockStage: string
}

export interface ScriptClue {
  clueId: number
  clueName: string
  clueDescription: string
  scene: number
  isPublic: number
  roleId: number | null
  importanceLevel: number
}

export interface ScriptHint {
  hintId: number
  hintLevel: number
  hintContent: string
  triggerCondition: string
  actOrder: number
  targetRoleId: number | null
}

export interface ScriptReview {
  reviewId: number
  murdererRoleId: number | null
  fullReview: string
  correctEnding: string
  wrongEnding: string
  trickExplanation: string
  timeline: string
  motivation: string
}

/** 分页响应 */
export interface PageVO<T> {
  records: T[]
  total: number
  pages: number
  current: number
  size: number
}

// ============================================================
// 接口函数
// ============================================================

/**
 * 获取审核剧本列表
 * GET /admin/script/list
 */
export const getAdminScriptList = (params: AdminScriptQueryParams) => {
  return request.get<PageVO<ScriptInfoForAdmin>>('/api/admin/script/list', { params })
}

/**
 * 获取剧本完整详情（审核专用）
 * GET /admin/script/{id}/detail
 */
export const getAdminScriptDetail = (scriptId: number) => {
  return request.get<ScriptFullDetail>(`/api/admin/script/${scriptId}/detail`)
}

/**
 * 审核通过
 * PUT /admin/script/{id}/approve
 */
export const approveScript = (scriptId: number) => {
  return request.put(`/api/admin/script/${scriptId}/approve`)
}

/**
 * 审核驳回
 * PUT /admin/script/{id}/reject
 */
export const rejectScript = (scriptId: number) => {
  return request.put(`/api/admin/script/${scriptId}/reject`)
}

/**
 * 更新剧本信息（管理员编辑）
 * PUT /admin/script/{id}/info
 */
export const updateScriptInfo = (scriptId: number, data: any) => {
  return request.put(`/api/admin/script/${scriptId}/info`, data)
}