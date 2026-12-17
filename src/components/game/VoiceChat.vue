<template>
  <div class="voice-chat" :class="{ active: enabled }">
    <!-- 语音控制按钮 -->
    <el-button
      size="small"
      :type="enabled ? (muted ? 'warning' : 'primary') : 'info'"
      @click="handleToggle"
    >
      <span style="font-size:14px;margin-right:4px">{{ muted ? '🔇' : '🎤' }}</span>
      {{ buttonText }}
    </el-button>

    <!-- 语音音量 + 成员数（加入语音后显示） -->
    <template v-if="enabled">
      <div class="volume-control voice-volume">
        <span class="vol-icon">🔊</span>
        <el-slider
          v-model="voiceVolume"
          size="small"
          :min="0"
          :max="100"
          style="width:80px"
          @input="onVoiceVolumeChange"
        />
      </div>

      <!-- 成员数 + 悬浮列表 -->
      <el-popover
        placement="top"
        :width="220"
        trigger="hover"
      >
        <template #reference>
          <span class="voice-peers-count" :class="{ has: totalMembers > 0 }">
            <span class="dot"></span>
            {{ totalMembers }} 人在通话
          </span>
        </template>
        <div class="voice-member-header">通话中（{{ totalMembers }}人）</div>
        <div class="voice-peer-list">
          <!-- 自己 -->
          <div class="voice-peer-item">
            <span class="voice-peer-dot" :class="{ speaking: !muted }"></span>
            <span class="voice-peer-name">{{ myNickname }}（我）</span>
          </div>
          <!-- 其他人 -->
          <div v-for="p in connectedPeers" :key="p.userId" class="voice-peer-item">
            <span class="voice-peer-dot" :class="{ speaking: p.speaking }"></span>
            <span class="voice-peer-name">{{ p.nickname }}</span>
          </div>
        </div>
      </el-popover>
    </template>

    <!-- 隐藏的 audio 标签，播放远端音频 -->
    <audio
      v-for="peer in remoteAudios"
      :key="peer.userId"
      :ref="(el) => setRemoteAudio(peer.userId, el as HTMLAudioElement)"
      autoplay
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onUnmounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import wsService from '@/services/websocket'
import type { RoomPlayerVO } from '@/api/room'

const props = defineProps<{
  roomId: string
  currentUserId: number
  players: RoomPlayerVO[]
}>()

// ========== 状态 ==========
const enabled = ref(false)
const muted = ref(false)
const voiceVolume = ref(80)
const localStream = ref<MediaStream | null>(null)

interface PeerInfo {
  userId: number
  nickname: string
  speaking: boolean
  status: 'connecting' | 'connected' | 'disconnected'
}

interface RemoteAudio {
  userId: number
}

const connectedPeers = ref<PeerInfo[]>([])
const remoteAudios = ref<RemoteAudio[]>([])
const remoteAudioEls = new Map<number, HTMLAudioElement>()
const peers = new Map<number, RTCPeerConnection>()

// ========== ICE 服务器 ==========
const iceServers: RTCConfiguration = {
  iceServers: [
    { urls: 'stun:stun.l.google.com:19302' },
    { urls: 'stun:stun1.l.google.com:19302' }
  ]
}

// ========== 计算属性 ==========
const buttonText = computed(() => {
  if (!enabled.value) return '加入语音'
  return muted.value ? '已静音' : '通话中'
})

const myNickname = computed(() => {
  return props.players.find(p => p.userId === props.currentUserId)?.nickname || '我'
})

const totalMembers = computed(() => {
  if (!enabled.value) return 0
  return 1 + connectedPeers.value.length
})

// ========== 事件处理函数引用（用于取消注册）==========
let onOffer: ((data: any) => void) | null = null
let onAnswer: ((data: any) => void) | null = null
let onCandidate: ((data: any) => void) | null = null
let onPlayerJoinHandler: ((data: any) => void) | null = null

// ========== 获取对方昵称 ==========
function getPeerNickname(userId: number): string {
  return props.players.find(p => p.userId === userId)?.nickname || `玩家${userId}`
}

// ========== 处理远端音频 ref ==========
function setRemoteAudio(userId: number, el: HTMLAudioElement | null) {
  if (el) {
    remoteAudioEls.set(userId, el)
  } else {
    remoteAudioEls.delete(userId)
  }
}

// ========== 初始化本地麦克风 ==========
async function initLocalStream(): Promise<boolean> {
  // 打印环境信息方便排查
  console.log('[语音] 环境检查:', {
    protocol: location.protocol,
    mediaDevicesExists: !!navigator.mediaDevices,
    getUserMediaExists: !!navigator.mediaDevices?.getUserMedia,
    legacyGetUserMedia: !!(navigator as any).getUserMedia,
    legacyWebkit: !!(navigator as any).webkitGetUserMedia,
    legacyMoz: !!(navigator as any).mozGetUserMedia,
    RTCPeerConnection: !!window.RTCPeerConnection,
  })

  try {
    const constraints = { audio: true }

    // 1️⃣ 标准 API
    if (navigator.mediaDevices?.getUserMedia) {
      localStream.value = await navigator.mediaDevices.getUserMedia(constraints)
      return true
    }

    // 2️⃣ 旧版 API 兼容
    const legacy = (navigator as any).getUserMedia
      || (navigator as any).webkitGetUserMedia
      || (navigator as any).mozGetUserMedia
      || (navigator as any).msGetUserMedia
    if (legacy) {
      localStream.value = await new Promise<MediaStream>((resolve, reject) => {
        legacy.call(navigator, constraints, resolve, reject)
      })
      return true
    }

    ElMessage.error('浏览器不支持麦克风，请使用 HTTPS 或最新版 Chrome/Edge')
    return false
  } catch (e) {
    console.error('[语音] 获取麦克风失败:', e)
    ElMessage.error('无法访问麦克风，请检查权限设置')
    return false
  }
}

// ========== 创建 RTCPeerConnection ==========
function createPeerConnection(targetUserId: number): RTCPeerConnection {
  const pc = new RTCPeerConnection(iceServers)

  // 先加入列表（连接中）
  if (!connectedPeers.value.find(p => p.userId === targetUserId)) {
    connectedPeers.value = [
      ...connectedPeers.value,
      { userId: targetUserId, nickname: getPeerNickname(targetUserId), speaking: false, status: 'connecting' }
    ]
  }
  console.log('[语音] 创建连接 →', targetUserId)

  // 添加本地音频轨道
  if (localStream.value) {
    localStream.value.getTracks().forEach(track => {
      pc.addTrack(track, localStream.value!)
    })
  }

  // 收到远端音频轨道 → 连接成功
  pc.ontrack = (event) => {
    console.log('[语音] 收到远端音频 ←', targetUserId)
    const audioEl = remoteAudioEls.get(targetUserId)
    if (audioEl && event.streams[0]) {
      audioEl.srcObject = event.streams[0]
      audioEl.volume = voiceVolume.value / 100
    }
    // 更新为已连接
    const idx = connectedPeers.value.findIndex(p => p.userId === targetUserId)
    if (idx >= 0) {
      connectedPeers.value[idx].status = 'connected'
      connectedPeers.value = [...connectedPeers.value]
    }
  }

  // ICE 候选 → 发送给对方
  pc.onicecandidate = (event) => {
    if (event.candidate) {
      wsService.send('webrtc_candidate', {
        targetUserId,
        candidate: event.candidate.toJSON()
      })
    }
  }

  // 连接状态变化
  pc.onconnectionstatechange = () => {
    console.log('[语音] 连接状态', targetUserId, pc.connectionState)
    if (pc.connectionState === 'connected') {
      const idx = connectedPeers.value.findIndex(p => p.userId === targetUserId)
      if (idx >= 0) {
        connectedPeers.value[idx].status = 'connected'
        connectedPeers.value = [...connectedPeers.value]
      }
    } else if (pc.connectionState === 'disconnected' || pc.connectionState === 'failed' || pc.connectionState === 'closed') {
      cleanupPeer(targetUserId)
    }
  }

  peers.set(targetUserId, pc)
  return pc
}

// ========== 主动发起连接（向目标用户发送 Offer）==========
async function initiateConnection(targetUserId: number) {
  const pc = createPeerConnection(targetUserId)
  try {
    const offer = await pc.createOffer()
    await pc.setLocalDescription(offer)
    wsService.send('webrtc_offer', {
      targetUserId,
      offer: { type: offer.type, sdp: offer.sdp }
    })
  } catch (e) {
    console.error(`[语音] 创建 Offer 失败 (→${targetUserId}):`, e)
    cleanupPeer(targetUserId)
  }
}

// ========== 连接到所有其他玩家 ==========
function connectToAllPeers() {
  const others = props.players.filter(p => p.userId !== props.currentUserId)
  for (const player of others) {
    if (peers.has(player.userId)) continue
    remoteAudios.value = [
      ...remoteAudios.value.filter(a => a.userId !== player.userId),
      { userId: player.userId }
    ]
    // 以 userId 大小决定谁主动发 Offer，避免双发
    if (props.currentUserId < player.userId) {
      initiateConnection(player.userId)
    }
    // 否则等对方发 Offer 过来
  }
}

// ========== 清理单个 Peer ==========
function cleanupPeer(userId: number) {
  const pc = peers.get(userId)
  if (pc) {
    pc.close()
    peers.delete(userId)
  }
  remoteAudios.value = remoteAudios.value.filter(a => a.userId !== userId)
  connectedPeers.value = connectedPeers.value.filter(p => p.userId !== userId)
}

// ========== 全部清理 ==========
function cleanupAll() {
  for (const [userId] of peers) {
    cleanupPeer(userId)
  }
  if (localStream.value) {
    localStream.value.getTracks().forEach(t => t.stop())
    localStream.value = null
  }
}

// ========== 注册信令监听 ==========
function registerSignalHandlers() {
  onOffer = (data: any) => {
    const sourceUserId = data.sourceUserId as number
    if (sourceUserId === props.currentUserId) return
    // 把远端音频占位补上
    if (!remoteAudios.value.find(a => a.userId === sourceUserId)) {
      remoteAudios.value = [...remoteAudios.value, { userId: sourceUserId }]
    }

    const pc = peers.get(sourceUserId) || createPeerConnection(sourceUserId)
    const offer = new RTCSessionDescription(data.offer)
    pc.setRemoteDescription(offer).then(async () => {
      const answer = await pc.createAnswer()
      await pc.setLocalDescription(answer)
      wsService.send('webrtc_answer', {
        targetUserId: sourceUserId,
        answer: { type: answer.type, sdp: answer.sdp }
      })
    }).catch(e => console.error('[语音] 处理 Offer 失败:', e))
  }

  onAnswer = (data: any) => {
    const sourceUserId = data.sourceUserId as number
    const pc = peers.get(sourceUserId)
    if (!pc) return
    const answer = new RTCSessionDescription(data.answer)
    pc.setRemoteDescription(answer).catch(e => console.error('[语音] 处理 Answer 失败:', e))
  }

  onCandidate = (data: any) => {
    const sourceUserId = data.sourceUserId as number
    const pc = peers.get(sourceUserId)
    if (!pc) return
    const candidate = new RTCIceCandidate(data.candidate)
    pc.addIceCandidate(candidate).catch(e => console.error('[语音] 添加 Candidate 失败:', e))
  }

  onPlayerJoinHandler = (data: any) => {
    const newUserId = data.userId as number
    if (newUserId === props.currentUserId || !enabled.value) return
    if (!peers.has(newUserId)) {
      remoteAudios.value = [...remoteAudios.value, { userId: newUserId }]
      if (props.currentUserId < newUserId) {
        initiateConnection(newUserId)
      }
    }
  }

  wsService.on('webrtc_offer', onOffer)
  wsService.on('webrtc_answer', onAnswer)
  wsService.on('webrtc_candidate', onCandidate)
  wsService.on('player_join', onPlayerJoinHandler)
}

function unregisterSignalHandlers() {
  if (onOffer) wsService.off('webrtc_offer', onOffer)
  if (onAnswer) wsService.off('webrtc_answer', onAnswer)
  if (onCandidate) wsService.off('webrtc_candidate', onCandidate)
  if (onPlayerJoinHandler) wsService.off('player_join', onPlayerJoinHandler)
}

// ========== 切换语音 ==========
async function handleToggle() {
  if (!enabled.value) {
    // 开启语音
    const ok = await initLocalStream()
    if (!ok) return
    enabled.value = true
    muted.value = false
    registerSignalHandlers()
    connectToAllPeers()
  } else {
    // 关闭语音
    enabled.value = false
    muted.value = false
    unregisterSignalHandlers()
    cleanupAll()
  }
}

// ========== 监听 mute 状态 ==========
watch(muted, (val) => {
  if (localStream.value) {
    localStream.value.getAudioTracks().forEach(t => {
      t.enabled = !val
    })
  }
})

// ========== 语音音量调节 ==========
function onVoiceVolumeChange(val: number) {
  remoteAudioEls.forEach((el) => {
    el.volume = val / 100
  })
}

// ========== 生命周期 ==========
onUnmounted(() => {
  unregisterSignalHandlers()
  cleanupAll()
})
</script>

<style scoped>
.voice-chat {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.volume-control {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.volume-control .vol-icon {
  font-size: 14px;
}

.voice-chat.active .el-button--primary {
  background: #4caf50;
  border-color: #4caf50;
}

.voice-peers-count {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: #888;
  cursor: pointer;
  padding: 3px 10px;
  background: rgba(255,255,255,0.06);
  border-radius: 12px;
  transition: all .2s;
}
.voice-peers-count:hover {
  background: rgba(255,255,255,0.1);
  color: #fff;
}
.voice-peers-count.has {
  color: #4caf50;
  background: rgba(76, 175, 80, 0.15);
}
.voice-peers-count .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #888;
}
.voice-peers-count.has .dot {
  background: #4caf50;
  box-shadow: 0 0 4px rgba(76, 175, 80, 0.6);
}

.voice-member-header {
  font-size: 12px;
  color: #888;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px solid rgba(255,255,255,0.06);
}

.voice-peer-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  max-height: 200px;
  overflow-y: auto;
}

.voice-peer-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #eaeaea;
}
.voice-peer-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.voice-peer-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #555;
  transition: background 0.15s;
  flex-shrink: 0;
}
.voice-peer-dot.speaking {
  background: #4caf50;
  box-shadow: 0 0 6px rgba(76, 175, 80, 0.5);
}

.voice-empty {
  font-size: 12px;
  color: #666;
  text-align: center;
  padding: 12px 0;
}
</style>