// src/api/room.ts
import request from './request'

// ============================================================
// 类型定义
// ============================================================

/** 创建房间参数 */
export interface CreateRoomParams {
  scriptId: number
  roomName: string
  password?: string
}

/** 加入房间参数 */
export interface JoinRoomParams {
  roomNo: string
  password?: string
}

/** 房间玩家VO */
export interface RoomPlayerVO {
  userId: number
  nickname: string
  avatar: string | null
  isReady: 0 | 1
  isHost: 0 | 1
  roleId: number | null
  roleName: string | null
}

/** 房间详情VO */
export interface RoomDetailVO {
  roomId: string
  roomNo: string
  roomName: string
  roomStatus: 0 | 1 | 2  // 0等待中 1游戏中 2已结束
  currentStage: 'waiting' | 'reading' | 'discussion' | 'searching' | 'voting' | 'result' | 'selecting'|'review'
  currentRound: number
  scriptId: number
  scriptName: string
  scriptCover: string | null
  scriptType: string
  playerCount: number
  hostId: number
  hostNickname: string
  hostAvatar: string | null
  players: RoomPlayerVO[]
  currentPlayer: number
  hasPassword: boolean
}

/** 创建房间结果 */
export interface CreateRoomResult {
  roomId: string
  roomNo: string
  roomName: string
}

export interface GameStartData {
  startTime: number
  stage?: string
  roomStatus?: number
}

// ============================================================
// 接口
// ============================================================

/** 获取房间列表 */
export const getRoomList = () => {
  return request.get<RoomDetailVO[]>('/api/room/list')
}

/** 创建房间 */
export const createRoom = (data: CreateRoomParams) => {
  return request.post<CreateRoomResult>('/api/room/create', data)
}

/** 根据房间ID获取详情 */
export const getRoomDetail = (roomId: string) => {
  return request.get<RoomDetailVO>(`/api/room/${roomId}`)
}

/** 根据房间号获取详情 */
export const getRoomByNo = (roomNo: string) => {
  return request.get<RoomDetailVO>(`/api/room/info?roomNo=${roomNo}`)
}

/** 加入房间 */
export const joinRoom = (data: JoinRoomParams) => {
  return request.post<string>('/api/room/join', data)
}

/** 退出房间 */
export const leaveRoom = (roomId: string) => {
  return request.post(`/api/room/leave?roomId=${roomId}`)
}

/** 切换准备状态 */
export const toggleReady = (roomId: string) => {
  return request.post(`/api/room/ready?roomId=${roomId}`)
}

/** 获取房间玩家列表 */
export const getRoomPlayers = (roomId: string) => {
  return request.get<RoomPlayerVO[]>(`/api/room/${roomId}/players`)
}

/** 房主开始游戏 */
export const startGame = (roomId: string) => {
  return request.post(`/api/room/start?roomId=${roomId}`)
}

/** 房主解散房间 */
export const dismissRoom = (roomId: string) => {
  return request.post(`/api/room/dismiss?roomId=${roomId}`)
}

/** 房主踢人 */
export const kickPlayer = (roomId: string, targetUserId: number) => {
  return request.post(`/api/room/kick?roomId=${roomId}&targetUserId=${targetUserId}`)
}

/** 转让房主 */
export const transferHost = (roomId: string, targetUserId: number) => {
  return request.post(`/api/room/transfer?roomId=${roomId}&targetUserId=${targetUserId}`)
}

/** 强制退出房间（退出登录时使用，不校验任何状态） */
export const forceLeaveRoom = (roomId: string) => {
  return request.post(`/api/room/force-leave?roomId=${roomId}`)
}

// ============================================================
// 选角色相关
// ============================================================

/**
 * 获取可选角色列表
 */
export const getAvailableRoles = (roomId: string) => {
  return request.get(`/api/room/${roomId}/available-roles`)
}

/**
 * 选择角色
 */
export const selectRole = (roomId: string, roleId: number) => {
  return request.post(`/api/room/select-role?roomId=${roomId}&roleId=${roleId}`)
}

/**
 * 推进阶段
 */
export const advanceAct = (roomId: string) => {
  return request.post(`/dm/act/advance?roomId=${roomId}`)
}
/**
 * 取消选择角色
 */
export const unselectRole = (roomId: string, roleId: number) => {
  return request.post(`/api/room/unselect-role?roomId=${roomId}&roleId=${roleId}`)
}

export const stageReady = (roomId: string) => {
  return request.post(`/api/room/stage-ready?roomId=${roomId}`)
}
