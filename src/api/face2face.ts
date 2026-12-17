// src/api/face2face.ts
import request from './request'

// ============================================================
// 类型定义
// ============================================================

/** 创建面对面房间响应 */
export interface Face2FaceCreateResult {
  code: string  // 6位面对面号码
}

/** 加入面对面房间响应 */
export interface Face2FaceJoinResult {
  roomId: string  // 正式房间ID
}

// ============================================================
// 接口
// ============================================================

/**
 * 创建面对面房间
 * POST /face2face/create
 * @param userId 创建者用户ID（从请求头获取）
 */
export const createFace2Face = (scriptId: number) => {
  return request.post<Face2FaceCreateResult>(`/face2face/create?scriptId=${scriptId}`)
}

/**
 * 加入面对面房间
 * POST /face2face/join
 * @param code 6位面对面号码
 */
export const joinFace2Face = (code: string) => {
  return request.post<Face2FaceJoinResult>(`/face2face/join?code=${code}`)
}

/**
 * 检查面对面号码是否存在
 * GET /face2face/check?code={code}
 */
export const checkFace2Face = (code: string) => {
  return request.get<boolean>(`/face2face/check?code=${code}`)
}

/**
 * 取消面对面房间
 * POST /face2face/cancel?code={code}
 */
export const cancelFace2Face = (code: string) => {
  return request.post(`/face2face/cancel?code=${code}`)
}

/**
 * 获取面对面房间当前人数
 * GET /face2face/{code}/count
 */
export const getFace2FaceCount = (code: string) => {
  return request.get<number>(`/face2face/${code}/count`)
}