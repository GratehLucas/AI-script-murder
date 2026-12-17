/** 单条聊天消息通用结构（公/私聊共用） */
export interface ChatMsgDTO {
  msgId: string // 前端生成唯一uuid
  roomId?: string
  senderRoleId: number // 发送角色ID（剧本角色，不是用户userId）
  senderName: string // 角色名称（如旅人、米里奥）
  content: string // 聊天文本
  sendTime: string // 格式化时间 yyyy-MM-dd HH:mm
  stageId: number // 当前游戏阶段幕数
  msgType: 1 | 0 // 0普通聊天 1系统消息
  // 私聊独有字段
  sessionKey?: string
  targetRoleId?: number
  // 前端渲染标识
  isSelf: boolean // 是否自己发的消息
}

/** 分页返回结构 */
export interface ChatPageResp<T> {
  records: T[]
  hasMore: boolean // 是否还有更早历史可上拉加载
}

/** WebSocket发送聊天载荷 */
export interface ChatSendPayload {
  msgId: string //对话ID
  roomId: string // 当前房间ID
  senderRoleId: number // 自己的角色ID
  senderName: string // 角色名
  content: string // 输入内容
  stageId: number // 当前阶段
  isPrivate: boolean // true私聊 false公聊
  targetRoleId?: number // 私聊目标角色ID
}

/** HTTP统一返回 */
export interface ApiResp<T> {
  code: number
  msg: string
  data: T
}