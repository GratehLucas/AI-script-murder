// src/api/dm.ts
import request from './request'

// ============================================================
// 类型定义
// ============================================================

/** AI DM 决策类型 */
export interface DmDecision {
  action: 'advance_act' | 'send_hint' | 'start_voting' | 'end_voting' | 
          'show_ending' | 'show_review' | 'show_questions' | 
          'check_player_questions' | 'wait'
  reason: string
  level?: 1 | 2 | 3  // send_hint 时使用
  isCorrect?: boolean  // show_ending 时使用
  roleId?: number  // check_player_questions 时使用
}

/** AI DM 事件流数据 */
export interface DmEventData {
  iteration: number
  action: string
  reason: string
  result: string
  currentState: string
  timestamp: number
  waitingForPlayer: boolean
}

/** 投票结果 */
export interface VoteResult {
  id: number
  roomId: string
  playerId: number
  voteRoleId: number
  voteTime: string
  isCorrect: number  // 0=错误 1=正确
}

/** 票数统计 */
export interface VoteCount {
  [roleId: number]: number
}

// ============================================================
// AI DM 控制接口
// ============================================================

/**
 * 初始化 AI DM
 * POST /dm/agent/init
 */
export const initDmAgent = (params: { roomId: string; scriptId: number }) => {
  return request.post(`/dm/agent/init?roomId=${params.roomId}&scriptId=${params.scriptId}`)
}

/**
 * AI 分析游戏状态
 * POST /dm/agent/analyze
 */
export const analyzeGame = (roomId: string, gameContext: string) => {
  return request.post<string>(`/dm/agent/analyze?roomId=${roomId}`, gameContext, {
    headers: { 'Content-Type': 'text/plain' }
  })
}

/**
 * 执行 AI 决策
 * POST /dm/agent/execute
 */
export const executeDecision = (roomId: string, decisionJson: string) => {
  return request.post<string>(`/dm/agent/execute?roomId=${roomId}`, decisionJson, {
    headers: { 'Content-Type': 'text/plain' }
  })
}

/**
 * AI 自动运行 (SSE 流式)
 * GET /dm/agent/auto-run
 */
export const autoRunDm = (roomId: string): EventSource => {
  return new EventSource(`/dm/agent/auto-run?roomId=${roomId}`)
}

/**
 * AI 开始游戏 (SSE 流式)
 * GET /dm/agent/start-game
 */
export const startGameWithDm = (roomId: string, scriptId: number): EventSource => {
  return new EventSource(`/dm/agent/start-game?roomId=${roomId}&scriptId=${scriptId}`)
}

// ============================================================
// 投票接口
// ============================================================

/**
 * 开启投票
 * POST /dm/vote/start
 */
export const startVoting = (roomId: string) => {
  return request.post(`/dm/vote/start?roomId=${roomId}`)
}

/**
 * 结束投票
 * POST /dm/vote/end
 */
export const endVoting = (roomId: string) => {
  return request.post(`/dm/vote/end?roomId=${roomId}`)
}

/**
 * 提交投票
 * POST /dm/vote/submit
 * @param roomId 房间ID
 * @param voteRoleId 投票目标角色ID（注意：是角色ID，不是玩家ID）
 */
export const submitVote = (roomId: string, voteRoleId: number) => {
  return request.post(`/dm/vote/submit?roomId=${roomId}&voteRoleId=${voteRoleId}`)
}

/**
 * 获取投票结果
 * GET /dm/vote/results
 */
export const getVoteResults = (roomId: string) => {
  return request.get<VoteResult[]>(`/dm/vote/results?roomId=${roomId}`)
}

/**
 * 获取票数统计
 * GET /dm/vote/count
 */
export const getVoteCount = (roomId: string) => {
  return request.get<VoteCount>(`/dm/vote/count?roomId=${roomId}`)
}

export const getReview = (scriptId: number) => { 
   return request.get(`/review/script/full?scriptId=${scriptId}`) 
 }