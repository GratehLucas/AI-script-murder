// src/services/websocket.ts
import { ElMessage } from 'element-plus'

/** 获取默认 WebSocket 基地址：优先环境变量，其次用当前页面主机（走 Vite /ws 代理），最后 localhost */
function getDefaultWsUrl(): string {
  if (import.meta.env.VITE_WS_URL) return import.meta.env.VITE_WS_URL
  const host = window.location.host
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${host}`
}

export interface WsMessage<T = any> {
  type: string
  data?: T
  timestamp?: number
}

// ✅ 聊天发送 payload
export interface ChatSendPayload {
  roomId: string
  senderRoleId: number
  senderName: string
  content: string
  stageId: number
  isPrivate: boolean
  targetRoleId?: number
}

// ✅ 聊天推送 data
export interface WsChatPushData {
  roomId: string
  senderRoleId: number
  senderName: string
  content: string
  sendTime: string
  stageId: number
  isPrivate: boolean
  targetRoleId?: number
  sessionKey?: string
}

export interface RoomUpdateData {
  roomId: string
  roomNo?: string
  roomName?: string
  hostId?: number
  currentPlayer: number
  maxPlayer?: number
  roomStatus: number
  hasPassword?: boolean
  scriptId?: number
  scriptName?: string
  scriptType?: string
  hostNickname?: string
  hostAvatar?: string
}

export interface RoomDismissData {
  roomId: string
  reason?: string
}

export interface PlayerJoinData {
  userId: number
  nickname: string
  avatar?: string
  isHost?: number
  isReady?: number
  roleId?: number  // ✅ 保留 roleId
}

export interface PlayerLeaveData {
  userId: number
}

export interface PlayerReadyData {
  userId: number
  isReady: number
}

export interface HostTransferData {
  newHostId: number
}

export interface GameStartData {
  startTime: number
  stage?: string
  roomStatus?: number
}

export interface SystemNoticeData {
  roomId: string
  reason: string
  message: string
}

export interface ChatMessageData {
  roomId: string
  senderId: number
  senderName: string
  content: string
  isPrivate?: boolean
  targetUserId?: number
  timestamp?: number
}
//聊天推送
export interface GameEndedData {
  roomId: string
  message: string
}

type WsEventHandler = (data: any) => void

class WebSocketService {
  private ws: WebSocket | null = null
  private url: string = ''
  private userId: number = 0
  private roomId: string = ''

  // 重连相关
  private reconnectAttempts: number = 0
  private maxReconnectAttempts: number = 5
  private baseReconnectDelay: number = 3000  // 基础延迟
  private maxReconnectDelay: number = 30000  // 最大延迟

  // 心跳
  private heartbeatInterval: number | null = null
  private heartbeatIntervalTime: number = 30000

  // 状态
  private isManualClose: boolean = false
  private _connected: boolean = false
  private _connecting: boolean = false

  // 消息队列（连接中暂存的消息）
  private messageQueue: Array<{ type: string; data?: any }> = []

  // 事件处理器
  private handlers: Map<string, Set<WsEventHandler>> = new Map()

  get connected(): boolean {
    return this._connected
  }

  get connecting(): boolean {
    return this._connecting
  }

  /**
   * 连接 WebSocket
   * @param userId 用户ID
   * @param roomId 房间ID，传 'lobby' 表示大厅
   */
  connect(userId: number, roomId: string = 'lobby'): void {
    this.userId = userId
    this.roomId = roomId
    this.isManualClose = false
    this.reconnectAttempts = 0
    this.messageQueue = []

    const baseUrl = getDefaultWsUrl()
    this.url = `${baseUrl}/ws/game?userId=${userId}&roomId=${roomId}`

    this.doConnect()
  }

  /**
   * 执行连接
   */
  private doConnect(): void {
    // 如果已经连接或正在连接，不重复连接
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return
    }

    console.log(`[WS] 正在连接: ${this.url}`)
    this._connecting = true
    this.emit('connecting')

    try {
      this.ws = new WebSocket(this.url)

      // 连接成功
      this.ws.onopen = () => {
        console.log('[WS] 连接成功')
        this._connected = true
        this._connecting = false
        this.reconnectAttempts = 0
        this.startHeartbeat()

        // 补发队列里的消息
        this.flushMessageQueue()

        this.emit('connect', { userId: this.userId, roomId: this.roomId })
      }

      // 收到消息
      this.ws.onmessage = (event) => {
        try {
          const message: WsMessage = JSON.parse(event.data)
          this.handleMessage(message)
        } catch (e) {
          console.error('[WS] 解析消息失败:', e)
        }
      }

      // 连接错误
      this.ws.onerror = (error) => {
        console.error('[WS] 连接错误:', error)
        this.emit('error', error)
      }

      // 连接关闭
      this.ws.onclose = (event) => {
        console.log(`[WS] 连接关闭: code=${event.code}, reason=${event.reason}`)
        this._connected = false
        this._connecting = false
        this.stopHeartbeat()
        this.emit('disconnect', { code: event.code, reason: event.reason })

        // 不自动重连，由上层逻辑决定何时重连
      }
    } catch (e) {
      console.error('[WS] 创建连接失败:', e)
      this._connecting = false
      this.emit('error', e)
    }
  }

  /**
   * 计算重连延迟（指数退避 + 随机抖动）
   */
  private getReconnectDelay(): number {
    // 指数退避：3秒 → 6秒 → 12秒 → 24秒 → ...
    const delay = Math.min(
      this.baseReconnectDelay * Math.pow(2, this.reconnectAttempts - 1),
      this.maxReconnectDelay
    )
    // 加 ±10% 随机抖动，避免所有客户端同时重连（惊群效应）
    const jitter = delay * 0.2 * (Math.random() - 0.5)
    return Math.round(delay + jitter)
  }

  /**
   * 处理收到的消息
   */
  private handleMessage(message: WsMessage): void {
    console.log(`[WS] 收到消息: type=${message.type}`)

    switch (message.type) {
      case 'pong':
        // 心跳回复，不用处理
        break
      case 'new_room':
        this.emit('new_room', message.data as RoomUpdateData)
        break
      case 'room_dismiss':
        this.emit('room_dismiss', message.data as RoomDismissData)
        break
      case 'room_update':
        this.emit('room_update', message.data as RoomUpdateData)
        break
      case 'player_join':
        this.emit('player_join', message.data as PlayerJoinData)
        break
      case 'player_leave':
        this.emit('player_leave', message.data as PlayerLeaveData)
        break
      case 'player_ready':
        this.emit('player_ready', message.data as PlayerReadyData)
        break
      case 'host_transfer':
        this.emit('host_transfer', message.data as HostTransferData)
        break
      case 'game_start':
        this.emit('game_start', message.data as GameStartData)
        break
      case 'game_ended':
        this.emit('game_ended', message.data as GameEndedData)
        break
      case 'chat':
        this.emit('chat', message.data as ChatMessageData)
        break
      case 'system_notice':
        this.emit('system_notice', message.data as SystemNoticeData)
        // 系统通知自动弹提示
        if (message.data?.message) {
          ElMessage.info(message.data.message)
        }
        break
      case 'stage_ready_update':  // ✅ 新增：阶段就绪更新事件
        this.emit('stage_ready_update', message.data)
        break
      case 'sync_state':
        this.emit('sync_state', message.data)
        break
                // ========== DM 相关消息 ==========
      case 'welcome':
        this.emit('welcome', message.data)
        break
      case 'dm_message':
        this.emit('dm_message', message.data)
        break
      case 'voting_start':
        this.emit('voting_start', message.data)
        break
      case 'voting_end':
        this.emit('voting_end', message.data)
        break
      case 'review':
        this.emit('review', message.data)
        break
      case 'ending':
        this.emit('ending', message.data)
        break
        //==========================================
      case 'bgm_control':
        this.emit('bgm_control', message.data)
        break
      // WebRTC 语音信令
      case 'webrtc_offer':
      case 'webrtc_answer':
      case 'webrtc_candidate':
        this.emit(message.type, message.data)
        break
      default:
        console.warn(`[WS] 未知消息类型: ${message.type}`)
    }
  }

  /**
   * 发送消息
   */
  send(type: string, data?: any): void {
  const message = { type, data, timestamp: Date.now() }
  console.log('[WS] send 被调用:', type, data)  // ✅ 加这行

  if (this._connected && this.ws) {
    console.log('[WS] 发送消息:', message)  // ✅ 加这行
    this.ws.send(JSON.stringify(message))
  } else {
    console.log('[WS] 未连接，消息入队:', message)  // ✅ 加这行
    this.messageQueue.push(message)
  }
}

  /**
   * 补发消息队列
   */
  private flushMessageQueue(): void {
    if (this.messageQueue.length === 0) return

    console.log(`[WS] 补发 ${this.messageQueue.length} 条暂存消息`)
    while (this.messageQueue.length > 0) {
      const msg = this.messageQueue.shift()!
      this.send(msg.type, msg.data)
    }
  }

  /**
   * 切换房间
   * 注意：当前实现是断开重连，会有短暂闪断
   * 如果后端支持"频道切换"指令，可以优化成不断开
   */
  switchRoom(newRoomId: string): void {
    if (this.roomId === newRoomId) return

    console.log(`[WS] 切换房间: ${this.roomId} → ${newRoomId}`)

    // 先断开（标记为非手动关闭，允许重连）
    this.isManualClose = false
    this.stopHeartbeat()
    if (this.ws) {
      this.ws.close(1000, '切换房间')
      this.ws = null
    }
    this._connected = false

    // 更新房间ID，重连
    this.roomId = newRoomId
    this.reconnectAttempts = 0

    const baseUrl = getDefaultWsUrl()
    this.url = `${baseUrl}/ws/game?userId=${this.userId}&roomId=${newRoomId}`

    this.doConnect()
  }

  /**
   * 手动断开连接
   */
  disconnect(): void {
    console.log('[WS] 手动断开连接')
    this.isManualClose = true
    this.stopHeartbeat()
    this.messageQueue = []

    if (this.ws) {
      this.ws.close(1000, '用户主动断开')
      this.ws = null
    }

    this._connected = false
    this._connecting = false
    this.emit('disconnect', { code: 1000, reason: '用户主动断开' })
  }

  // ========== 心跳相关 ==========

  private startHeartbeat(): void {
    this.stopHeartbeat()
    this.heartbeatInterval = window.setInterval(() => {
      if (this._connected) {
        this.send('ping')
      }
    }, this.heartbeatIntervalTime)
  }

  private stopHeartbeat(): void {
    if (this.heartbeatInterval !== null) {
      clearInterval(this.heartbeatInterval)
      this.heartbeatInterval = null
    }
  }

  // ========== 事件订阅 ==========

  on(event: string, handler: WsEventHandler): void {
    if (!this.handlers.has(event)) {
      this.handlers.set(event, new Set())
    }
    this.handlers.get(event)!.add(handler)
  }

  off(event: string, handler: WsEventHandler): void {
    this.handlers.get(event)?.delete(handler)
  }

  private emit(event: string, data?: any): void {
    this.handlers.get(event)?.forEach(handler => {
      try {
        handler(data)
      } catch (e) {
        console.error(`[WS] 事件处理器执行失败: ${event}`, e)
      }
    })
  }
}

export const wsService = new WebSocketService()
export default wsService