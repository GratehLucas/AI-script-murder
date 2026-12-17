import request from './request'
import type { ChatMsgDTO, ChatPageResp, ApiResp } from './chatType'

export type { ChatMsgDTO, ChatPageResp, ApiResp }

/**
 * 加载房间公聊最新20条消息
 * @param roomId 对局房间id
 */
export function getLatestPublicChat(roomId: string): Promise<ApiResp<ChatPageResp<ChatMsgDTO>>> {
  return request.get('/chat/public/latest', { params: { roomId } })
}

/**
 * 公聊上拉加载更早历史
 * @param roomId 房间id
 * @param anchorMsgId 当前列表最旧消息id（分页锚点）
 */
export function getPublicHistoryChat(roomId: string, anchorMsgId: string): Promise<ApiResp<ChatPageResp<ChatMsgDTO>>> {
  return request.get('/chat/public/history', { params: { roomId, anchorMsgId } })
}
/**
 * 加载私聊会话最新消息
 * @param sessionKey 规则：小roleId-大roleId
 */
export function getLatestPrivateChat(sessionKey: string): Promise<ApiResp<ChatPageResp<ChatMsgDTO>>> {
  return request.get('/chat/private/latest', { params: { sessionKey } })
}

/**
 * 私聊加载更早历史
 */
export function getPrivateHistoryChat(sessionKey: string, anchorMsgId: string): Promise<ApiResp<ChatPageResp<ChatMsgDTO>>> {
  return request.get('/chat/private/history', { params: { sessionKey, anchorMsgId } })
}