<template>
  <div class="room-detail">
    <NavBar />

    <main class="main-content">
      <!-- 房间信息头部 -->
      <div class="room-header">
        <div class="room-info">
          <h1>{{ roomDetail?.roomName }}</h1>
          <div class="room-meta">
            <span class="room-no">房间号：{{ roomDetail?.roomNo }}</span>
            <span class="room-status" :class="statusClass">{{ statusText }}</span>
            <span class="room-script">{{ roomDetail?.scriptName }}</span>
            <span v-if="!isWaiting" class="room-stage">当前阶段：{{ stageText }}</span>
          </div>
        </div>
        <div class="room-actions">
          <template v-if="isWaiting">
            <el-button v-if="isHost" type="primary" @click="handleStartGame" :disabled="!allReady">
              开始游戏
            </el-button>
            <el-button v-if="isHost" type="danger" plain @click="handleDismissRoom">解散房间</el-button>
            <el-button v-if="!isHost" type="primary" plain @click="handleToggleReady">
              {{ isReady ? '取消准备' : '准备' }}
            </el-button>
          </template>
          <el-button v-if="isWaiting || gameEnded || roomDetail?.roomStatus === 2" type="danger" plain
            @click="handleLeaveRoom">退出房间</el-button>
        </div>
      </div>

      <!-- ============================================================ -->
      <!-- AI 主持人控制面板 -->
      <!-- ============================================================ -->
      <div v-if="!isWaiting" class="dm-control-panel">
        <div class="dm-control-left">
          <span class="dm-icon"><el-icon>
              <Cpu />
            </el-icon></span>
          <span class="dm-title">AI 主持人</span>
          <span class="dm-status" :class="{ active: isDmRunning, enabled: isDmEnabled && !isDmRunning }">
            {{ isDmRunning ? '运行中' : isDmEnabled ? '已就绪' : '未开启' }}
          </span>
        </div>
        <div class="dm-control-right">
          <template v-if="!isDmEnabled">
            <el-button type="primary" size="small" @click="handleInitDm">
              <el-icon>
                <MagicStick />
              </el-icon>
              开启 AI 主持人
            </el-button>
          </template>
          <template v-else>
            <el-button v-if="!isDmRunning" type="success" size="small" @click="handleStartDm">
              <el-icon>
                <VideoPlay />
              </el-icon>
              开始自动运行
            </el-button>
            <el-button v-else type="danger" size="small" @click="handleStopDm">
              <el-icon>
                <VideoPause />
              </el-icon>
              停止运行
            </el-button>
            <el-button size="small" text @click="dmLogs = []">
              清空日志
            </el-button>
          </template>
        </div>
      </div>

      <!-- 投票弹窗 -->
      <VotingDialog v-model="showVotingDialog" :room-id="roomId" :players="roomDetail?.players || []"
        :current-user-id="currentUserId" :get-role-name="getPlayerRoleName" @vote-submitted="handleVoteSubmitted"
        @vote-closed="handleVoteClosed" />

      <!-- 房间用户引导组件 -->
      <RoomUserGuide :game-started="isGameStarted" />

      <!-- DM 日志 -->
      <div v-if="isDmEnabled && dmLogs.length > 0" class="dm-log-container">
        <div v-for="(log, index) in dmLogs" :key="index" class="dm-log-item">
          {{ log }}
        </div>
      </div>

      <!-- ============================================================ -->
      <!-- 选角色界面 -->
      <!-- ============================================================ -->
      <RoleSelect v-if="!isWaiting && roomDetail?.currentStage === 'selecting'" :room-id="roomId"
        :players="roomDetail?.players || []" :current-user-id="currentUserId"
        :current-stage="roomDetail?.currentStage || ''" :stage-ready-map="stageReadyMap"
        @role-selected="handleRoleSelectedEvent" @stage-change="handleStageChange" @ready="handleStageReady" />

      <!-- ============================================================ -->
      <!-- 阶段进度栏 -->
      <!-- ============================================================ -->
      <div v-if="!isWaiting && !gameEnded && currentStage !== 'review'" class="stage-progress-bar">
        <div class="stage-progress-left">
          <span class="stage-label">
            <el-icon>
              <Flag />
            </el-icon>
            当前阶段：{{ stageText }}
          </span>
          <span class="stage-status-text">{{ stageStatusText }}</span>
        </div>
        <div class="stage-progress-center">
          <div class="progress-track">
            <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
          </div>
          <span class="progress-text">{{ stageReadyCount }}/{{ stageTotalCount }}</span>
        </div>
        <div class="stage-progress-right">
          <el-button v-if="!isStageReady" type="primary" size="small"
            :disabled="isStageReadyBtnDisabled || readyLoading" :loading="readyLoading" @click="handleStageReady"
            class="stage-ready-btn">
            <el-icon v-if="!readyLoading">
              <Check />
            </el-icon>
            {{ readyLoading ? '推进中...' : stageReadyButtonText }}
          </el-button>
          <span v-else class="stage-all-ready">
            <el-icon>
              <Loading />
            </el-icon>
            全部已就绪，即将推进...
          </span>
        </div>
      </div>

      <!-- ============================================================ -->
      <!-- 游戏主区域：左侧玩家列表 + 右侧聊天/剧本/私有线索 -->
      <!-- ============================================================ -->
      <div v-if="!isWaiting && roomDetail?.currentStage !== 'selecting'" class="game-layout">
        <!-- 左侧：玩家列表 -->
        <div class="player-list-sidebar">
          <div class="player-list-header">玩家列表</div>
          <div class="player-list-scroll">
            <!-- 大厅 -->
            <div class="player-item" :class="{ active: currentChatTarget === 'lobby' }" @click="switchToLobby">
              <div class="player-avatar-wrapper">
                <el-avatar :size="40" class="lobby-avatar">
                  <el-icon>
                    <ChatDotRound />
                  </el-icon>
                </el-avatar>
              </div>
              <div class="player-item-info">
                <span class="player-item-name">大厅</span>
                <span class="player-item-status">公聊频道</span>
              </div>
            </div>

            <!-- 玩家列表 -->
            <div v-for="player in roomDetail?.players" :key="player.userId" class="player-item"
              :class="{ active: currentChatTarget === player.userId }" @click="switchToPlayer(player.userId)">
              <div class="player-avatar-wrapper">
                <el-avatar :size="40" :src="getPlayerAvatar(player)">
                  {{ getPlayerDisplayName(player).charAt(0) || '?' }}
                </el-avatar>
                <span class="online-dot"></span>
                <span v-if="player.isHost === 1" class="host-badge-avatar">房主</span>
                <span v-if="player.userId === currentUserId" class="self-badge">我</span>
                <!-- 阶段就绪状态标识 -->
                <span v-if="player.userId !== currentUserId && stageReadyMap.get(player.userId)" class="ready-dot">
                  <el-icon>
                    <Check />
                  </el-icon>
                </span>
              </div>
              <div class="player-item-info">
                <span class="player-item-name">
                  {{ getPlayerDisplayName(player) }}
                  <span v-if="isGameStarted && player.roleId" class="role-badge">{{ getPlayerRoleName(player) }}</span>
                </span>
                <span class="player-item-status">
                  <template v-if="player.userId === currentUserId">
                    {{ isStageReady ? '✅ 已就绪' : '⏳ 未就绪' }}
                  </template>
                  <template v-else>
                    {{ stageReadyMap.get(player.userId) ? '✅ 已就绪' : '⏳ 未就绪' }}
                  </template>
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- ============================================================ -->
        <!-- 右侧：聊天 / 剧本 / 私有线索 -->
        <!-- ============================================================ -->
        <div class="chat-area">
          <div class="chat-header">
            <span class="chat-title">
              {{ currentChatTitle }}
              <span v-if="isCurrentUserSelf" class="self-tag">（我的内容）</span>
            </span>
            <span class="chat-type">{{ isCurrentUserSelf ? (currentTab === 'script' ? '剧本' : '私有线索') : currentChatType
            }}</span>
          </div>

          <!-- ========================================================== -->
          <!-- 点击自己 → 展示 Tab 切换（剧本 / 私有线索 / 答题） -->
          <div v-if="isCurrentUserSelf" class="self-content-wrapper">
            <!-- Tab 切换 -->
            <div class="self-tabs">
              <span class="self-tab" :class="{ active: currentTab === 'script' }" @click="switchToScriptTab">
                <el-icon>
                  <Notebook />
                </el-icon> 我的剧本
              </span>
              <span class="self-tab" :class="{ active: currentTab === 'clues' }" @click="currentTab = 'clues'">
                <el-icon>
                  <Collection />
                </el-icon> 我的线索
                <span v-if="privateClues.length > 0" class="tab-badge">{{ privateClues.length }}</span>
              </span>
              <span class="self-tab" :class="{ active: currentTab === 'questions' }" @click="currentTab = 'questions'">
                <el-icon>
                  <EditPen />
                </el-icon> 答题
              </span>
            </div>

            <!-- 剧本内容 -->
            <div v-if="currentTab === 'script'" class="script-content">
              <div class="script-header">
                <h2>{{ myScript.title }}</h2>
                <span class="role-name">
                  <el-icon>
                    <User />
                  </el-icon>
                  {{ myScript.roleName }}
                </span>
              </div>

              <div class="script-section">
                <div class="section-title">
                  <el-icon>
                    <Document />
                  </el-icon>
                  背景故事
                </div>
                <p class="section-content">{{ myScript.background }}</p>
              </div>

              <div class="script-section">
                <div class="section-title">
                  <el-icon>
                    <Reading />
                  </el-icon>
                  章节
                </div>
                <div v-for="chapter in myScript.chapters" :key="chapter.chapter" class="chapter-item"
                  :class="{ locked: !chapter.isUnlocked }">
                  <div class="chapter-header">
                    <span class="chapter-num">第 {{ chapter.chapter }} 章</span>
                    <span class="chapter-title">{{ chapter.title }}</span>
                    <span v-if="!chapter.isUnlocked" class="lock-badge">
                      <el-icon>
                        <Lock />
                      </el-icon> 待解锁
                    </span>
                    <span v-else class="unlock-badge">
                      <el-icon>
                        <Check />
                      </el-icon> 已解锁
                    </span>
                  </div>
                  <div v-if="chapter.isUnlocked" class="chapter-content">
                    {{ chapter.content }}
                  </div>
                  <div v-else class="chapter-locked">
                    <el-icon>
                      <Lock />
                    </el-icon>
                    当前阶段暂未解锁，请推进游戏进程
                  </div>
                </div>
              </div>

              <div class="script-section">
                <div class="section-title">
                  <el-icon>
                    <Lock />
                  </el-icon>
                  私人信息
                </div>
                <div v-for="info in myScript.privateInfo" :key="info.label" class="info-item"
                  :class="{ locked: !info.isUnlocked }">
                  <div class="info-header">
                    <span class="info-label">{{ info.label }}</span>
                    <span v-if="!info.isUnlocked" class="lock-badge">
                      <el-icon>
                        <Lock />
                      </el-icon> 待解锁
                    </span>
                    <span v-else class="unlock-badge">
                      <el-icon>
                        <Check />
                      </el-icon> 已解锁
                    </span>
                  </div>
                  <div v-if="info.isUnlocked" class="info-content">
                    {{ info.content }}
                  </div>
                  <div v-else class="info-locked">
                    <el-icon>
                      <Lock />
                    </el-icon>
                    该信息将在 {{ getUnlockStageText(info.unlockStage) }} 阶段解锁
                  </div>
                </div>
              </div>

              <div class="script-footer">
                <el-alert :title="`当前阶段：${stageText}，已解锁内容已展示`" type="info" show-icon :closable="false" />
              </div>
            </div>

            <!-- 私有线索内容 -->
            <div v-else-if="currentTab === 'clues'" class="private-clues-content">
              <div v-if="privateClues.length === 0" class="empty-clues">
                <el-icon>
                  <Search />
                </el-icon>
                <span>暂无私有线索，去搜证获取吧</span>
              </div>
              <div v-for="(clue, index) in privateClues" :key="index" class="private-clue-card">
                <div class="clue-header">
                  <span class="clue-icon"><el-icon>
                      <Lock />
                    </el-icon></span>
                  <span class="clue-name">{{ clue.name }}</span>
                  <span class="clue-time">{{ clue.time }}</span>
                </div>
                <div class="clue-body">
                  <p class="clue-desc">{{ clue.description }}</p>
                  <span v-if="clue.location" class="clue-location">
                    <el-icon>
                      <Location />
                    </el-icon>
                    {{ clue.location }}
                  </span>
                </div>
                <div class="clue-actions">
                  <el-button size="small" type="primary" plain @click="handlePublicClue(index)">
                    <el-icon>
                      <Share />
                    </el-icon>
                    公开此线索
                  </el-button>
                </div>
              </div>
            </div>

            <!-- 答题内容 -->
            <div v-else-if="currentTab === 'questions'" class="questions-content">
              <QuestionPanel :script-id="roomDetail?.scriptId || 0" :role-id="getMyRoleId()" :room-id="roomId"
                :visible="currentTab === 'questions'" @question-answered="handleQuestionAnswered" />
            </div>
          </div>

          <!-- ========================================================== -->
          <!-- 点击其他人/大厅 → 聊天 -->
          <!-- ========================================================== -->
          <template v-else>
            <div class="chat-messages" ref="messagesRef" @scroll="handleScroll">
              <div v-for="msg in currentMessages" :key="msg.msgId" class="chat-message" :class="{ self: msg.isSelf }">
                <div class="message-bubble">
                  <span class="message-sender">{{ msg.senderName }}</span>
                  <span class="message-content">{{ msg.content }}</span>
                  <span class="message-time">{{ formatTime(msg.sendTime) }}</span>
                </div>
              </div>
              <div v-if="currentMessages.length === 0" class="empty-chat">
                <el-icon>
                  <ChatLineSquare />
                </el-icon>
                <span>暂无消息，开始聊天吧</span>
              </div>
            </div>

            <div class="chat-input-area">
              <el-input v-model="inputMessage" placeholder="输入消息..." @keyup.enter="sendMessage" size="large"
                class="chat-input">
                <template #append>
                  <el-button type="primary" @click="sendMessage">发送</el-button>
                </template>
              </el-input>
            </div>
          </template>
        </div>
      </div>

      <!-- 等待中显示玩家列表 -->
      <div v-else-if="isWaiting" class="players-section">
        <h3>玩家列表（{{ roomDetail?.currentPlayer }}/{{ roomDetail?.playerCount }}）</h3>
        <div class="players-grid">
          <div v-for="player in roomDetail?.players" :key="player.userId" class="player-card"
            :class="{ ready: player.isReady === 1, host: player.isHost === 1 }">
            <el-avatar :size="56" :src="player.avatar || ''">
              {{ player.nickname?.charAt(0) || '?' }}
            </el-avatar>
            <div class="player-info">
              <span class="player-name">{{ player.nickname }}</span>
              <span class="player-status">
                <span v-if="player.isHost === 1" class="badge host">房主</span>
                <span v-if="player.isReady === 1" class="badge ready">已准备</span>
                <span v-else class="badge unready">未准备</span>
              </span>
            </div>
            <div class="player-actions" v-if="isHost && isWaiting && player.userId !== currentUserId">
              <el-button size="small" type="danger" plain @click="handleKickPlayer(player.userId)">踢出</el-button>
              <el-button size="small" plain @click="handleTransferHost(player.userId)">转让房主</el-button>
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- 语音悬浮球（可拖动） -->
    <div v-show="!isWaiting" class="ctrl-float voice-btn" :style="voiceFloatStyle" @mousedown.prevent="startVoiceDrag"
      @click="handleVoiceClick">
      <div class="ctrl-float-ring"></div>
      <div class="ctrl-float-ring2"></div>
      <div class="ctrl-float-icon">{{ voiceCollapsed ? '🎤' : '✕' }}</div>
      <Transition name="ctrl-panel">
        <div v-show="!voiceCollapsed" class="ctrl-panel voice-panel">
          <VoiceChat :room-id="roomId" :current-user-id="currentUserId" :players="roomDetail?.players || []" />
        </div>
      </Transition>
    </div>

    <!-- BGM悬浮球（可拖动） -->
    <div v-show="!isWaiting" class="ctrl-float bgm-btn" :style="bgmFloatStyle" @mousedown.prevent="startBgmDrag"
      @click="handleBgmClick">
      <div class="ctrl-float-ring"></div>
      <div class="ctrl-float-ring2"></div>
      <div class="ctrl-float-icon">{{ bgmCollapsed ? (bgmEnabled ? '🎵' : '🔇') : '✕' }}</div>
      <Transition name="ctrl-panel">
        <div v-show="!bgmCollapsed" class="ctrl-panel bgm-panel">
          <div class="ctrl-panel-title">🎵 背景音乐</div>
          <audio ref="audioPlayer" loop preload="auto" @play="playing = true" @pause="playing = false" />
          <div class="ctrl-panel-info">{{ currentBgm ? currentBgm.bgmName : '暂无BGM' }}</div>
          <div class="ctrl-panel-slider">
            <span>🔊</span>
            <el-slider v-model="bgmVolume" size="small" :min="0" :max="100" style="flex:1" @input="onBgmVolumeChange" />
          </div>
          <el-button size="small" :type="bgmEnabled ? 'primary' : 'info'" @click="handleToggleEnabled">
            {{ bgmEnabled ? '关闭BGM' : '开启BGM' }}
          </el-button>
        </div>
      </Transition>
    </div>
  </div>
  <!-- 全局笔记面板 -->
  <GlobalNotes />
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter, useRoute, onBeforeRouteLeave } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ChatDotRound,
  ChatLineSquare,
  Search,
  Lock,
  Unlock,
  Share,
  Notebook,
  Collection,
  Document,
  Location,
  User,
  Reading,
  Check,
  Flag,
  Loading,
  MagicStick,
  VideoPlay,
  VideoPause,
  Cpu,
  ArrowDown
} from '@element-plus/icons-vue'
import NavBar from '@/components/NavBar.vue'
import {
  getRoomDetail,
  toggleReady,
  startGame,
  dismissRoom,
  leaveRoom,
  kickPlayer,
  transferHost,
  advanceAct,
  stageReady,  // ✅ 新增
  type RoomDetailVO
} from '@/api/room'

// ========== ✅ 新增：引入 WebSocket 服务 ==========
import wsService from '@/services/websocket'
import type {
  PlayerJoinData,
  PlayerLeaveData,
  PlayerReadyData,
  HostTransferData,
  GameStartData,
  SystemNoticeData
} from '@/services/websocket'
import { getUserScript, type RoleScriptVO } from '@/api/script'
import { getAllClues, openClue } from '@/api/clue'
// ========== DM 主持人智能体 ==========
import { initDmAgent, startGameWithDm } from '@/api/dm'
import RoleSelect from '@/components/RoleSelect.vue'
import VotingDialog from '@/components/game/VotingDialog.vue'
import { startVoting, endVoting, getVoteResults, getReview } from '@/api/dm'
import QuestionPanel from '@/components/game/QuestionPanel.vue'
import { v4 as uuidv4 } from 'uuid'
// 在 import 区域添加
// RoomDetail.vue
import {
  getLatestPublicChat,
  getPublicHistoryChat,
  getLatestPrivateChat,
  getPrivateHistoryChat,
  type ChatMsgDTO,
  type ChatPageResp,
  type ApiResp
} from '@/api/chat'
import type { ChatSendPayload, WsChatPushData } from '@/services/websocket'
import { useBgm } from '@/composables/useBgm'
import { getRoomState, getScriptBgmList, type StageBgm } from '@/api/bgm'
import VoiceChat from '@/components/game/VoiceChat.vue'
import RoomUserGuide from '@/components/RoomUserGuide.vue'
import GlobalNotes from '@/components/GlobalNotes.vue'

const router = useRouter()
const route = useRoute()
const roomId = route.params.roomId as string

// ============================================================
// 状态
// ============================================================
const loading = ref(false)
const roomDetail = ref<RoomDetailVO | null>(null)
const currentUserId = ref(Number(localStorage.getItem('userId')) || 0)
const inputMessage = ref('')
const messagesRef = ref<HTMLElement | null>(null)
const showAllPublicClues = ref(false)

// BGM
const audioPlayer = ref<HTMLAudioElement>()
const bgmVolume = ref(70)
const {
  currentBgm, playing, bgmEnabled,
  setAudioEl, toggleEnabled: handleToggleEnabled,
  bindWs, unbindWs, bgmList
} = useBgm()

const voiceCollapsed = ref(true)
const bgmCollapsed = ref(true)

const voiceFloatPos = ref({ x: 24, y: window.innerHeight / 2 - 120 })
const bgmFloatPos = ref({ x: 24, y: window.innerHeight / 2 + 80 })
const voiceFloatStyle = computed(() => ({
  position: 'fixed' as const,
  left: `${voiceFloatPos.value.x}px`,
  top: `${voiceFloatPos.value.y}px`,
  zIndex: 100001,
}))
const bgmFloatStyle = computed(() => ({
  position: 'fixed' as const,
  left: `${bgmFloatPos.value.x}px`,
  top: `${bgmFloatPos.value.y}px`,
  zIndex: 100001,
}))
let dragType: 'voice' | 'bgm' | null = null
let dragOffset = { x: 0, y: 0 }
const startVoiceDrag = (e: MouseEvent) => {
  if ((e.target as HTMLElement).closest('.ctrl-panel')) return
  isDragging = true
  dragType = 'voice'
  dragOffset = { x: e.clientX - voiceFloatPos.value.x, y: e.clientY - voiceFloatPos.value.y }
  document.addEventListener('mousemove', onCtrlDrag)
  document.addEventListener('mouseup', endCtrlDrag)
}
const startBgmDrag = (e: MouseEvent) => {
  if ((e.target as HTMLElement).closest('.ctrl-panel')) return
  isDragging = true
  dragType = 'bgm'
  dragOffset = { x: e.clientX - bgmFloatPos.value.x, y: e.clientY - bgmFloatPos.value.y }
  document.addEventListener('mousemove', onCtrlDrag)
  document.addEventListener('mouseup', endCtrlDrag)
}
const onCtrlDrag = (e: MouseEvent) => {
  if (!dragType) return
  const mw = window.innerWidth - 56
  const mh = window.innerHeight - 56
  if (dragType === 'voice') {
    voiceFloatPos.value = {
      x: Math.max(0, Math.min(e.clientX - dragOffset.x, mw)),
      y: Math.max(0, Math.min(e.clientY - dragOffset.y, mh)),
    }
  } else {
    bgmFloatPos.value = {
      x: Math.max(0, Math.min(e.clientX - dragOffset.x, mw)),
      y: Math.max(0, Math.min(e.clientY - dragOffset.y, mh)),
    }
  }
}
let isDragging = false
const endCtrlDrag = () => {
  isDragging = false
  dragType = null
  document.removeEventListener('mousemove', onCtrlDrag)
  document.removeEventListener('mouseup', endCtrlDrag)
}
const handleVoiceClick = () => {
  if (!isDragging) voiceCollapsed.value = !voiceCollapsed.value
}
const handleBgmClick = () => {
  if (!isDragging) bgmCollapsed.value = !bgmCollapsed.value
}

function onBgmVolumeChange(val: number) {
  if (audioPlayer.value) {
    audioPlayer.value.volume = val / 100
  }
}

async function loadBgmForCurrentAct() {
  if (!roomId) return
  try {
    let scriptId = 0
    let currentAct = 0
    const stateRes = await getRoomState(roomId) as any
    console.log('[BGM] 房间状态:', stateRes)
    if (stateRes.code === 200 && stateRes.data) {
      scriptId = stateRes.data.scriptId || 0
      currentAct = stateRes.data.currentAct || 0
    }
    if (!scriptId && roomDetail.value?.scriptId) {
      scriptId = Number(roomDetail.value.scriptId)
    }
    if (!currentAct) currentAct = 1
    console.log('[BGM] 当前幕数(act):', currentAct)

    if (scriptId > 0) {
      console.log('[BGM] 加载BGM: scriptId=' + scriptId + ', currentAct=' + currentAct)
      const allRes = await getScriptBgmList(scriptId) as any
      if (allRes.code === 200 && allRes.data?.length) {
        // 如果后端按幕分配了BGM，按currentAct取对应索引的BGM；否则播第一首
        const idx = Math.min(currentAct - 1, allRes.data.length - 1)
        currentBgm.value = allRes.data[idx]
        bgmList.value = allRes.data
        if (audioPlayer.value) {
          audioPlayer.value.src = allRes.data[idx].bgmUrl
          audioPlayer.value.volume = bgmVolume.value / 100
          // 不设 playing=true，交由 @play 事件处理；play() 被浏览器拦截时靠 resumeBgm 恢复
          audioPlayer.value.play().catch(() => { })
        }
      } else {
        console.log('[BGM] 剧本无BGM, code=' + allRes.code + ', len=' + (allRes.data?.length || 0))
      }
    } else {
      console.log('[BGM] 无法获取: scriptId=' + scriptId + ', currentAct=' + currentAct)
    }
  } catch (e) { console.error('[BGM] 加载失败:', e) }
}

// 判断游戏是否已开始
const isGameStarted = computed(() => {
  return roomDetail.value?.roomStatus === 1
})

// // 获取玩家显示名称
// const getPlayerDisplayName = (player: any) => {
//   // 游戏已开始且玩家已分配角色 → 显示角色名
//   if (isGameStarted.value && player.roleId && player.roleName) {
//     return player.roleName
//   }
//   // 否则显示用户昵称
//   return player.nickname || '玩家'
// }
const getPlayerDisplayName = (player: any) => {
  return player.nickname || '玩家'
}

const getPlayerStatus = (player: any) => {
  if (isGameStarted.value && player.roleId) {
    return `🎭 ${player.roleName || '已分配角色'}`
  }
  return stageReadyMap.value?.get(player.userId) ? '✅ 已就绪' : '⏳ 未就绪'
}

// 获取玩家头像
const getPlayerAvatar = (player: any) => {
  // 游戏已开始且玩家已分配角色且有角色头像 → 可以显示角色头像
  // 目前角色没有独立头像字段，统一用用户头像
  return player.avatar || ''
}

// 获取玩家角色名（用于副标签）
const getPlayerRoleName = (player: any) => {
  if (player.roleId && player.roleName) {
    return `🎭 ${player.roleName}`
  }
  return ''
}

const handleRoleSelected = (data: any) => {
  console.log('[房间] 角色已选', data)
  if (roomDetail.value?.players) {
    const player = roomDetail.value.players.find(p => p.userId === data.userId)
    if (player) {
      player.roleId = data.roleId
    }
  }
  loadRoomDetail()
}

const handleRoleUnselected = (data: any) => {
  console.log('[房间] 角色取消', data)
  if (roomDetail.value?.players) {
    const player = roomDetail.value.players.find(p => p.userId === data.userId)
    if (player) {
      player.roleId = null
    }
  }
  loadRoomDetail()
}

const handleRoleSelectedEvent = () => {
  loadRoomDetail()
}

const handleStageChange = (stage: string) => {
  if (stage === 'reading' && roomDetail.value) {
    ElMessage.success('所有玩家已选完角色，进入游戏！')
    loadRoomDetail()  // 刷新房间详情，从后端拿最新状态
    initStageReady()
  }
}

const switchToScriptTab = () => {
  currentTab.value = 'script'
  if (!myScript.value.title) {
    loadMyScript()
  }
}
const formatTime = (isoString: string): string => {
  const date = new Date(isoString)
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}


// ============================================================
// 投票状态
// ============================================================
const showVotingDialog = ref(false)

// ============================================================
// 当前 Tab：'script' | 'clues'
// ============================================================
const currentTab = ref<'script' | 'clues' | 'questions'>('script')

// ============================================================
// DM 主持人状态
// ============================================================
const isDmEnabled = ref(false)  // DM 是否开启
const isDmRunning = ref(false)  // DM 是否正在运行
const dmEventSource = ref<EventSource | null>(null)
const dmLogs = ref<string[]>([])  // DM 日志
const gameEnded = ref(false)  // 游戏是否已结束
// ============================================================
// 阶段就绪状态
// ============================================================
const stageReadyMap = ref<Map<number, boolean>>(new Map())
const readyLoading = ref(false)

const isStageReady = computed(() => {
  return stageReadyMap.value.get(currentUserId.value) || false
})

const stageReadyCount = computed(() => {
  if (!roomDetail.value?.players) return 0
  return roomDetail.value.players.filter(p => stageReadyMap.value.get(p.userId)).length
})

const stageTotalCount = computed(() => {
  return roomDetail.value?.players?.length || 0
})

const progressPercent = computed(() => {
  if (stageTotalCount.value === 0) return 0
  return Math.round((stageReadyCount.value / stageTotalCount.value) * 100)
})

const stageStatusText = computed(() => {
  if (stageReadyCount.value === stageTotalCount.value && stageTotalCount.value > 0) {
    return '✅ 全部已就绪'
  }
  return `⏳ ${stageReadyCount.value}/${stageTotalCount.value} 已就绪`
})

const stageReadyButtonText = computed(() => {
  const stageMap: Record<string, string> = {
    selecting: '准备就绪',
    reading: '我已读完',
    discussion: '准备就绪',
    searching: '搜证完毕',
    voting: '我已投票',
    result: '确认结束'
  }
  return stageMap[currentStage.value] || '准备就绪'
})

const isStageReadyBtnDisabled = computed(() => {
  if (currentStage.value === 'selecting') {
    const myPlayer = roomDetail.value?.players?.find(p => p.userId === currentUserId.value)
    return !myPlayer?.roleId
  }
  return false
})

// ============================================================
// DM 主持人智能体方法
// ============================================================

/** 初始化 DM */
const handleInitDm = async () => {
  try {
    await ElMessageBox.confirm(
      '开启 AI 主持人后，将自动推进游戏流程、发放提示、管理投票等。确定开启吗？',
      '开启 AI 主持人',
      { confirmButtonText: '确定开启', cancelButtonText: '取消', type: 'info' }
    )

    const scriptId = roomDetail.value?.scriptId
    if (!scriptId) {
      ElMessage.error('未找到剧本信息')
      return
    }

    await initDmAgent({ roomId, scriptId })
    isDmEnabled.value = true
    ElMessage.success('AI 主持人已初始化')
  } catch (error) {
    if (error !== 'cancel') {
      console.error('初始化 DM 失败', error)
      ElMessage.error('初始化失败')
    }
  }
}

/** 开始 DM 自动运行 */
const handleStartDm = async () => {
  if (!isDmEnabled.value) {
    ElMessage.warning('请先初始化 AI 主持人')
    return
  }

  if (isDmRunning.value) {
    ElMessage.warning('AI 主持人已在运行中')
    return
  }

  const scriptId = roomDetail.value?.scriptId
  if (!scriptId) {
    ElMessage.error('未找到剧本信息')
    return
  }

  try {
    isDmRunning.value = true
    dmLogs.value.push(`[${getCurrentTime()}]  AI 主持人已启动`)

    // 使用 SSE 连接
    const eventSource = startGameWithDm(roomId, scriptId)
    dmEventSource.value = eventSource

    eventSource.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data)
        handleDmEvent(data)
      } catch (e) {
        console.warn('解析 DM 事件失败', e)
      }
    }

    eventSource.onerror = (error) => {
      console.error('DM SSE 连接错误', error)
      eventSource.close()

      // 尝试重连
      if (isDmRunning.value) {
        setTimeout(() => {
          handleStartDm()
        }, 5000)
        dmLogs.value.push(`[${getCurrentTime()}] ❌ AI 主持人连接断开，5秒后重连`)
      }
    }

  } catch (error) {
    console.error('启动 DM 失败', error)
    isDmRunning.value = false
    ElMessage.error('启动失败')
  }
}

/** 停止 DM */
const handleStopDm = () => {
  if (dmEventSource.value) {
    dmEventSource.value.close()
    dmEventSource.value = null
  }
  isDmRunning.value = false
  dmLogs.value.push(`[${getCurrentTime()}] ⏹️ AI 主持人已停止`)
  ElMessage.info('AI 主持人已停止')
}

/** 处理 DM 事件 */
const handleDmEvent = (data: any) => {
  const { action, reason, result } = data

  // 记录日志
  const logMsg = `[${getCurrentTime()}] 📋 ${action}: ${reason}`
  dmLogs.value.push(logMsg)

  // 如果有结果，也记录
  if (result) {
    dmLogs.value.push(`[${getCurrentTime()}] ✅ ${result}`)
  }

  // 根据 action 更新房间状态
  switch (action) {
    case 'advance_act':
      // 阶段推进 - 刷新房间详情
      loadRoomDetail()
      ElMessage.info(`🎬 ${result}`)
      break
    case 'send_hint':
      ElMessage.info(`💡 ${result}`)
      break
    case 'start_voting':
      ElMessage.info('🗳️ 投票已开启')
      break
    case 'end_voting':
      ElMessage.info('🗳️ 投票已结束')
      break
    case 'show_ending':
      ElMessage.info('📜 结局已揭晓')
      break
    case 'show_review':
      ElMessage.info('📋 复盘已发布')
      break
    case 'wait':
      // 等待玩家操作，不额外提示
      break
  }

  // 滚动日志到底部
  nextTick(() => {
    const logContainer = document.querySelector('.dm-log-container')
    if (logContainer) {
      logContainer.scrollTop = logContainer.scrollHeight
    }
  })
}

const showReviewDialog = async () => {
  try {
    const res = await getReview(roomDetail.value?.scriptId || 0)
    const data = (res as any).data
    if (!data) {
      ElMessage.warning('该剧本暂无复盘内容')
      return
    }

    ElMessageBox.alert(
      data || '该剧本暂无复盘内容',
      '游戏复盘',
      {
        confirmButtonText: '知道了',
        type: 'info'
      }
    )
  } catch (error) {
    ElMessage.error('获取复盘失败')
  }
}


const lobbyMessages = ref<ChatMsgDTO[]>([])
// 加载更多状态
const hasMorePublic = ref(false)
const earliestPublicMsgId = ref('')
const hasMorePrivateMap = ref<Map<number, boolean>>(new Map())
const earliestPrivateMsgIdMap = ref<Map<number, string>>(new Map())
const loadingMore = ref(false)

const privateMessages = ref<Map<number, ChatMsgDTO[]>>(new Map())
const currentChatTarget = ref<string | number>('lobby')

// ============================================================
// 剧本数据
// ============================================================

const myScript = ref<RoleScriptVO>({
  title: '',
  roleName: '',
  background: '',
  chapters: [],
  privateInfo: []
})

// 加载剧本
const loadMyScript = async () => {
  console.log('🔴 loadMyScript 被调用了！！！')
  try {
    console.log('[剧本] 开始加载，roomId:', roomId, 'userId:', currentUserId.value)
    const res = await getUserScript({
      roomId: roomId,
      userId: currentUserId.value
    })
    console.log('[剧本] 接口返回:', res)
    const data = (res as any).data || res
    myScript.value = {
      ...data,
      chapters: data.chapters.map((c: any) => ({
        ...c,
        isUnlocked: false  // 初始锁定，由 updateScriptUnlock 计算
      })),
      privateInfo: data.privateInfo.map((p: any) => ({
        ...p,
        isUnlocked: false
      }))
    }
    updateScriptUnlock()
  } catch (error) {
    console.error('[剧本] 加载失败:', error)
    ElMessage.error('加载剧本失败')
  }
}

// ============================================================
// 线索数据
// ============================================================
interface ClueItem {
  clueId: number
  name: string
  description: string
  location: string | null
  time: string
  source: string
  isPublic: boolean
  isNew?: boolean
}

// 初始化为空数组，由 loadClues 填充
const privateClues = ref<ClueItem[]>([])
const publicClues = ref<ClueItem[]>([])

// 获取当前场景对应的数字
const getSceneNumber = (stage: string): number => {
  const map: Record<string, number> = {
    waiting: 0,
    reading: 0,
    discussion: 1,
    searching: 2,
    voting: 3,
    result: 4
  }
  return map[stage] || 0
}

// 加载线索
const loadClues = async () => {
  const myPlayer = roomDetail.value?.players?.find(p => p.userId === currentUserId.value)
  if (!myPlayer?.roleId) {
    console.warn('用户尚未分配角色，无法加载线索')
    return
  }

  const scene = getSceneNumber(currentStage.value)
  try {
    const res = await getAllClues({
      roleId: myPlayer.roleId,
      scene: scene,
      roomId: roomId
    })

    const data = (res as any).data
    console.log('[线索] data:', data)

    if (Array.isArray(data)) {
      privateClues.value = data.map((c: any) => ({
        clueId: c.clueId,
        name: c.clueName,
        description: c.clueDescription,
        location: null,
        time: new Date().toLocaleTimeString(),
        source: c.isPublic === 1 ? '公开' : '私有',
        isPublic: c.isPublic === 1
      }))
      publicClues.value = []
      console.log('[线索] 加载成功，共', privateClues.value.length, '条')
    } else {
      console.warn('[线索] data 不是数组:', data)
    }
  } catch (error) {
    console.error('[线索] 加载异常:', error)
  }
}

// ============================================================
// 计算属性
// ============================================================
const isHost = computed(() => roomDetail.value?.hostId === currentUserId.value)

const isWaiting = computed(() => {
  const status = roomDetail.value?.roomStatus
  return status === 0 || status === null || status === undefined
})

const isReady = computed(() => {
  // 房主始终处于已准备状态
  if (isHost.value) return true
  if (!roomDetail.value?.players) return false
  const me = roomDetail.value.players.find(p => p.userId === currentUserId.value)
  return me?.isReady === 1
})

const allReady = computed(() => {
  if (!roomDetail.value?.players) return false
  return roomDetail.value.players.every(p => p.isReady === 1 || p.isHost === 1)
})

/** 强制房主处于已准备状态 */
const enforceHostReady = () => {
  if (!roomDetail.value?.players) return
  const hostId = roomDetail.value.hostId
  roomDetail.value.players.forEach(p => {
    if (p.userId === hostId) {
      p.isReady = 1
    }
  })
}

const statusText = computed(() => {
  const map: Record<number, string> = { 0: '等待中', 1: '游戏中', 2: '已结束' }
  return map[roomDetail.value?.roomStatus ?? 0] || '未知'
})

const statusClass = computed(() => {
  const map: Record<number, string> = { 0: 'waiting', 1: 'playing', 2: 'ended' }
  return map[roomDetail.value?.roomStatus ?? 0] || ''
})

const currentStage = computed(() => {
  return roomDetail.value?.currentStage || 'waiting'
})

const stageText = computed(() => {
  const map: Record<string, string> = {
    waiting: '等待开始',
    reading: '阅读剧本',
    discussion: '公聊讨论',
    searching: '搜证阶段',
    voting: '投票阶段',
    result: '复盘阶段',
    review: '复盘阶段'
  }
  return map[currentStage.value] || currentStage.value || ''
})

const currentChatTitle = computed(() => {
  if (currentChatTarget.value === 'lobby') return '大厅'
  const player = roomDetail.value?.players.find(p => p.userId === currentChatTarget.value)
  return player?.nickname || '未知玩家'
})

const currentChatType = computed(() => {
  if (isCurrentUserSelf.value) return currentTab.value === 'script' ? '剧本' : '私有线索'
  return currentChatTarget.value === 'lobby' ? '公聊' : '私聊'
})

const isCurrentUserSelf = computed(() => {
  return currentChatTarget.value === currentUserId.value
})

const currentMessages = computed(() => {
  if (currentChatTarget.value === 'lobby') {
    return lobbyMessages.value
  }
  const target = currentChatTarget.value as number
  return privateMessages.value.get(target) || []
})

const displayPublicClues = computed(() => {
  if (showAllPublicClues.value) {
    return publicClues.value
  }
  return publicClues.value.slice(0, 3)
})

// ============================================================
// 投票方法
// ============================================================

/** 处理投票开始 - 由 AI 或手动触发 */
const handleVotingStart = () => {
  showVotingDialog.value = true
}

/** 处理投票结束 */
const handleVotingEnd = async () => {
  showVotingDialog.value = false
  try {
    const res = await getVoteResults(roomId)
    const results = (res as any).data || []
    console.log('[投票结果]', results)

    // ✅ 投票结束，推进到 result 阶段
    await advanceAct(roomId)
    ElMessage.success('投票结束，进入复盘阶段')
  } catch (error) {
    console.error('获取投票结果失败', error)
  }
}

/** 投票提交成功 */
const handleVoteSubmitted = () => {
  // 可以在这里做额外处理，比如更新状态
}

/** 投票弹窗关闭 */
const handleVoteClosed = () => {
  // 如果投票还没结束，但用户主动关闭了弹窗
  // 可以忽略，AI 主持人会在投票结束时自动关闭
}

// ============================================================
// 答题相关方法
// ============================================================

/** 获取当前玩家的角色ID */
const getMyRoleId = (): number => {
  const player = roomDetail.value?.players?.find(p => p.userId === currentUserId.value)
  return player?.roleId || 0
}

/** 答题完成回调 */
const handleQuestionAnswered = (questionId: number, score: number) => {
  console.log(`[答题] 题目 ${questionId} 完成，得分 ${score}`)
  // 可以在这里更新统计数据或显示提示
}

// DM 欢迎消息处理
const handleWelcomeMessage = (data: any) => {
  console.log('[DM] 欢迎消息:', data)
  lobbyMessages.value.push({
    msgId: 'dm-welcome-' + Date.now(),
    senderRoleId: 0,
    senderName: '系统',
    content: data.message || '🎭 欢迎来到剧本杀！',
    sendTime: new Date().toLocaleString('zh-CN'),  // ✅ 用标准时间格式
    stageId: 0,
    msgType: 1,
    isSelf: false
  })
  scrollToBottom()
}

// DM 章节前景处理
const handleDmMessage = (data: any) => {
  console.log('[DM] 章节前景:', data)
  // ✅ 直接用 data.content，不是 data.content.content
  const content = data.content || ''
  lobbyMessages.value.push({
    msgId: 'dm-' + Date.now(),
    senderRoleId: 0,
    senderName: 'DM',
    content: `📖 第${data.stage || '?'}幕《${data.stageName || ''}》\n\n${content}`,
    sendTime: new Date().toLocaleString('zh-CN'),
    stageId: data.stage || 0,
    msgType: 1,
    isSelf: false
  })
  scrollToBottom()
  ElMessage.info(`第${data.stage || '?'}幕开始：${data.stageName || ''}`)
}

// DM思考中提示
const handleDmThinking = (data: any) => {
  console.log('[DM] 思考中:', data)
  lobbyMessages.value.push({
    msgId: 'dm-thinking-' + Date.now(),
    senderRoleId: 0,
    senderName: 'DM',
    content: `🤔 ${data.content || 'DM正在思考...'}`,
    sendTime: new Date().toLocaleString('zh-CN'),
    stageId: data.stage || 0,
    msgType: 1,
    isSelf: false
  })
  scrollToBottom()
}

// 复盘总结处理
const handleReview = (data: any) => {
  console.log('[DM] 复盘总结:', data)
  const content = data.aiSummary || data.message || '游戏复盘'
  lobbyMessages.value.push({
    msgId: 'dm-review-' + Date.now(),
    senderRoleId: 0,
    senderName: 'DM',
    content: `📋 游戏复盘\n\n` + content,
    sendTime: new Date().toLocaleString('zh-CN'),
    stageId: 99,
    msgType: 1,
    isSelf: false
  })
  scrollToBottom()

}
// 游戏结束处理
const handleGameEnded = (data: any) => {
  console.log('[Game] 游戏已结束:', data)
  gameEnded.value = true
  // 游戏结束后清除房间记录，防止"返回游戏"按钮出现
  localStorage.removeItem('currentRoomId')
  // 同步更新 roomDetail 状态，确保退出检测和 UI 正确响应
  if (roomDetail.value) {
    roomDetail.value.roomStatus = 2
    roomDetail.value.currentStage = 'review'
  }
  ElMessageBox.alert('游戏已结束，请查看复盘总结。', '游戏结束', {
    confirmButtonText: '知道了',
    type: 'success',
    center: true,
    callback: () => {
      // 玩家看完复盘后可自行退出
    }
  })
}

// ============================================================
// 剧本解锁逻辑
// ============================================================
const stageOrder = ['waiting', 'selecting', 'reading', 'discussion', 'searching', 'voting', 'review', 'result']

const updateScriptUnlock = () => {
  const stage = currentStage.value
  const currentIndex = stageOrder.indexOf(stage)
  const currentRound = roomDetail.value?.currentRound || 1

  myScript.value.chapters.forEach(ch => {
    const unlockIndex = stageOrder.indexOf(ch.unlockStage)
    // 同时检查：阶段符合 + 章节号不超过当前幕数
    ch.isUnlocked = (unlockIndex <= currentIndex && unlockIndex !== -1) &&
      ch.chapter <= currentRound
  })

  myScript.value.privateInfo.forEach(info => {
    const unlockIndex = stageOrder.indexOf(info.unlockStage)
    info.isUnlocked = unlockIndex <= currentIndex && unlockIndex !== -1
  })
}

const getUnlockStageText = (unlockStage: string) => {
  const map: Record<string, string> = {
    reading: '阅读剧本',
    discussion: '公聊讨论',
    searching: '搜证阶段',
    voting: '投票阶段',
    review: '复盘阶段',
    result: '复盘阶段'
  }
  return map[unlockStage] || unlockStage
}

watch(currentStage, (newStage, oldStage) => {
  updateScriptUnlock()
  resetStageReady()
  loadClues()

  if (newStage === 'voting') {
    startVoting(roomId).then(() => {
      showVotingDialog.value = true
    })
  } else if (oldStage === 'voting') {
    showVotingDialog.value = false
  }

  if (newStage === 'result') {
    advanceAct(roomId).catch(err => {
      console.error('自动生成复盘失败', err)
    })
  }
})

// ============================================================
// 阶段就绪逻辑
// ============================================================
const resetStageReady = () => {
  stageReadyMap.value.clear()
  stageReadyMap.value.set(currentUserId.value, false)
}

const initStageReady = () => {
  if (!roomDetail.value?.players) return
  roomDetail.value.players.forEach(p => {
    stageReadyMap.value.set(p.userId, false)
  })
}

const handleStageReady = async () => {
  if (isStageReady.value || readyLoading.value) return
  readyLoading.value = true

  // ✅ 选角色阶段：先检查自己有没有选角色
  if (currentStage.value === 'selecting') {
    const myPlayer = roomDetail.value?.players?.find(p => p.userId === currentUserId.value)
    if (!myPlayer?.roleId) {
      ElMessage.warning('请先选择角色')
      readyLoading.value = false
      return
    }
    // 再检查是否所有人都选了角色
    const allSelected = roomDetail.value?.players?.every(p => p.roleId !== null)
    if (!allSelected) {
      ElMessage.warning('还有玩家未选择角色')
      readyLoading.value = false
      return
    }
  }

  try {
    // ✅ 调用后端接口，后端会处理所有逻辑
    await stageReady(roomId)
    // 后端会广播 stage_ready_update，前端监听更新状态
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    readyLoading.value = false
  }
}


// ============================================================
// 公开私有线索 - 调用真实接口
// ============================================================
const handlePublicClue = async (index: number) => {
  const clue = privateClues.value[index]
  if (!clue) return

  try {
    await ElMessageBox.confirm(
      `确定要公开「${clue.name}」吗？公开后所有玩家都能看到。`,
      '公开线索',
      {
        confirmButtonText: '确认公开',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    const myPlayer = roomDetail.value?.players?.find(p => p.userId === currentUserId.value)
    if (!myPlayer?.roleId) {
      ElMessage.error('未找到角色信息')
      return
    }

    // ✅ 调用后端接口公开线索，拿到返回的线索列表
    const res = await openClue({
      roomId: roomId,
      clueId: clue.clueId,
      userId: currentUserId.value,
      roleId: myPlayer.roleId,
      scene: getSceneNumber(currentStage.value)
    })

    // ✅ 直接用返回的数据刷新列表
    const clues = (res as any).data || []
    if (Array.isArray(clues)) {
      privateClues.value = clues.map((c: any) => ({
        clueId: c.clueId,
        name: c.clueName,
        description: c.clueDescription,
        location: null,
        time: new Date().toLocaleTimeString(),
        source: c.isPublic === 1 ? '公开' : '私有',
        isPublic: c.isPublic === 1
      }))
      publicClues.value = []
      console.log('[线索] 公开后刷新成功，共', privateClues.value.length, '条')
    }

    ElMessage.success('线索已公开')

  } catch (error) {
    if (error !== 'cancel') {
      console.error('公开线索失败', error)
      ElMessage.error('公开失败')
    }
  }
}

// ============================================================
// 聊天方法
// ============================================================
const switchToLobby = () => {
  currentChatTarget.value = 'lobby'
}

const switchToPlayer = (userId: number) => {
  currentChatTarget.value = userId

  if (userId === currentUserId.value) {
    // 切换到本人 → 显示剧本/线索/答题
    if (!myScript.value.title) loadMyScript()
    if (privateClues.value.length === 0) loadClues()
    return
  }

  // 切换到别人 → 加载私聊记录
  if (isGameStarted.value && !privateMessages.value.has(userId)) {
    loadPrivateMessages(userId)
  }
}

const handleScroll = async (e: Event) => {
  const target = e.target as HTMLElement
  if (target.scrollTop > 0) return
  if (loadingMore.value) return

  // 公聊
  if (currentChatTarget.value === 'lobby') {
    if (!hasMorePublic.value || !earliestPublicMsgId.value) return
    loadingMore.value = true
    try {
      const res = await getPublicHistoryChat(roomId, earliestPublicMsgId.value)
      const data = (res as any).data as ChatPageResp<ChatMsgDTO>
      const olderMsgs = data.records || []
      lobbyMessages.value = [...olderMsgs, ...lobbyMessages.value]
      if (olderMsgs.length > 0) {
        earliestPublicMsgId.value = olderMsgs[0]?.msgId || ''
      }
      hasMorePublic.value = data.hasMore || false
    } catch (error) {
      console.error('加载更多公聊失败', error)
    } finally {
      loadingMore.value = false
    }
    return
  }

  // 私聊
  const targetUserId = currentChatTarget.value as number
  const hasMore = hasMorePrivateMap.value.get(targetUserId)
  const anchorId = earliestPrivateMsgIdMap.value.get(targetUserId)
  if (!hasMore || !anchorId) return

  const sessionKey = getSessionKeyByUserId(targetUserId)
  if (!sessionKey) return

  loadingMore.value = true
  try {
    const res = await getPrivateHistoryChat(sessionKey, anchorId)
    const data = (res as any).data as ChatPageResp<ChatMsgDTO>
    const olderMsgs = data.records || []
    const currentMsgs = privateMessages.value.get(targetUserId) || []
    privateMessages.value.set(targetUserId, [...olderMsgs, ...currentMsgs])
    if (olderMsgs.length > 0) {
      earliestPrivateMsgIdMap.value.set(targetUserId, olderMsgs[0]?.msgId || '')
    }
    hasMorePrivateMap.value.set(targetUserId, data.hasMore || false)
  } catch (error) {
    console.error('加载更多私聊失败', error)
  } finally {
    loadingMore.value = false
  }
}

// ========== ✅ 修改：发送消息走 WebSocket ==========
const sendMessage = () => {
  const content = inputMessage.value.trim()
  if (!content) return

  console.log('[发送消息] wsService.connected:', wsService.connected)  // ✅ 加这行
  console.log('[发送消息] wsService.connecting:', wsService.connecting)  // ✅ 加这行

  const myRoleId = getMyRoleId()
  const myRoleName = getMyRoleName()
  const stageNum = getCurrentStageNum()
  const now = new Date()
  const sendTime = now.toISOString()

  if (currentChatTarget.value === 'lobby') {
    const payload: ChatSendPayload = {
      roomId: roomId,
      senderRoleId: myRoleId,
      senderName: myRoleName,
      content: content,
      stageId: stageNum,
      isPrivate: false
    }
    wsService.send('chat', payload)

    const msg: ChatMsgDTO = {
      msgId: uuidv4(),
      senderRoleId: myRoleId,
      senderName: myRoleName,
      content: content,
      sendTime: sendTime,
      stageId: stageNum,
      msgType: 0,
      isSelf: true
    }
    lobbyMessages.value.push(msg)

  } else {
    const targetUserId = currentChatTarget.value as number
    const targetPlayer = roomDetail.value?.players?.find(p => p.userId === targetUserId)
    if (!targetPlayer?.roleId) {
      ElMessage.warning('对方尚未分配角色')
      return
    }

    const payload: ChatSendPayload = {
      roomId: roomId,
      senderRoleId: myRoleId,
      senderName: myRoleName,
      content: content,
      stageId: stageNum,
      isPrivate: true,
      targetRoleId: targetPlayer.roleId
    }
    console.log('[发送消息] 准备发送 payload:', payload)  // ✅ 加这行
    wsService.send('chat', payload)
    console.log('[发送消息] 已调用 wsService.send')  // ✅ 加这行

    const msg: ChatMsgDTO = {
      msgId: uuidv4(),
      senderRoleId: myRoleId,
      senderName: myRoleName,
      content: content,
      sendTime: sendTime,
      stageId: stageNum,
      msgType: 0,
      isSelf: true,
      targetRoleId: targetPlayer.roleId
    }
    if (!privateMessages.value.has(targetUserId)) {
      privateMessages.value.set(targetUserId, [])
    }
    privateMessages.value.get(targetUserId)!.push(msg)
  }

  inputMessage.value = ''
  scrollToBottom()
}
// ============================================================
// 聊天记录持久化
// ============================================================


/** 加载聊天记录 */
const loadPublicMessages = async () => {
  try {
    const res = await getLatestPublicChat(roomId)
    const data = (res as any).data
    const myRoleId = getMyRoleId()

    // ✅ 修复：只添加数据库中没有的消息，保留现有消息（DM消息）
    const dbMsgs = (data?.records || []).map((msg: any) => ({
      ...msg,
      isSelf: msg.senderRoleId === myRoleId
    }))

    // 获取数据库消息的 msgId 集合
    const dbMsgIds = new Set(dbMsgs.map((msg: any) => msg.msgId))

    // 保留现有消息中不在数据库的（DM消息），加上数据库消息
    const existingDmMsgs = lobbyMessages.value.filter(msg => !dbMsgIds.has(msg.msgId))
    lobbyMessages.value = [...dbMsgs, ...existingDmMsgs]

    if (lobbyMessages.value.length > 0) {
      earliestPublicMsgId.value = lobbyMessages.value[0]?.msgId || ''
    }
    hasMorePublic.value = data?.hasMore || false
  } catch (error) {
    console.error('加载公聊消息失败', error)
  }
}


const loadPrivateMessages = async (targetUserId: number) => {
  const sessionKey = getSessionKeyByUserId(targetUserId)
  if (!sessionKey) return

  try {
    const res = await getLatestPrivateChat(sessionKey)
    const data = (res as any).data as ChatPageResp<ChatMsgDTO>
    const msgs = data.records || []
    const myRoleId = getMyRoleId()
    const fixedMsgs = msgs.map((msg: any) => ({
      ...msg,
      isSelf: msg.senderRoleId === myRoleId  // ✅ 重新计算
    }))

    privateMessages.value.set(targetUserId, fixedMsgs)
    if (msgs.length > 0) {
      earliestPrivateMsgIdMap.value.set(targetUserId, msgs[0]?.msgId || '')
    }
    hasMorePrivateMap.value.set(targetUserId, data.hasMore || false)
  } catch (error) {
    console.error('加载私聊消息失败', error)
  }
}


const scrollToBottom = async () => {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

// ============================================================
// 加载房间详情
// ============================================================
const loadRoomDetail = async () => {
  if (!roomId) return
  loading.value = true
  try {
    const res = await getRoomDetail(roomId)
    const data = res.data || res
    roomDetail.value = {
      ...data,
      players: data.players || [],
      roomStatus: data.roomStatus ?? 0
    }
    // 房主始终处于已准备状态
    enforceHostReady()
    localStorage.setItem('roomDetail', JSON.stringify(roomDetail.value))

    // ✅ 加载完成后，如果游戏已开始，加载公聊历史
    if (roomDetail.value?.roomStatus === 1) {
      loadPublicMessages()
    }
  } catch (error) {
    console.error('加载房间详情失败', error)
    ElMessage.error('加载房间详情失败')
    // 房间不存在或已解散，清除记录
    localStorage.removeItem('currentRoomId')
    router.replace('/rooms')
  } finally {
    loading.value = false
  }
}

// ============================================================
// 操作
// ============================================================
const handleToggleReady = async () => {
  try {
    await toggleReady(roomId)
    // ✅ 立即更新本地状态
    if (roomDetail.value?.players) {
      const me = roomDetail.value.players.find(p => p.userId === currentUserId.value)
      if (me) {
        me.isReady = me.isReady === 1 ? 0 : 1
      }
    }
    ElMessage.success(isReady.value ? '已准备' : '已取消准备')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const handleStartGame = async () => {
  try {
    await ElMessageBox.confirm('确认开始游戏？所有玩家必须已准备', '提示', {
      confirmButtonText: '确认开始',
      cancelButtonText: '取消'
    })
    await startGame(roomId)
    // 游戏开始会通过 WebSocket 推送
    initStageReady()
    ElMessage.success('游戏已开始！')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('开始游戏失败')
    }
  }
}

const handleDismissRoom = async () => {
  try {
    await ElMessageBox.confirm('确认解散房间？', '提示', {
      confirmButtonText: '确认解散',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await dismissRoom(roomId)
    roomDetail.value = null
    localStorage.removeItem('currentRoomId')
    ElMessage.success('房间已解散')
    window.location.href = '/rooms'
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '解散失败')
    }
  }
}

const handleLeaveRoom = async () => {
  console.log('[退出拦截] isHost:', isHost.value, 'isReady:', isReady.value)

  if (gameEnded.value || currentStage.value === 'review' || roomDetail.value?.roomStatus === 2) {
    try {
      await ElMessageBox.confirm('确认退出房间？', '提示', {
        confirmButtonText: '确认退出',
        cancelButtonText: '取消',
        type: 'warning'
      })
      localStorage.removeItem('currentRoomId')
      await leaveRoom(roomId).catch(() => { })
      window.location.href = '/rooms'
    } catch (error: any) {
      if (error !== 'cancel') {
        window.location.href = '/rooms'
      }
    }
    return
  }

  // 房主不能直接退出
  if (isHost.value) {
    ElMessage.error('房主不能直接退出房间，请先转让房主或解散房间')
    return
  }

  // 准备状态下不能退出
  if (isReady.value) {
    ElMessage.error('准备状态下不能退出房间，请先取消准备')
    return
  }

  // 未准备状态，弹确认框
  try {
    await ElMessageBox.confirm('确认退出房间？', '提示', {
      confirmButtonText: '确认退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    localStorage.removeItem('currentRoomId')
    await leaveRoom(roomId).catch(() => { })
    window.location.href = '/rooms'
  } catch (error: any) {
    if (error !== 'cancel') {
      window.location.href = '/rooms'
    }
  }
}

const handleKickPlayer = async (targetUserId: number) => {
  try {
    await ElMessageBox.confirm('确认踢出该玩家？', '提示', {
      confirmButtonText: '确认踢出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await kickPlayer(roomId, targetUserId)
    // 踢出会通过 WebSocket 推送
    ElMessage.success('已踢出玩家')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('踢出失败')
    }
  }
}

const handleTransferHost = async (targetUserId: number) => {
  try {
    await ElMessageBox.confirm('确认转让房主？', '提示', {
      confirmButtonText: '确认转让',
      cancelButtonText: '取消'
    })
    await transferHost(roomId, targetUserId)
    // 转让会通过 WebSocket 推送
    ElMessage.success('房主已转让')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('转让失败')
    }
  }
}

// ============================================================
// 路由离开守卫
// ============================================================

/** 用户已确认离开标记（避免重复弹窗） */
let confirmingLeave = false

onBeforeRouteLeave((to, from) => {
  // 房间不存在或已销毁 → 直接放行
  if (!roomDetail.value) {
    return true
  }

  // 复盘/已结束阶段 → 直接放行
  if (gameEnded.value || currentStage.value === 'review' || roomDetail.value?.roomStatus === 2) {
    return true
  }

  // 房主不能离开
  if (isHost.value) {
    ElMessage.warning('房主不能直接退出房间，请先转让房主或解散房间')
    return false
  }

  // 准备状态下不能离开
  if (isReady.value) {
    ElMessage.warning('准备状态下不能退出房间，请先取消准备')
    return false
  }

  // 防止重复弹窗
  if (confirmingLeave) return false
  confirmingLeave = true

  // 保存目标路径
  const targetPath = to.fullPath || to.path

  // 异步弹出确认框（使用 setTimeout 确保当前同步守卫已完全返回）
  setTimeout(() => {
    ElMessageBox.confirm(
      '确定要离开当前房间吗？',
      '提示',
      {
        confirmButtonText: '确定离开',
        cancelButtonText: '取消',
        type: 'warning'
      }
    ).then(() => {
      confirmingLeave = false
      // 先清理本地状态
      localStorage.removeItem('currentRoomId')
      roomDetail.value = null
      leaveRoom(roomId).catch(() => { })
      // 与 handleDismissRoom / handleLeaveRoom 保持一致，使用 window.location.href
      // 全页面跳转可避免 Vue Router + transition mode="out-in" 导致的组件挂载失败黑屏问题
      window.location.href = targetPath
    }).catch(() => {
      // 用户取消
      confirmingLeave = false
    })
  }, 0)

  return false
})
// ============================================================
// ========== ✅ 新增：WebSocket 相关逻辑 ==========
// ============================================================

/**
 * 获取当前时间字符串
 */
const getCurrentTime = (): string => {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

/**
 * 处理玩家加入
 */
const handlePlayerJoin = (data: PlayerJoinData) => {
  console.log('[房间] 玩家加入:', data.nickname)

  if (!roomDetail.value) return

  // 检查是否已经在列表里
  const exists = roomDetail.value.players?.some(p => p.userId === data.userId)
  if (exists) return

  // 添加新玩家
  const newPlayer = {
    userId: data.userId,
    nickname: data.nickname,
    avatar: data.avatar,
    isReady: data.isReady ?? 0,
    isHost: data.isHost ?? 0,
    roleId: data.roleId ?? null
  }

  roomDetail.value.players?.push(newPlayer as any)
  roomDetail.value.currentPlayer = (roomDetail.value.currentPlayer || 0) + 1

  // 阶段就绪状态
  stageReadyMap.value.set(data.userId, false)

  // 系统消息
  lobbyMessages.value.push({
    msgId: uuidv4(),
    senderName: '系统',
    senderRoleId: 0,
    content: `🎉 ${data.nickname} 加入了房间`,
    sendTime: new Date().toISOString(),
    stageId: 0,
    msgType: 0,
    isSelf: false
  })
  scrollToBottom()
}

/**
 * 处理玩家离开
 */
const handlePlayerLeave = (data: PlayerLeaveData) => {
  console.log('[房间] 玩家离开:', data.userId)

  if (!roomDetail.value?.players) return

  const player = roomDetail.value.players.find(p => p.userId === data.userId)
  const playerName = player?.nickname || '玩家'

  // 移除玩家
  roomDetail.value.players = roomDetail.value.players.filter(p => p.userId !== data.userId)
  roomDetail.value.currentPlayer = Math.max(0, (roomDetail.value.currentPlayer || 1) - 1)

  // 移除就绪状态
  stageReadyMap.value.delete(data.userId)

  // 系统消息
  lobbyMessages.value.push({
    msgId: uuidv4(),
    senderRoleId: 0,
    senderName: '系统',
    content: `👋 ${playerName} 离开了房间`,
    sendTime: new Date().toISOString(),
    stageId: 0,
    msgType: 0,
    isSelf: false
  })
  scrollToBottom()
}

/**
 * 处理玩家准备状态变化
 */
const handlePlayerReady = (data: PlayerReadyData) => {
  console.log('[房间] 玩家准备状态变化:', data.userId, data.isReady)

  // 跳过自己的广播（已在 handleToggleReady 中乐观更新）
  if (data.userId === currentUserId.value) return

  if (!roomDetail.value?.players) return

  // 房主的准备状态不受外部变更影响，始终为已准备
  if (data.userId === roomDetail.value.hostId) return

  const player = roomDetail.value.players.find(p => p.userId === data.userId)
  if (player) {
    player.isReady = data.isReady as any
  }
}

/**
 * 处理转让房主
 */
const handleHostTransfer = (data: HostTransferData) => {
  console.log('[房间] 转让房主:', data.newHostId)

  if (!roomDetail.value?.players) return

  // 记录原房主 ID
  const oldHostId = roomDetail.value.hostId

  // 更新 isHost 标志
  roomDetail.value.players.forEach(p => {
    p.isHost = p.userId === data.newHostId ? 1 : 0
  })

  // 更新 hostId
  roomDetail.value.hostId = data.newHostId

  // 新房主自动设置为已准备状态
  enforceHostReady()

  // 原房主不再享受"房主默认已准备"规则，重置为未准备
  // 这确保所有客户端对原房主的状态一致，避免同步问题
  const oldHost = roomDetail.value.players.find(p => p.userId === oldHostId)
  if (oldHost && oldHost.userId !== data.newHostId) {
    oldHost.isReady = 0
  }

  const newHost = roomDetail.value.players.find(p => p.userId === data.newHostId)

  // 系统消息
  lobbyMessages.value.push({
    msgId: uuidv4(),
    senderRoleId: 0,
    senderName: '系统',
    content: `👑 房主已转让给 ${newHost?.nickname || '新房主'}`,
    sendTime: new Date().toISOString(),
    stageId: 0,
    msgType: 0,
    isSelf: false
  })
  scrollToBottom()
}

/**
 * 处理游戏开始
 */
const handleGameStart = (data: GameStartData) => {
  console.log('[房间] 游戏开始', data)

  if (!roomDetail.value) return

  roomDetail.value.roomStatus = 1
  // ✅ 从广播数据里拿 stage，不用再请求
  if (data.stage) {
    roomDetail.value.currentStage = data.stage as any
  } else {
    // 兜底：重新加载
    loadRoomDetail()
  }

  ElMessage.success('🎮 游戏开始！请选择你的角色')
  initStageReady()

  loadPublicMessages()
}

/**
 * 处理聊天消息
 */
const handleChatMessage = (data: WsChatPushData) => {
  console.log('===== handleChatMessage 被触发了！数据：', data)

  const myRoleId = getMyRoleId()

  // 自己发的消息不处理（已经在 sendMessage 中显示了）
  if (data.senderRoleId === myRoleId) return

  const msg: ChatMsgDTO = {
    msgId: uuidv4(),
    senderRoleId: data.senderRoleId,
    senderName: data.senderName,
    content: data.content,
    sendTime: data.sendTime,
    stageId: data.stageId,
    msgType: 0,
    isSelf: false,
    sessionKey: data.sessionKey,
    targetRoleId: data.targetRoleId
  }

  if (data.isPrivate) {
    // 私聊：通过 senderRoleId 找到发送者的 userId
    const senderPlayer = roomDetail.value?.players?.find(p => p.roleId === data.senderRoleId)
    const senderUserId = senderPlayer?.userId

    if (!senderUserId) {
      console.warn('[私聊] 找不到发送者的 userId, roleId=', data.senderRoleId)
      return
    }

    if (!privateMessages.value.has(senderUserId)) {
      privateMessages.value.set(senderUserId, [])
    }
    privateMessages.value.get(senderUserId)!.push(msg)

    // ✅ 只有在没有打开该私聊窗口时才弹窗
    if (currentChatTarget.value !== senderUserId) {
      ElMessage.info({
        message: `💬 ${data.senderName} 发来一条私信`,
        duration: 3000,
      })
    }
  } else {
    lobbyMessages.value.push(msg)
  }
  scrollToBottom()
}

const getSessionKeyByUserId = (targetUserId: number): string | null => {
  const myPlayer = roomDetail.value?.players?.find(p => p.userId === currentUserId.value)
  const targetPlayer = roomDetail.value?.players?.find(p => p.userId === targetUserId)
  if (!myPlayer?.roleId || !targetPlayer?.roleId) return null
  const a = myPlayer.roleId
  const b = targetPlayer.roleId
  return a < b ? `${a}-${b}` : `${b}-${a}`
}


const getMyRoleName = (): string => {
  const player = roomDetail.value?.players?.find(p => p.userId === currentUserId.value)
  // 游戏开始后显示角色名，否则显示昵称
  if (isGameStarted.value && player?.roleName) {
    return player.roleName
  }
  return player?.nickname || '玩家'
}

const getCurrentStageNum = (): number => {
  const map: Record<string, number> = {
    waiting: 0, selecting: 1, reading: 2,
    discussion: 3, searching: 4, voting: 5, result: 6
  }
  return map[currentStage.value] || 0
}

/**
 * 处理系统通知
 */
const handleSystemNotice = (data: SystemNoticeData) => {
  console.log('[房间] 系统通知:', data.message)

  // 系统消息加到公聊
  lobbyMessages.value.push({
    msgId: uuidv4(),
    senderName: '系统',
    senderRoleId: 0,
    content: data.message,
    sendTime: new Date().toISOString(),
    stageId: 0,
    msgType: 0,
    isSelf: false
  })


  // 如果是被踢了，直接跳回大厅（不触发路由守卫弹窗）
  if (data.reason === 'kicked') {
    ElMessage.warning('你已被房主移出房间')
    // 清理本地状态，让路由守卫直接放行
    localStorage.removeItem('currentRoomId')
    roomDetail.value = null
    setTimeout(() => {
      window.location.href = '/rooms'
    }, 1500)
  }

  scrollToBottom()
}

/**
 * 处理阶段就绪更新
 */
const handleStageReadyUpdate = (data: any) => {
  console.log('[房间] stage_ready_update 收到:', data)
  stageReadyMap.value.set(data.userId, data.isReady)
  if (data.stage) {
    loadRoomDetail()
  }
}

/**
 * 处理阶段就绪事件（旧版兼容）
 */
const handleStageReadyEvent = (data: any) => {
  if (data.userId !== currentUserId.value) {
    stageReadyMap.value.set(data.userId, true)
    if (stageReadyCount.value === stageTotalCount.value) {
      setTimeout(() => {
        loadRoomDetail()
        resetStageReady()
        initStageReady()
      }, 500)
    }
  }
}

const handleStageChangeEvent = () => {
  loadRoomDetail()
  resetStageReady()
  initStageReady()
}

const handleAllSelected = () => {
  ElMessage.success('所有玩家已选完角色，请点击"就绪"开始游戏')
}

/**
 * WebSocket 重连后刷新房间数据
 */
const handleWsReconnect = () => {
  console.log('[房间] WebSocket 重连，刷新房间数据')
  loadRoomDetail()
  initStageReady()
  if (isGameStarted.value) {
    loadPublicMessages()
  }
}

/**
 * 初始化 WebSocket
 */
const initWebSocket = () => {
  const userId = currentUserId.value
  if (!userId) {
    console.warn('[房间] 未登录，不连接 WebSocket')
    return
  }

  // 连接房间频道
  wsService.connect(userId, roomId)

  // 监听消息
  wsService.on('player_join', handlePlayerJoin)
  wsService.on('player_leave', handlePlayerLeave)
  wsService.on('player_ready', handlePlayerReady)
  wsService.on('host_transfer', handleHostTransfer)
  wsService.on('game_start', handleGameStart)
  wsService.on('chat', handleChatMessage)
  wsService.on('system_notice', handleSystemNotice)
  wsService.on('role_selected', handleRoleSelected)
  wsService.on('role_unselected', handleRoleUnselected)
  wsService.on('stage_ready', handleStageReadyEvent)
  wsService.on('stage_change', handleStageChangeEvent)
  wsService.on('all_selected', handleAllSelected)
  wsService.on('stage_ready_update', handleStageReadyUpdate)
  wsService.on('connect', handleWsReconnect)
  wsService.on('voting_start', handleVotingStart)
  wsService.on('voting_end', handleVotingEnd)
  // DM 消息监听
  wsService.on('welcome', handleWelcomeMessage)
  wsService.on('dm_message', handleDmMessage)
  wsService.on('dm_thinking', handleDmThinking)
  wsService.on('review', handleReview)
  wsService.on('game_ended', handleGameEnded)
}

/**
 * 销毁 WebSocket 监听
 */
const destroyWebSocket = () => {
  wsService.off('player_join', handlePlayerJoin)
  wsService.off('player_leave', handlePlayerLeave)
  wsService.off('player_ready', handlePlayerReady)
  wsService.off('host_transfer', handleHostTransfer)
  wsService.off('game_start', handleGameStart)
  wsService.off('chat', handleChatMessage)
  wsService.off('system_notice', handleSystemNotice)
  wsService.off('role_selected', handleRoleSelected)
  wsService.off('role_unselected', handleRoleUnselected)
  wsService.off('stage_ready', handleStageReadyEvent)
  wsService.off('stage_change', handleStageChangeEvent)
  wsService.off('all_selected', handleAllSelected)
  wsService.off('stage_ready_update', handleStageReadyUpdate)
  wsService.off('connect', handleWsReconnect)
  wsService.off('voting_start', handleVotingStart)
  wsService.off('voting_end', handleVotingEnd)
  wsService.off('welcome', handleWelcomeMessage)
  wsService.off('dm_message', handleDmMessage)
  wsService.off('dm_thinking', handleDmThinking)
  wsService.off('review', handleReview)
  wsService.off('game_ended', handleGameEnded)
}

// ============================================================
// 生命周期
// ============================================================
onMounted(() => {
  // 1. 先加载一次数据
  loadRoomDetail()
  // 2. 初始化 WebSocket（实时更新）
  initWebSocket()
  currentChatTarget.value = 'lobby'
  localStorage.setItem('currentRoomId', roomId)

  // BGM初始化
  nextTick(() => {
    if (audioPlayer.value) setAudioEl(audioPlayer.value)
    bindWs()
  })

  // 首次用户交互时恢复BGM播放（绕过浏览器自动播放策略）
  // 不用 { once: true }，避免BGM数据未加载完时监听器被移除
  const resumeBgm = () => {
    if (audioPlayer.value && currentBgm.value && bgmEnabled.value) {
      audioPlayer.value.play().then(() => {
        document.removeEventListener('click', resumeBgm)
        document.removeEventListener('touchstart', resumeBgm)
      }).catch(() => { })
    }
  }
  document.addEventListener('click', resumeBgm)
  document.addEventListener('touchstart', resumeBgm)
})

watch(() => roomDetail.value?.players, (newPlayers) => {
  if (newPlayers && newPlayers.length > 0) {
    // 初始化就绪状态
    if (stageReadyMap.value.size === 0) {
      initStageReady()
    }
    newPlayers.forEach(p => {
      if (!stageReadyMap.value.has(p.userId)) {
        stageReadyMap.value.set(p.userId, false)
      }
    })
    // 加载线索
    const myPlayer = newPlayers.find(p => p.userId === currentUserId.value)
    if (myPlayer?.roleId) {
      loadClues()
    }
  }
}, { immediate: true, deep: true })

// 监听阶段变化，加载剧本
watch(() => currentStage.value, (newStage) => {
  if (newStage === 'reading' && !myScript.value.title) {
    loadMyScript()
  }
  // BGM自动加载：只有游戏开始后（非 waiting）才加载
  if (newStage && newStage !== 'waiting') {
    loadBgmForCurrentAct()
  }
}, { immediate: true })

// 房间信息加载完成后自动加载BGM（仅游戏开始后）
let bgmLoaded = false
watch(() => roomDetail.value?.scriptId, (scriptId) => {
  if (scriptId && !bgmLoaded && currentStage.value !== 'waiting') {
    bgmLoaded = true
    loadBgmForCurrentAct()
  }
})

onUnmounted(() => {
  // 清理 WebSocket 监听
  destroyWebSocket()
})
</script>

<style scoped lang="scss">
// ============================================================
// 所有原有样式保持不变
// ============================================================

// ============================================================
// 阶段进度栏
// ============================================================
.stage-progress-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 20px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;

  .stage-progress-left {
    display: flex;
    align-items: center;
    gap: 12px;

    .stage-label {
      display: flex;
      align-items: center;
      gap: 4px;
      font-size: 14px;
      font-weight: 500;
      color: #b89b6b;

      .el-icon {
        font-size: 16px;
      }
    }

    .stage-status-text {
      font-size: 13px;
      color: #888;
    }
  }

  .stage-progress-center {
    display: flex;
    align-items: center;
    gap: 12px;
    flex: 1;
    min-width: 120px;

    .progress-track {
      flex: 1;
      height: 4px;
      background: rgba(255, 255, 255, 0.06);
      border-radius: 4px;
      overflow: hidden;
      min-width: 60px;

      .progress-fill {
        height: 100%;
        background: linear-gradient(90deg, #b89b6b, #d4af37);
        border-radius: 4px;
        transition: width 0.5s ease;
      }
    }

    .progress-text {
      font-size: 12px;
      color: #888;
      white-space: nowrap;
      min-width: 32px;
      text-align: center;
    }
  }

  .stage-progress-right {
    display: flex;
    align-items: center;

    .stage-ready-btn {
      background: #b89b6b;
      border: none;
      color: #0d0d0f;
      font-weight: 500;
      border-radius: 8px;
      padding: 6px 16px;

      .el-icon {
        font-size: 14px;
        margin-right: 2px;
      }

      &:hover {
        background: #c9ae7e;
      }
    }

    .stage-all-ready {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      color: #4caf50;

      .el-icon {
        font-size: 16px;
        animation: spin 1s linear infinite;
      }
    }
  }
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }

  to {
    transform: rotate(360deg);
  }
}

// ============================================================
// 玩家列表中的就绪标识
// ============================================================
.player-avatar-wrapper {
  position: relative;

  .ready-dot {
    position: absolute;
    bottom: -2px;
    right: -2px;
    width: 16px;
    height: 16px;
    background: #4caf50;
    border-radius: 50%;
    border: 2px solid #0d0d0f;
    display: flex;
    align-items: center;
    justify-content: center;

    .el-icon {
      font-size: 10px;
      color: #fff;
    }
  }
}

// ============================================================
// 本人内容 Tab 切换
// ============================================================
.self-content-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.self-tabs {
  display: flex;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  padding: 0 20px;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.01);

  .self-tab {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 10px 20px 10px 0;
    margin-right: 24px;
    font-size: 14px;
    color: #666;
    cursor: pointer;
    position: relative;
    transition: all 0.3s ease;
    user-select: none;

    .el-icon {
      font-size: 16px;
    }

    &:hover {
      color: #aaa;
    }

    &.active {
      color: #b89b6b;

      &::after {
        content: '';
        position: absolute;
        bottom: -1px;
        left: 0;
        right: 0;
        height: 2px;
        background: #b89b6b;
        border-radius: 2px;
      }
    }

    .tab-badge {
      display: inline-block;
      background: #b89b6b;
      color: #0d0d0f;
      font-size: 10px;
      font-weight: 600;
      min-width: 18px;
      height: 18px;
      line-height: 18px;
      text-align: center;
      border-radius: 10px;
      padding: 0 6px;
      margin-left: 4px;
    }
  }
}

// ============================================================
// 私有线索内容
// ============================================================
.private-clues-content {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;

  &::-webkit-scrollbar {
    width: 4px;
  }

  &::-webkit-scrollbar-thumb {
    background: rgba(255, 255, 255, 0.06);
    border-radius: 4px;
  }

  .empty-clues {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;
    color: #444;
    font-size: 14px;
    gap: 8px;

    .el-icon {
      font-size: 36px;
      color: #333;
    }
  }

  .private-clue-card {
    background: rgba(255, 255, 255, 0.02);
    border: 1px solid rgba(255, 255, 255, 0.04);
    border-radius: 10px;
    padding: 14px 16px;
    margin-bottom: 12px;
    transition: all 0.3s ease;

    &:hover {
      background: rgba(255, 255, 255, 0.04);
    }

    .clue-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;

      .clue-icon {
        font-size: 14px;
        color: #888;
        display: flex;
        align-items: center;
      }

      .clue-name {
        font-size: 15px;
        font-weight: 500;
        color: #eaeaea;
      }

      .clue-time {
        font-size: 11px;
        color: #555;
        margin-left: auto;
      }
    }

    .clue-body {
      padding-left: 22px;
      margin-bottom: 10px;

      .clue-desc {
        font-size: 13px;
        color: #888;
        margin: 0 0 2px 0;
        line-height: 1.5;
      }

      .clue-location {
        display: inline-flex;
        align-items: center;
        gap: 2px;
        font-size: 12px;
        color: #555;

        .el-icon {
          font-size: 12px;
        }
      }
    }

    .clue-actions {
      display: flex;
      justify-content: flex-end;
      padding-top: 8px;
      border-top: 1px solid rgba(255, 255, 255, 0.04);

      .el-button {
        border-color: rgba(184, 155, 107, 0.2);
        color: #b89b6b;
        font-size: 12px;

        .el-icon {
          font-size: 14px;
          margin-right: 2px;
        }

        &:hover {
          background: rgba(184, 155, 107, 0.08);
          border-color: rgba(184, 155, 107, 0.3);
        }
      }
    }
  }
}

// ============================================================
// 剧本内标题图标样式
// ============================================================
.script-section {
  .section-title {
    display: flex;
    align-items: center;
    gap: 6px;

    .el-icon {
      font-size: 16px;
    }
  }
}

.script-header .role-name {
  display: inline-flex;
  align-items: center;
  gap: 4px;

  .el-icon {
    font-size: 14px;
  }
}

// ============================================================
// 原有样式
// ============================================================
.room-detail {
  min-height: 100vh;
  background: #0d0d0f;
  padding-bottom: 0;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 80px 24px 20px;
}

.room-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  padding: 20px 24px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 16px;
  margin-bottom: 16px;

  .room-info {
    h1 {
      font-size: 22px;
      color: #eaeaea;
      margin-bottom: 6px;
    }

    .room-meta {
      display: flex;
      gap: 16px;
      flex-wrap: wrap;
      font-size: 13px;
      color: #666;

      .room-status {
        padding: 2px 12px;
        border-radius: 12px;
        font-size: 12px;
        font-weight: 500;

        &.waiting {
          color: #4caf50;
          background: rgba(76, 175, 80, 0.1);
        }

        &.playing {
          color: #ffb74d;
          background: rgba(255, 183, 77, 0.1);
        }

        &.ended {
          color: #666;
          background: rgba(255, 255, 255, 0.04);
        }
      }

      .room-stage {
        color: #b89b6b;
        font-weight: 500;
      }
    }
  }

  .room-actions {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
  }
}

.game-layout {
  display: flex;
  gap: 20px;
  height: 500px;
  margin-bottom: 16px;
}

.player-list-sidebar {
  width: 240px;
  min-width: 200px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  overflow: hidden;

  .player-list-header {
    padding: 14px 16px;
    font-size: 14px;
    color: #888;
    border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    font-weight: 500;
  }

  .player-list-scroll {
    flex: 1;
    overflow-y: auto;
    padding: 6px 0;

    &::-webkit-scrollbar {
      width: 3px;
    }

    &::-webkit-scrollbar-thumb {
      background: rgba(255, 255, 255, 0.06);
      border-radius: 4px;
    }
  }

  .player-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 14px;
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
      background: rgba(255, 255, 255, 0.04);
    }

    &.active {
      background: rgba(184, 155, 107, 0.08);
      border-right: 3px solid #b89b6b;
    }

    .player-avatar-wrapper {
      position: relative;
      flex-shrink: 0;

      .online-dot {
        position: absolute;
        bottom: 0;
        right: 0;
        width: 10px;
        height: 10px;
        border-radius: 50%;
        background: #4caf50;
        border: 2px solid #0d0d0f;
      }

      .host-badge-avatar {
        position: absolute;
        bottom: -2px;
        left: -4px;
        background: #b89b6b;
        color: #0d0d0f;
        font-size: 9px;
        font-weight: 600;
        padding: 1px 5px;
        border-radius: 8px;
        border: 2px solid #0d0d0f;
        line-height: 1.4;
        z-index: 2;
      }

      .lobby-avatar {
        background: rgba(184, 155, 107, 0.12);
        color: #b89b6b;
      }

      .self-badge {
        position: absolute;
        top: -6px;
        right: -6px;
        background: #b89b6b;
        color: #0d0d0f;
        font-size: 9px;
        font-weight: 600;
        padding: 1px 5px;
        border-radius: 8px;
        border: 2px solid #0d0d0f;
      }
    }

    .player-item-info {
      flex: 1;
      min-width: 0;

      .player-item-name {
        font-size: 14px;
        color: #eaeaea;
        display: block;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;

        .host-badge {
          font-size: 10px;
          color: #b89b6b;
          background: rgba(184, 155, 107, 0.12);
          padding: 0 8px;
          border-radius: 8px;
          margin-left: 4px;
        }
      }

      .player-item-status {
        font-size: 11px;
        color: #555;
      }
    }
  }
}

.chat-area {
  flex: 1;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  overflow: hidden;

  .chat-header {
    padding: 12px 20px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-shrink: 0;

    .chat-title {
      font-size: 15px;
      font-weight: 500;
      color: #eaeaea;

      .self-tag {
        font-size: 12px;
        color: #b89b6b;
        margin-left: 8px;
        font-weight: 400;
      }
    }

    .chat-type {
      font-size: 12px;
      color: #555;
      padding: 2px 12px;
      border-radius: 10px;
      background: rgba(255, 255, 255, 0.04);
    }
  }

  .chat-messages {
    flex: 1;
    overflow-y: auto;
    padding: 16px 20px;

    &::-webkit-scrollbar {
      width: 4px;
    }

    &::-webkit-scrollbar-thumb {
      background: rgba(255, 255, 255, 0.06);
      border-radius: 4px;
    }

    .chat-message {
      display: flex;
      margin-bottom: 12px;

      &.self {
        justify-content: flex-end;

        .message-bubble {
          background: rgba(184, 155, 107, 0.15);
          border-color: rgba(184, 155, 107, 0.2);
        }
      }

      .message-bubble {
        max-width: 70%;
        padding: 10px 14px;
        background: rgba(255, 255, 255, 0.04);
        border: 1px solid rgba(255, 255, 255, 0.04);
        border-radius: 12px;

        .message-sender {
          font-size: 12px;
          color: #888;
          display: block;
          margin-bottom: 2px;
        }

        .message-content {
          font-size: 14px;
          color: #eaeaea;
          word-break: break-word;
        }

        .message-time {
          font-size: 10px;
          color: #444;
          margin-top: 4px;
          display: block;
          text-align: right;
        }
      }
    }

    .empty-chat {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;
      color: #444;
      font-size: 14px;
      gap: 8px;

      .el-icon {
        font-size: 36px;
        color: #333;
      }
    }
  }

  .chat-input-area {
    padding: 12px 16px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);
    flex-shrink: 0;

    .chat-input {
      :deep(.el-input__wrapper) {
        background: rgba(255, 255, 255, 0.03) !important;
        border: 1px solid rgba(255, 255, 255, 0.06) !important;
        border-radius: 8px !important;
        box-shadow: none !important;

        .el-input__inner {
          color: #eaeaea !important;
        }
      }

      :deep(.el-input-group__append) {
        background: #b89b6b !important;
        border: none !important;
        border-radius: 0 8px 8px 0 !important;

        .el-button {
          color: #0d0d0f !important;
          font-weight: 500;
        }
      }
    }
  }
}

.script-content {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;

  &::-webkit-scrollbar {
    width: 4px;
  }

  &::-webkit-scrollbar-thumb {
    background: rgba(255, 255, 255, 0.06);
    border-radius: 4px;
  }

  .script-header {
    margin-bottom: 20px;
    padding-bottom: 16px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);

    h2 {
      font-size: 22px;
      font-weight: 600;
      color: #b89b6b;
      margin-bottom: 4px;
    }

    .role-name {
      font-size: 14px;
      color: #888;
      display: inline-flex;
      align-items: center;
      gap: 4px;
    }
  }

  .script-section {
    margin-bottom: 18px;

    .section-title {
      font-size: 15px;
      font-weight: 500;
      color: #aaa;
      margin-bottom: 10px;
      display: flex;
      align-items: center;
      gap: 6px;

      .el-icon {
        font-size: 16px;
      }
    }

    .section-content {
      font-size: 14px;
      color: #ccc;
      line-height: 1.7;
      padding: 12px 16px;
      background: rgba(255, 255, 255, 0.02);
      border-radius: 8px;
      border-left: 3px solid rgba(184, 155, 107, 0.3);
    }
  }

  .chapter-item,
  .info-item {
    padding: 12px 16px;
    background: rgba(255, 255, 255, 0.02);
    border-radius: 8px;
    margin-bottom: 10px;
    border-left: 3px solid rgba(76, 175, 80, 0.3);
    transition: all 0.3s ease;

    &.locked {
      border-left-color: rgba(255, 255, 255, 0.06);
      opacity: 0.6;
    }

    .chapter-header,
    .info-header {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;

      .chapter-num {
        font-size: 12px;
        color: #666;
        font-weight: 500;
      }

      .chapter-title,
      .info-label {
        font-size: 14px;
        color: #eaeaea;
        font-weight: 500;
      }

      .lock-badge,
      .unlock-badge {
        display: inline-flex;
        align-items: center;
        gap: 2px;
        font-size: 11px;
        margin-left: auto;

        .el-icon {
          font-size: 12px;
        }
      }

      .lock-badge {
        color: #888;
      }

      .unlock-badge {
        color: #4caf50;
      }
    }

    .chapter-content,
    .info-content {
      margin-top: 8px;
      font-size: 13px;
      color: #bbb;
      line-height: 1.6;
      padding: 8px 12px;
      background: rgba(255, 255, 255, 0.02);
      border-radius: 6px;
    }

    .chapter-locked,
    .info-locked {
      margin-top: 8px;
      font-size: 12px;
      color: #555;
      display: flex;
      align-items: center;
      gap: 6px;

      .el-icon {
        font-size: 14px;
      }
    }
  }

  .script-footer {
    margin-top: 16px;
    padding-top: 12px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);

    :deep(.el-alert) {
      background: rgba(184, 155, 107, 0.04) !important;
      border: 1px solid rgba(184, 155, 107, 0.06) !important;
      border-radius: 8px !important;

      .el-alert__title {
        color: #888 !important;
        font-size: 13px !important;
      }
    }
  }
}

.players-section {
  h3 {
    font-size: 16px;
    color: #aaa;
    margin-bottom: 16px;
  }

  .players-grid {
    display: grid;
    gap: 12px;
  }
}

.player-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 20px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;
  transition: all 0.3s ease;

  &.ready {
    border-color: rgba(76, 175, 80, 0.2);
  }

  &.host {
    border-color: rgba(184, 155, 107, 0.2);
  }

  .player-info {
    flex: 1;

    .player-name {
      font-size: 15px;
      color: #eaeaea;
      display: block;
    }

    .player-status {
      .badge {
        font-size: 11px;
        padding: 1px 10px;
        border-radius: 10px;

        &.host {
          color: #b89b6b;
          background: rgba(184, 155, 107, 0.1);
        }

        &.ready {
          color: #4caf50;
          background: rgba(76, 175, 80, 0.1);
        }

        &.unready {
          color: #666;
          background: rgba(255, 255, 255, 0.04);
        }
      }
    }
  }

  .player-actions {
    display: flex;
    gap: 6px;
  }
}

// 答题内容容器
.questions-content {
  flex: 1;
  overflow: hidden;
  padding: 0 4px;
}

.role-badge {
  font-size: 10px;
  color: #b89b6b;
  background: rgba(184, 155, 107, 0.12);
  padding: 0 8px;
  border-radius: 8px;
  margin-left: 4px;
}

// ============================================================
// DM 主持人控制面板样式
// ============================================================
.dm-control-panel {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 20px;
  background: rgba(184, 155, 107, 0.04);
  border: 1px solid rgba(184, 155, 107, 0.08);
  border-radius: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
  gap: 8px;

  .dm-control-left {
    display: flex;
    align-items: center;
    gap: 10px;

    .dm-icon {
      font-size: 20px;
    }

    .dm-title {
      font-size: 14px;
      font-weight: 500;
      color: #eaeaea;
    }

    .dm-status {
      font-size: 12px;
      padding: 2px 12px;
      border-radius: 12px;
      background: rgba(255, 255, 255, 0.04);
      color: #555;

      &.active {
        background: rgba(76, 175, 80, 0.15);
        color: #4caf50;
      }

      &.enabled {
        background: rgba(184, 155, 107, 0.12);
        color: #b89b6b;
      }
    }
  }

  .dm-control-right {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }
}

.dm-log-container {
  max-height: 120px;
  overflow-y: auto;
  padding: 8px 12px;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 8px;
  margin-bottom: 12px;
  font-family: 'Consolas', monospace;
  font-size: 12px;
  line-height: 1.8;

  &::-webkit-scrollbar {
    width: 4px;
  }

  &::-webkit-scrollbar-thumb {
    background: rgba(255, 255, 255, 0.06);
    border-radius: 4px;
  }

  .dm-log-item {
    color: #888;
    border-bottom: 1px solid rgba(255, 255, 255, 0.02);
    padding: 1px 0;
  }
}

@media (max-width: 820px) {
  .game-layout {
    flex-direction: column;
    height: auto;
  }

  .player-list-sidebar {
    width: 100%;
    max-height: 200px;
  }

  .chat-area {
    height: 450px;
  }

  .self-tabs {
    padding: 0 12px;

    .self-tab {
      padding: 8px 12px 8px 0;
      margin-right: 12px;
      font-size: 13px;
    }
  }


  .stage-progress-bar {
    flex-direction: column;
    align-items: stretch;
    gap: 8px;
    padding: 12px 16px;

    .stage-progress-left {
      justify-content: space-between;
    }

    .stage-progress-center {
      .progress-track {
        min-width: 40px;
      }
    }

    .stage-progress-right {
      justify-content: center;
    }
  }
}

/* 控制悬浮球（科技感玻璃拟态） */
.ctrl-float {
  position: fixed;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: grab;
  transition: all .3s cubic-bezier(.16, 1, .3, 1);
  user-select: none;
  z-index: 100001;
  backdrop-filter: blur(20px)
}

.ctrl-float:hover {
  transform: scale(1.12) translateY(-2px)
}

.ctrl-float:active {
  cursor: grabbing;
  transform: scale(.96)
}

.ctrl-float.voice-btn {
  background: linear-gradient(135deg, rgba(0, 212, 255, .3), rgba(59, 130, 246, .3));
  border: 1px solid rgba(0, 212, 255, .4);
  box-shadow: 0 0 0 1px rgba(0, 212, 255, .1), 0 4px 24px rgba(0, 212, 255, .2), inset 0 1px 0 rgba(255, 255, 255, .1)
}

.ctrl-float.bgm-btn {
  background: linear-gradient(135deg, rgba(236, 72, 153, .3), rgba(139, 92, 246, .3));
  border: 1px solid rgba(236, 72, 153, .4);
  box-shadow: 0 0 0 1px rgba(236, 72, 153, .1), 0 4px 24px rgba(236, 72, 153, .2), inset 0 1px 0 rgba(255, 255, 255, .1)
}

.ctrl-float-ring {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  animation: ctrlPulse 2.5s ease-in-out infinite
}

.ctrl-float.voice-btn .ctrl-float-ring {
  background: radial-gradient(circle, rgba(0, 212, 255, .4) 0%, transparent 70%)
}

.ctrl-float.bgm-btn .ctrl-float-ring {
  background: radial-gradient(circle, rgba(236, 72, 153, .4) 0%, transparent 70%)
}

.ctrl-float-ring2 {
  position: absolute;
  inset: -6px;
  border-radius: 50%;
  animation: ctrlWave 2.5s ease-out infinite
}

.ctrl-float.voice-btn .ctrl-float-ring2 {
  border: 1px solid rgba(0, 212, 255, .3)
}

.ctrl-float.bgm-btn .ctrl-float-ring2 {
  border: 1px solid rgba(236, 72, 153, .3)
}

.ctrl-float-ring3 {
  position: absolute;
  inset: -12px;
  border-radius: 50%;
  animation: ctrlWave 2.5s ease-out infinite .8s
}

.ctrl-float.voice-btn .ctrl-float-ring3 {
  border: 1px solid rgba(0, 212, 255, .15)
}

.ctrl-float.bgm-btn .ctrl-float-ring3 {
  border: 1px solid rgba(236, 72, 153, .15)
}

@keyframes ctrlPulse {

  0%,
  100% {
    transform: scale(1);
    opacity: .6
  }

  50% {
    transform: scale(1.15);
    opacity: .2
  }
}

@keyframes ctrlWave {
  0% {
    transform: scale(1);
    opacity: .8
  }

  100% {
    transform: scale(1.8);
    opacity: 0
  }
}

.ctrl-float-icon {
  font-size: 24px;
  position: relative;
  z-index: 1;
  filter: drop-shadow(0 2px 4px rgba(0, 0, 0, .2))
}

.ctrl-panel {
  position: absolute;
  left: 72px;
  top: 50%;
  transform: translateY(-50%);
  background: rgba(255, 255, 255, .96);
  backdrop-filter: blur(20px);
  border-radius: 16px;
  box-shadow: 0 8px 40px rgba(0, 0, 0, .12), 0 0 0 1px rgba(255, 255, 255, .6);
  padding: 16px;
  min-width: 260px;
  max-height: 420px;
  overflow-y: auto
}

.ctrl-panel.voice-panel {
  min-width: 340px
}

.ctrl-panel.bgm-panel {
  display: flex;
  flex-direction: column;
  gap: 10px
}

.ctrl-panel-title {
  font-size: 14px;
  font-weight: 700;
  color: #1a1a2e;
  margin-bottom: 4px
}

.ctrl-panel-info {
  font-size: 12px;
  color: #999
}

.ctrl-panel-slider {
  display: flex;
  align-items: center;
  gap: 8px
}

.ctrl-panel-enter-active,
.ctrl-panel-leave-active {
  transition: all .25s cubic-bezier(.16, 1, .3, 1)
}

.ctrl-panel-enter-from,
.ctrl-panel-leave-to {
  opacity: 0;
  transform: translateY(-50%) translateX(-10px) scale(.96)
}

/* 控制行头部 */
.control-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  cursor: pointer;
  user-select: none;
  background: rgba(255, 255, 255, 0.02);
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);
}

.control-header:hover {
  background: rgba(255, 255, 255, 0.04);
}

.control-title {
  font-size: 14px;
  color: #b89b6b;
  font-weight: 500;
}

.collapse-icon {
  color: #888;
  font-size: 16px;
  transition: transform 0.3s ease;
}

.collapse-icon.rotated {
  transform: rotate(-180deg);
}

/* 控制内容区 */
.control-content {
  padding: 12px 16px;
}

/* 折叠状态 */
.control-row.collapsed {
  max-height: 44px;

  .control-header {
    border-bottom: none;
  }
}

/* 适配原来的 voice-row 和 bgm-bar 样式 */
.voice-row .control-content {
  padding: 0; // 语音组件自己有内边距
}

.bgm-bar .control-content {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
}
</style>