<template>
  <div class="rooms-page">
    <NavBar />

    <main class="main-content">
      <!-- 页面标题 -->
      <div class="page-header">
        <div class="header-left">
          <h1>游戏大厅</h1>
          <span class="online-count">
            <span class="dot"></span>
            {{ onlineCount }} 人在线
          </span>
        </div>
        <div class="header-actions">
          <el-button class="btn-join-f2f" @click="showJoinF2FDialog = true">
            <el-icon>
              <Key />
            </el-icon>
            输入口令
          </el-button>
          <el-button class="btn-match" @click="quickMatch">
            <el-icon>
              <Search />
            </el-icon>
            快速匹配
          </el-button>
          <el-button type="primary" class="btn-create" @click="showCreateDialog = true">
            <el-icon>
              <Plus />
            </el-icon>
            创建房间
          </el-button>
        </div>
      </div>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-tabs">
          <el-button v-for="tab in statusTabs" :key="tab.key" :type="activeStatus === tab.key ? 'primary' : 'plain'"
            size="small" class="filter-btn" @click="activeStatus = tab.key">
            {{ tab.label }}
            <span class="count-badge" v-if="false"></span>
          </el-button>
        </div>
        <div class="filter-right">
          <el-input v-model="searchKeyword" placeholder="搜索房间名..." prefix-icon="Search" size="small"
            class="search-input" clearable />
        </div>
      </div>

      <!-- 我的房间（有上次的房间时显示） -->
      <div v-if="lastRoomId" class="my-room-section">
        <div class="my-room-card">
          <div class="my-room-icon">🏠</div>
          <div class="my-room-info">
            <div class="my-room-title">你有一场正在进行的游戏</div>
            <div class="my-room-desc">上次离开的房间：{{ lastRoomId }}</div>
          </div>
          <el-button type="primary" @click="rejoinLastRoom" class="btn-rejoin">
            <el-icon><VideoPlay /></el-icon>
            重新加入
          </el-button>
          <el-button size="small" text @click="clearLastRoom" class="btn-clear">清除记录</el-button>
        </div>
      </div>

      <!-- 房间列表 -->
      <div class="room-grid" v-loading="loading">
        <div v-for="room in filteredRooms" :key="room.room_id" class="room-card"
          :class="{
            ended: room.room_status === 2,
            'is-f2f': isF2FRoom(room),
            'f2f-clickable': isF2FRoom(room) && room.room_status === 0
          }"
          @click="onF2FRoomClick(room)">
          <div class="room-cover" :style="{ background: room.coverBg || 'linear-gradient(135deg, #1a1a1a, #3a3a3a)' }">
            <span class="room-status" :class="getStatusClass(room.room_status)">
              {{ getStatusText(room.room_status) }}
            </span>
            <span class="f2f-badge" v-if="isF2FRoom(room)">
              <el-icon><Key /></el-icon> 面对面
            </span>
            <span class="room-players">
              <el-icon>
                <User />
              </el-icon>
              {{ room.current_player }}/{{ room.max_player }}
            </span>
          </div>

          <div class="room-body">
            <div class="room-top">
              <h3>{{ room.room_name }}</h3>
              <span class="room-no">#{{ room.room_no }}</span>
            </div>

            <div class="room-info">
              <span class="host">
                <el-icon>
                  <User />
                </el-icon>
                {{ room.host_name || '主持人' }}
              </span>
              <span class="script-name">{{ room.script_name || '未知剧本' }}</span>
              <span class="stage-tag" v-if="room.room_status === 1">
                {{ getStageText(room.current_stage) }}
              </span>
            </div>

            <div class="room-players-list">
              <el-avatar v-for="(player, idx) in room.players" :key="idx" :size="28"
                :style="{ background: player.color || 'rgba(255,255,255,0.06)' }">
                {{ player.name?.charAt(0) || '?' }}
              </el-avatar>
              <span v-if="room.current_player < room.max_player" class="empty-slot">
                +{{ room.max_player - room.current_player }} 空位
              </span>
            </div>

            <div class="room-actions">
              <!-- 面对面房间：显示"输入口令"按钮 -->
              <el-button v-if="isF2FRoom(room) && room.room_status === 0" size="small" class="btn-join-f2f-card"
                @click.stop="onF2FRoomClick(room)">
                <el-icon><Key /></el-icon>
                输入口令加入
              </el-button>
              <el-button v-else-if="!isF2FRoom(room) && room.room_status === 0" type="primary" size="small" class="btn-join"
                @click="onJoinRoomClick(room)">
                加入房间
              </el-button>
              <el-button v-else-if="room.room_status === 1" size="small" class="btn-spectate"
                @click="spectateRoom(room.room_id)">
                围观
              </el-button>
              <el-button v-else size="small" disabled class="btn-ended">
                已结束
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-if="filteredRooms.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无房间">
          <el-button type="primary" @click="showCreateDialog = true" class="btn-create-empty">
            <el-icon>
              <Plus />
            </el-icon>
            创建第一个房间
          </el-button>
        </el-empty>
      </div>
    </main>

    <BottomNav />

    <!-- ============================================================ -->
    <!-- 创建房间弹窗 -->
    <!-- ============================================================ -->
    <el-dialog v-model="showCreateDialog" title="创建房间" width="520px" :close-on-click-modal="false" class="create-dialog"
      destroy-on-close>
      <!-- 创建方式切换 -->
      <div class="create-mode-tabs">
        <el-button v-for="mode in createModes" :key="mode.key" :type="createMode === mode.key ? 'primary' : 'plain'"
          size="default" class="mode-btn" @click="createMode = mode.key">
          <el-icon>
            <component :is="mode.icon" />
          </el-icon>
          {{ mode.label }}
        </el-button>
      </div>

      <!-- ===== 方式一：普通建房 ===== -->
      <template v-if="createMode === 'normal'">
        <el-form :model="createForm" label-position="top" class="create-form">
          <el-form-item label="房间名称">
            <el-input v-model="createForm.room_name" placeholder="输入房间名称，如：长安诡事录-新手车" maxlength="50" />
          </el-form-item>

          <el-form-item label="选择剧本" required>
            <el-select v-model="createForm.script_id" placeholder="请选择剧本" style="width: 100%" @change="onScriptChange">
              <el-option v-for="script in availableScripts" :key="script.scriptId" :label="script.scriptName"
                :value="script.scriptId" />
            </el-select>
          </el-form-item>

          <!-- 玩家人数 - 由剧本决定，只读展示 -->
          <el-form-item label="玩家人数">
            <div class="player-count-display">
              <span class="count-number">{{ selectedScriptPlayerCount }}</span>
              <span class="count-hint">人（由剧本决定）</span>
            </div>
          </el-form-item>

          <el-form-item label="房间密码（选填）">
            <el-input v-model="createForm.password" placeholder="留空表示无密码" maxlength="20" show-password />
          </el-form-item>
        </el-form>
      </template>

      <!-- ===== 方式二：面对面建房 ===== -->
      <template v-if="createMode === 'face2face'">
        <el-form :model="faceForm" label-position="top" class="create-form">
         <el-form-item label="房间口令" required>
          <div class="password-input-group">
            <el-input v-model="faceForm.password" placeholder="点击右侧按钮生成口令" maxlength="6" size="large"
        class="password-input" readonly />
            <el-button type="primary" size="large" class="generate-btn" @click="generatePassword">
        生成口令
          </el-button>
        </div>
    <span class="field-hint">点击「生成口令」获取6位数字，其他人凭此口令加入你的房间</span>
</el-form-item>

          <el-form-item label="选择剧本" required>
            <el-select v-model="faceForm.script_id" placeholder="请选择剧本" style="width: 100%"
              @change="onFaceScriptChange">
              <el-option v-for="script in availableScripts" :key="script.scriptId" :label="script.scriptName"
                :value="script.scriptId" />
            </el-select>
          </el-form-item>

          <!-- 玩家人数 - 由剧本决定，只读展示 -->
          <el-form-item label="玩家人数">
            <div class="player-count-display">
              <span class="count-number">{{ selectedFaceScriptPlayerCount }}</span>
              <span class="count-hint">人（由剧本决定）</span>
            </div>
          </el-form-item>

          <div class="face-info">
            <el-alert title="面对面建房" type="info" description="创建后，其他人输入6位口令即可加入同一房间，适合线下朋友一起玩。" show-icon
              :closable="false" />
          </div>
        </el-form>
      </template>

      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreateRoom" class="btn-create-confirm">
          创建房间
        </el-button>
      </template>
    </el-dialog>

    <!-- ============================================================ -->
    <!-- 输入口令弹窗（面对面加入房间） -->
    <!-- ============================================================ -->
    <el-dialog v-model="showJoinF2FDialog" title="输入口令加入房间" width="440px" :close-on-click-modal="false"
      :close-on-press-escape="false" class="join-f2f-dialog" destroy-on-close>
      <div class="join-f2f-body">
        <div class="join-f2f-icon">
          <el-icon :size="48"><Key /></el-icon>
        </div>
        <p class="join-f2f-desc">请输入好友分享给你的6位数字口令，加入面对面房间</p>

        <div class="code-input-group">
          <el-input
            v-model="joinF2FCode"
            maxlength="6"
            size="large"
            class="code-input"
            placeholder="输入6位口令"
            @input="onCodeInput"
            @keyup.enter="handleJoinF2F"
          />
        </div>

        <div class="code-status" v-if="codeCheckResult !== null">
          <span v-if="codeCheckResult" class="code-valid">✅ 口令有效</span>
          <span v-else class="code-invalid">❌ 口令无效或已过期</span>
        </div>
      </div>

      <template #footer>
        <el-button @click="showJoinF2FDialog = false">取消</el-button>
        <el-button type="primary" :disabled="joinF2FCode.length !== 6" :loading="joiningF2F" class="btn-join-f2f-confirm" @click="handleJoinF2F">
          加入房间
        </el-button>
      </template>
    </el-dialog>

    <!-- ============================================================ -->
    <!-- 输入房间密码弹窗（有密码的房间加入时需要） -->
    <!-- ============================================================ -->
    <el-dialog v-model="showPasswordDialog" title="输入房间密码" width="400px" :close-on-click-modal="false"
      :close-on-press-escape="false" class="password-dialog" destroy-on-close>
      <div class="password-dialog-body">
        <div class="password-dialog-icon">
          <svg viewBox="0 0 24 24" width="40" height="40" fill="none" stroke="#b89b6b" stroke-width="1.5">
            <rect x="3" y="11" width="18" height="11" rx="2" ry="2"/>
            <path d="M7 11V7a5 5 0 0 1 10 0v4"/>
            <circle cx="12" cy="16" r="1.5" fill="#b89b6b"/>
            <path d="M12 16v2" stroke="#b89b6b"/>
          </svg>
        </div>
        <p class="password-dialog-desc">该房间已设置密码，请输入密码后加入</p>
        <p class="password-dialog-room">{{ passwordRoom?.room_name }} <span class="room-no-small">#{{ passwordRoom?.room_no }}</span></p>

        <div class="password-input-group">
          <el-input
            v-model="joinPassword"
            type="password"
            maxlength="20"
            size="large"
            class="password-input-field"
            placeholder="请输入房间密码"
            show-password
            @keyup.enter="handleJoinWithPassword"
          />
        </div>
      </div>

      <template #footer>
        <el-button @click="showPasswordDialog = false">取消</el-button>
        <el-button type="primary" :disabled="!joinPassword.trim()" :loading="joiningWithPassword" class="btn-password-confirm" @click="handleJoinWithPassword">
          加入房间
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Plus, User, Key, Monitor, VideoPlay } from '@element-plus/icons-vue'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import { useRouter } from 'vue-router'
import { createRoom, joinRoom as joinRoomApi, getRoomList } from '@/api/room'
import { getScriptList } from '@/api/script'

// ========== 引入 WebSocket 服务 ==========
import wsService from '@/services/websocket'
import type { RoomUpdateData, RoomDismissData } from '@/services/websocket'
import { createFace2Face, joinFace2Face,checkFace2Face  } from '@/api/face2face'

const router = useRouter()

// 上次的房间
const lastRoomId = ref<string | null>(localStorage.getItem('currentRoomId'))

const rejoinLastRoom = () => {
  if (lastRoomId.value) {
    router.push(`/room/${lastRoomId.value}`)
  }
}

const clearLastRoom = () => {
  localStorage.removeItem('currentRoomId')
  lastRoomId.value = null
  ElMessage.success('已清除记录')
}

// ================================================================
// 类型定义
// ================================================================
interface RoomPlayer {
  name: string
  color?: string
}

interface Room {
  room_id: string
  room_name: string
  room_no: string
  script_id: number
  script_name?: string
  host_id: number
  host_name?: string
  max_player: number
  current_player: number
  room_status: number
  current_round: number
  current_stage: 'waiting' | 'reading' | 'discussion' | 'searching' | 'voting' | 'result'|'review'
  start_time: string | null
  end_time: string | null
  password: string | null
  create_time: string
  players?: RoomPlayer[]
  coverBg?: string
}

interface ScriptOption {
  scriptId: number
  scriptName: string
  playerCount: number
  status: number
}

// ================================================================
// 状态
// ================================================================
const loading = ref(false)
const loadingScripts = ref(false)
const rooms = ref<Room[]>([])
const availableScripts = ref<ScriptOption[]>([])
const searchKeyword = ref('')
const activeStatus = ref<string>('all')
const showCreateDialog = ref(false)
const onlineCount = ref(5)

// ================================================================
// 面对面加入房间（输入口令）
// ================================================================
const showJoinF2FDialog = ref(false)
const joinF2FCode = ref('')
const codeCheckResult = ref<boolean | null>(null)
const joiningF2F = ref(false)
let checkTimer: number | null = null

// ================================================================
// 有密码的房间加入（输入密码）
// ================================================================
const showPasswordDialog = ref(false)
const joinPassword = ref('')
const joiningWithPassword = ref(false)
const passwordRoom = ref<Room | null>(null)

const onCodeInput = () => {
  // 只保留数字，最多6位
  joinF2FCode.value = joinF2FCode.value.replace(/\D/g, '').slice(0, 6)
  codeCheckResult.value = null

  // 输入满6位时自动检测口令有效性
  if (joinF2FCode.value.length === 6) {
    if (checkTimer) clearTimeout(checkTimer)
    checkTimer = window.setTimeout(async () => {
      try {
        const res = await checkFace2Face(joinF2FCode.value)
        codeCheckResult.value = !!(res as any).data
      } catch {
        codeCheckResult.value = false
      }
    }, 500)
  }
}

const handleJoinF2F = async () => {
  if (joinF2FCode.value.length !== 6) {
    ElMessage.warning('请输入完整的6位口令')
    return
  }

  joiningF2F.value = true
  try {
    const res = await joinFace2Face(joinF2FCode.value)
    const joinData = (res as any).data || res
    const roomId = joinData.roomId || joinData
    ElMessage.success('加入房间成功！')
    showJoinF2FDialog.value = false
    joinF2FCode.value = ''
    codeCheckResult.value = null
    router.push(`/room/${roomId}`)
  } catch (error: any) {
    console.error('加入面对面房间失败:', error)
    ElMessage.error(error.response?.data?.message || error.message || '加入房间失败，请核对口令')
  } finally {
    joiningF2F.value = false
  }
}

// ================================================================
// 创建模式
// ================================================================
const createModes = [
  { key: 'normal', label: '普通建房', icon: Monitor },
  { key: 'face2face', label: '面对面建房', icon: Key }
]
const createMode = ref<string>('normal')

// ================================================================
// 状态Tab
// ================================================================
const statusTabs = [
  { key: 'all', label: '全部' },
  { key: '0', label: '等待中' },
  { key: '1', label: '游戏中' },
  { key: '2', label: '已结束' }
]

// ================================================================
// 状态映射
// ================================================================
const getStatusText = (status: number): string => {
  const map: Record<number, string> = {
    0: '等待中',
    1: '游戏中',
    2: '已结束'
  }
  return map[status] || '未知'
}

const getStatusClass = (status: number): string => {
  const map: Record<number, string> = {
    0: 'waiting',
    1: 'playing',
    2: 'ended'
  }
  return map[status] || ''
}

const getStageText = (stage: string): string => {
  const map: Record<string, string> = {
    waiting: '等待开始',
    reading: '阅读剧本',
    discussion: '讨论阶段',
    searching: '搜证阶段',
    voting: '投票阶段',
    result: '结算阶段'
  }
  return map[stage] || stage
}

// ================================================================
// 普通建房表单
// ================================================================
const createForm = ref({
  room_name: '',
  script_id: null as number | null,
  password: ''
})

// ================================================================
// 面对面建房表单
// ================================================================
const faceForm = ref({
  password: '',
  script_id: null as number | null
})

// ================================================================
// 计算属性：选中剧本的人数
// ================================================================
const selectedScriptPlayerCount = computed(() => {
  if (!createForm.value.script_id) return '--'
  const script = availableScripts.value.find(s => s.scriptId === createForm.value.script_id)
  return script?.playerCount ?? '--'
})

const selectedFaceScriptPlayerCount = computed(() => {
  if (!faceForm.value.script_id) return '--'
  const script = availableScripts.value.find(s => s.scriptId === faceForm.value.script_id)
  return script?.playerCount ?? '--'
})

// ================================================================
// 选择剧本时的回调
// ================================================================
const onScriptChange = (scriptId: number) => {
  // 可以在这里做一些额外逻辑
}

const onFaceScriptChange = (scriptId: number) => {
  // 可以在这里做一些额外逻辑
}

// ================================================================
// 口令格式化
// ================================================================
const formatPassword = () => {
  faceForm.value.password = faceForm.value.password.replace(/\D/g, '').slice(0, 6)
}

const generatePassword = async () => {
  if (!faceForm.value.script_id) {
    ElMessage.warning('请先选择剧本')
    return
  }
  try {
    console.log('🎲 点击生成口令，scriptId =', faceForm.value.script_id)
    const res = await createFace2Face(faceForm.value.script_id)
    const code = (res as any).data
    faceForm.value.password = code
    console.log('🎲 后端生成口令：', code)
    ElMessage.success('口令已生成')
  } catch (error: any) {
    console.error('生成口令失败:', error)
    ElMessage.error(error.message || '生成口令失败')
  }
}

// ================================================================
// 加载房间列表
// ================================================================
const loadRooms = async () => {
  loading.value = true
  try {
    const res = await getRoomList()
    console.log('📦 房间列表响应:', res)  // ← 加这行
    const list = res.data || []
    console.log('📋 原始列表数据:', list)  // ← 加这行
    rooms.value = list.map((item: any) => {
      console.log('🔍 单条数据:', item)  // ← 加这行
      return convertRoomData(item)
    })
  } catch (error) {
    console.error('加载房间列表失败:', error)
  } finally {
    loading.value = false
  }
}

/**
 * 把后端的驼峰数据转成前端的下划线格式
 */
const convertRoomData = (item: any): Room => {
  console.log('🔍 原始数据:', item)
  return {
    room_id: item.roomId,
    room_name: item.roomName,
    room_no: item.roomNo,
    script_id: item.scriptId,
    script_name: item.scriptName,
    host_id: item.hostId,
    host_name: item.hostNickname,
    max_player: item.playerCount || item.maxPlayer,
    current_player: item.currentPlayer,
    room_status: item.roomStatus ?? 0,
    current_round: item.currentRound || 0,
    current_stage: item.currentStage || 'waiting',
    start_time: item.startTime || null,
    end_time: item.endTime || null,
    password: item.hasPassword ? '***' : null,
    create_time: item.createTime || '',
    coverBg: item.scriptCover ? `url(${item.scriptCover})` : 'linear-gradient(135deg, #1a1a1a, #3a3a3a)',
    players: item.players?.map((p: any) => ({ name: p.nickname, color: '#666' })) || []
  }
}

// ================================================================
// 加载剧本列表
// ================================================================
const loadScripts = async () => {
  loadingScripts.value = true
  try {
    const res = await getScriptList()
    const pageData = res.data as any
    const list = pageData?.records || []

    availableScripts.value = list
      .filter((item: any) => item.status === 1)
      .map((item: any) => ({
        scriptId: item.scriptId,
        scriptName: item.scriptName,
        playerCount: item.playerCount,
        status: item.status
      }))

    if (availableScripts.value.length === 0) {
      ElMessage.warning('暂无已上架的剧本，请先上架剧本')
    }
  } catch (error) {
    console.error('加载剧本列表失败:', error)
    ElMessage.error('加载剧本列表失败')
  } finally {
    loadingScripts.value = false
  }
}

// ============================================================
// 创建房间 - 支持普通建房 + 面对面建房
// ============================================================
const handleCreateRoom = async () => {
  if (createMode.value === 'normal') {
    // ========== 普通建房 ==========
    if (!createForm.value.room_name.trim()) {
      ElMessage.warning('请输入房间名称')
      return
    }
    if (!createForm.value.script_id) {
      ElMessage.warning('请选择剧本')
      return
    }

    const script = availableScripts.value.find(s => s.scriptId === createForm.value.script_id)
    if (!script) {
      ElMessage.error('剧本不存在')
      return
    }

    try {
      const res = await createRoom({
        scriptId: createForm.value.script_id,
        roomName: createForm.value.room_name,
        password: createForm.value.password || undefined
      })

      const data = res.data
      ElMessage.success(`房间「${createForm.value.room_name}」创建成功！`)
      showCreateDialog.value = false

      createForm.value = { room_name: '', script_id: null, password: '' }

      router.push(`/room/${data.roomId}`)
    } catch (error: any) {
      console.error('创建房间失败:', error)
      ElMessage.error(error.message || '创建房间失败')
    }
} else {
    // ========== 面对面建房 ==========
    // ✅ 修改：口令必须由后端生成，前端只展示，不允许用户自定义
    // 原因：用户自己输入的口令和后端create返回的code不是同一个，逻辑完全割裂
    if (!faceForm.value.script_id) {
      ElMessage.warning('请选择剧本')
      return
    }

    const script = availableScripts.value.find(s => s.scriptId === faceForm.value.script_id)
    if (!script) {
      ElMessage.error('剧本不存在')
      return
    }

    try {
      // ✅ 修改：直接用「生成口令」按钮创建好的 code，不再重复创建
      const code = faceForm.value.password
      console.log('🎲 面对面建房：使用已生成的口令 code =', code)

      if (!code || code.length !== 6) {
        ElMessage.warning('请先生成房间口令')
        return
      }

      // 房主自己加入这个口令的房间 → 后端会懒加载创建正式数据库房间
      console.log('🎲 面对面建房：房主开始加入房间 code =', code)
      const joinRes = await joinFace2Face(code)
      console.log('🎲 面对面建房：加入返回结果 =', joinRes)
      
      const joinData = (joinRes as any).data || joinRes
      const roomId = joinData.roomId || joinData

      ElMessage.success(`面对面房间创建成功！口令：${code}`)
      showCreateDialog.value = false
      faceForm.value = { password: '', script_id: null }
      router.push(`/room/${roomId}`)
    } catch (error: any) {
      console.error('❌ 面对面建房失败:', error)
      // ✅ 新增：打印完整错误信息，方便调试
      if (error.response) {
        console.log('❌ 后端返回错误详情:', error.response.data)
      }
      ElMessage.error(error.message || '操作失败，请重试')
      }
    }
  }

// ================================================================
// 筛选逻辑
// ================================================================
const filteredRooms = computed(() => {
  let result = [...rooms.value]

  if (activeStatus.value !== 'all') {
    result = result.filter(r => String(r.room_status) === activeStatus.value)
  }

  if (searchKeyword.value.trim()) {
    const keyword = searchKeyword.value.trim().toLowerCase()
    result = result.filter(r =>
      r.room_name.toLowerCase().includes(keyword) ||
      r.room_no.toLowerCase().includes(keyword)
    )
  }

  return result
})

// ================================================================
// 方法
// ================================================================
const quickMatch = async () => {
  ElMessage.info('正在匹配房间...')
  await new Promise(resolve => setTimeout(resolve, 1500))
  ElMessage.success('匹配成功！已加入「长安诡事录 · 新手车」')
}

const joinRoom = async (roomId: string, password?: string) => {
  const room = rooms.value.find(r => r.room_id === roomId)
  if (!room) {
    ElMessage.error('房间不存在')
    return
  }
  
  try {
    const res = await joinRoomApi({ 
      roomNo: room.room_no,
      password: password || '' 
    })
    console.log('✅ joinRoom 成功:', res)  // ← 加这行
    const roomIdResult = res.data || res
    router.push(`/room/${roomIdResult}`)
  } catch (error: any) {
    console.error('❌ joinRoom 失败:', error)  // ← 加这行，看具体错误
    ElMessage.error(error.message || '加入房间失败')
  }
}

const spectateRoom = (roomId: string) => {
  ElMessage.info('围观模式：你将以观众身份观看游戏进程')
}

/**
 * 点击"加入房间"按钮：有密码则弹出密码弹窗，无密码直接加入
 */
const onJoinRoomClick = (room: Room) => {
  // 检查是否有密码：password 为 '***' 表示有密码
  if (room.password === '***') {
    passwordRoom.value = room
    joinPassword.value = ''
    showPasswordDialog.value = true
  } else {
    joinRoom(room.room_id, '')
  }
}

/**
 * 输入密码后点击"加入房间"
 */
const handleJoinWithPassword = async () => {
  if (!passwordRoom.value) return
  if (!joinPassword.value.trim()) {
    ElMessage.warning('请输入房间密码')
    return
  }

  joiningWithPassword.value = true
  try {
    const res = await joinRoomApi({
      roomNo: passwordRoom.value.room_no,
      password: joinPassword.value
    })
    const roomIdResult = res.data || res
    ElMessage.success('加入房间成功！')
    showPasswordDialog.value = false
    passwordRoom.value = null
    joinPassword.value = ''
    router.push(`/room/${roomIdResult}`)
  } catch (error: any) {
    console.error('加入房间失败:', error)
    ElMessage.error(error.response?.data?.message || error.message || '密码错误，加入房间失败')
  } finally {
    joiningWithPassword.value = false
  }
}

/**
 * 判断是否为面对面建群房间
 * 后端创建面对面房间时默认房间名为"面对面房间"
 */
const isF2FRoom = (room: Room): boolean => {
  return room.room_name === '面对面房间'
}

/**
 * 点击面对面房间卡片或按钮时，弹出输入口令弹窗
 */
const onF2FRoomClick = (room: Room) => {
  if (isF2FRoom(room) && room.room_status === 0) {
    showJoinF2FDialog.value = true
  }
}

// ================================================================
// WebSocket 相关逻辑
// ================================================================

/**
 * 处理新房间消息
 */
const handleNewRoom = (data: RoomUpdateData) => {
  console.log('[大厅] 收到新房间:', data.roomName)

  // 检查是否已经存在（防止重复）
  const exists = rooms.value.some(r => r.room_id === data.roomId)
  if (exists) return

  // 把后端的驼峰数据转成前端的下划线格式，插入到列表最前面
  const newRoom = convertRoomData(data)
  rooms.value.unshift(newRoom)
}

/**
 * 处理房间更新消息（人数变了、状态变了）
 */
const handleRoomUpdate = (data: RoomUpdateData) => {
  console.log('[大厅] 房间更新:', data.roomId)

  const index = rooms.value.findIndex(r => r.room_id === data.roomId)
  if (index !== -1) {
    // 只更新变化的字段，保留其他字段
    rooms.value[index] = {
      ...rooms.value[index],
      current_player: data.currentPlayer ?? rooms.value[index].current_player,
      room_status: data.roomStatus ?? rooms.value[index].room_status
    }
  }
}

/**
 * 处理房间解散消息
 */
const handleRoomDismiss = (data: RoomDismissData) => {
  console.log('[大厅] 房间解散:', data.roomId)

  // 从列表中移除
  rooms.value = rooms.value.filter(r => r.room_id !== data.roomId)

  // 如果当前用户就在这个房间，清除记录
  if (localStorage.getItem('currentRoomId') === data.roomId) {
    localStorage.removeItem('currentRoomId')
    lastRoomId.value = null
  }
}

/**
 * 初始化 WebSocket
 */
const initWebSocket = () => {
  const userId = Number(localStorage.getItem('userId') || 0)
  if (!userId) {
    console.warn('[大厅] 未登录，不连接 WebSocket')
    return
  }

  // 连接大厅频道（roomId = 'lobby'）
  wsService.connect(userId, 'lobby')

  // 监听消息
  wsService.on('new_room', handleNewRoom)
  wsService.on('room_update', handleRoomUpdate)
  wsService.on('room_dismiss', handleRoomDismiss)
}

/**
 * 销毁 WebSocket
 */
const destroyWebSocket = () => {
  // 取消监听
  wsService.off('new_room', handleNewRoom)
  wsService.off('room_update', handleRoomUpdate)
  wsService.off('room_dismiss', handleRoomDismiss)

  // 注意：不要直接 disconnect()，因为用户可能还要去其他页面用
  // 如果确定离开大厅就断开，可以取消下面的注释
  // wsService.disconnect()
}

// ================================================================
// 生命周期
// ================================================================
let pollTimer: number | null = null

onMounted(() => {
  // 1. 先加载一次数据
  loadRooms()
  loadScripts()

  // 2. 初始化 WebSocket（实时更新）
  initWebSocket()

  // 3. 兜底轮询（30秒一次，防止 WebSocket 丢消息）
  pollTimer = window.setInterval(() => {
    loadRooms()
  }, 30000)
})

onUnmounted(() => {
  // 清理定时器
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }

  if (checkTimer) {
    clearTimeout(checkTimer)
    checkTimer = null
  }

  // 清理 WebSocket 监听
  destroyWebSocket()
})
</script>

<style scoped lang="scss">
// ============================================================
// 玩家人数展示（只读）
// ============================================================
.player-count-display {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 8px;

  .count-number {
    font-size: 18px;
    font-weight: 600;
    color: #b89b6b;
  }

  .count-hint {
    font-size: 13px;
    color: #555;
  }
}

// ============================================================
// 页面样式
// ============================================================
.rooms-page {
  min-height: 100vh;
  background: #0d0d0f;
  padding-bottom: 80px;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 80px 28px 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 24px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 16px;

    h1 {
      font-size: 26px;
      font-weight: 600;
      color: #eaeaea;
    }

    .online-count {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      color: #666;
      background: rgba(255, 255, 255, 0.04);
      padding: 4px 14px;
      border-radius: 20px;
      border: 1px solid rgba(255, 255, 255, 0.04);

      .dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: #4caf50;
        animation: pulse-dot 2s infinite;
      }
    }
  }

  .header-actions {
    display: flex;
    gap: 10px;

    .btn-match {
      background: rgba(255, 255, 255, 0.04);
      border: 1px solid rgba(255, 255, 255, 0.06);
      color: #aaa;
      border-radius: 8px;

      &:hover {
        background: rgba(255, 255, 255, 0.08);
        color: #eaeaea;
      }
    }

    .btn-create {
      background: #b89b6b;
      border: none;
      color: #0d0d0f;
      border-radius: 8px;
      font-weight: 500;

      &:hover {
        background: #c9ae7e;
      }
    }
  }
}

@keyframes pulse-dot {

  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0.3;
  }
}

.my-room-section {
  margin-bottom: 20px;
}

.my-room-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 20px;
  background: linear-gradient(135deg, rgba(79, 70, 229, 0.15), rgba(184, 155, 107, 0.1));
  border: 1px solid rgba(79, 70, 229, 0.3);
  border-radius: 12px;

  .my-room-icon {
    font-size: 32px;
  }

  .my-room-info {
    flex: 1;

    .my-room-title {
      font-size: 16px;
      font-weight: 600;
      color: #eaeaea;
      margin-bottom: 2px;
    }

    .my-room-desc {
      font-size: 13px;
      color: #888;
    }
  }

  .btn-rejoin {
    font-weight: 500;
  }

  .btn-clear {
    color: #666;
  }
}

.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 24px;
  padding: 14px 20px;
  background: rgba(255, 255, 255, 0.02);
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.04);

  .filter-tabs {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;

    .filter-btn {
      border-radius: 20px;
      font-size: 13px;
      padding: 5px 16px;
      border-color: rgba(255, 255, 255, 0.06);
      color: #888;
      background: transparent;

      .count-badge {
        background: rgba(255, 255, 255, 0.06);
        padding: 0 8px;
        border-radius: 10px;
        font-size: 11px;
        margin-left: 4px;
      }

      &:hover {
        color: #eaeaea;
        border-color: rgba(255, 255, 255, 0.12);
      }

      &.el-button--primary {
        background: rgba(184, 155, 107, 0.12);
        border-color: #b89b6b;
        color: #b89b6b;

        .count-badge {
          background: rgba(184, 155, 107, 0.15);
        }
      }
    }
  }

  .filter-right {
    .search-input {
      width: 200px;

      :deep(.el-input__wrapper) {
        background: rgba(255, 255, 255, 0.04) !important;
        border: 1px solid rgba(255, 255, 255, 0.06) !important;
        border-radius: 8px !important;
        box-shadow: none !important;
        height: 32px;

        .el-input__inner {
          color: #eaeaea !important;
          font-size: 13px;

          &::placeholder {
            color: #555 !important;
          }
        }
      }
    }
  }
}

.room-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}

.room-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  overflow: hidden;
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(184, 155, 107, 0.12);
    transform: translateY(-2px);
    box-shadow: 0 8px 30px rgba(0, 0, 0, 0.3);
  }

  &.ended {
    opacity: 0.5;

    .room-status {
      background: rgba(255, 255, 255, 0.06);
      color: #555;
    }
  }

  // 面对面建群房间样式
  &.is-f2f {
    border-color: rgba(184, 155, 107, 0.15);
    background: rgba(184, 155, 107, 0.02);

    &:hover {
      border-color: rgba(184, 155, 107, 0.25);
    }
  }

  // 可点击的面对面房间（等待中状态）
  &.f2f-clickable {
    cursor: pointer;
  }

  .room-cover {
    height: 80px;
    padding: 12px 16px;
    display: flex;
    justify-content: space-between;
    align-items: flex-start;

    .room-status {
      font-size: 11px;
      padding: 2px 14px;
      border-radius: 12px;
      font-weight: 500;
      background: rgba(0, 0, 0, 0.5);
      backdrop-filter: blur(4px);

      &.waiting {
        color: #4caf50;
        border: 1px solid rgba(76, 175, 80, 0.2);
      }

      &.playing {
        color: #ffb74d;
        border: 1px solid rgba(255, 183, 77, 0.2);
      }

      &.ended {
        color: #666;
        border: 1px solid rgba(255, 255, 255, 0.06);
      }
    }

    .f2f-badge {
      font-size: 11px;
      padding: 2px 12px;
      border-radius: 12px;
      font-weight: 500;
      background: rgba(184, 155, 107, 0.15);
      backdrop-filter: blur(4px);
      color: #b89b6b;
      border: 1px solid rgba(184, 155, 107, 0.2);
      display: flex;
      align-items: center;
      gap: 3px;

      .el-icon {
        font-size: 11px;
      }
    }

    .room-players {
      font-size: 12px;
      color: rgba(255, 255, 255, 0.6);
      background: rgba(0, 0, 0, 0.4);
      backdrop-filter: blur(4px);
      padding: 2px 12px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      gap: 4px;
    }
  }

  .room-body {
    padding: 14px 16px 16px;

    .room-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;

      h3 {
        font-size: 15px;
        color: #eaeaea;
        font-weight: 500;
        margin: 0;
        flex: 1;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .room-no {
        font-size: 12px;
        color: #444;
        font-weight: 400;
        flex-shrink: 0;
      }
    }

    .room-info {
      display: flex;
      align-items: center;
      gap: 12px;
      font-size: 13px;
      color: #666;
      margin-bottom: 10px;
      flex-wrap: wrap;

      .host {
        display: flex;
        align-items: center;
        gap: 4px;
        color: #888;
      }

      .script-name {
        color: #888;
      }

      .stage-tag {
        font-size: 11px;
        color: #ffb74d;
        background: rgba(255, 183, 77, 0.1);
        padding: 1px 10px;
        border-radius: 12px;
        border: 1px solid rgba(255, 183, 77, 0.1);
      }
    }

    .room-players-list {
      display: flex;
      align-items: center;
      gap: 4px;
      margin-bottom: 12px;

      .empty-slot {
        font-size: 12px;
        color: #444;
        margin-left: 4px;
      }
    }

    .room-actions {
      display: flex;
      gap: 8px;

      .btn-join {
        background: #b89b6b;
        border: none;
        color: #0d0d0f;
        font-weight: 500;
        flex: 1;

        &:hover {
          background: #c9ae7e;
        }
      }

      // 面对面房间卡片上的"输入口令加入"按钮
      .btn-join-f2f-card {
        background: rgba(184, 155, 107, 0.12);
        border: 1px solid rgba(184, 155, 107, 0.2);
        color: #b89b6b;
        font-weight: 500;
        flex: 1;

        .el-icon {
          margin-right: 3px;
        }

        &:hover {
          background: rgba(184, 155, 107, 0.2);
          color: #d4b87a;
        }
      }

      .btn-spectate {
        background: rgba(255, 255, 255, 0.04);
        border: 1px solid rgba(255, 255, 255, 0.06);
        color: #888;
        flex: 1;

        &:hover {
          background: rgba(255, 255, 255, 0.08);
          color: #eaeaea;
        }
      }

      .btn-ended {
        flex: 1;
        background: rgba(255, 255, 255, 0.02);
        border: 1px solid rgba(255, 255, 255, 0.04);
        color: #444;
      }
    }
  }
}

.empty-state {
  padding: 80px 0;

  .btn-create-empty {
    background: #b89b6b;
    border: none;
    color: #0d0d0f;

    &:hover {
      background: #c9ae7e;
    }
  }
}

.create-dialog {
  :deep(.el-dialog) {
    background: #1a1a1c;
    border-radius: 16px;
    border: 1px solid rgba(255, 255, 255, 0.04);
  }

  :deep(.el-dialog__title) {
    color: #eaeaea;
    font-weight: 500;
  }

  :deep(.el-dialog__body) {
    padding: 20px 24px;
  }

  :deep(.el-dialog__footer) {
    padding: 12px 24px 20px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);
  }

  :deep(.el-form-item__label) {
    color: #ccc;
    font-weight: 400;
  }

  :deep(.el-input__wrapper) {
    background: #ffffff !important;
    border: 1px solid #d0d0d0 !important;
    box-shadow: none !important;

    .el-input__inner {
      color: #000000 !important;
    }

    .el-input__inner::placeholder {
      color: #999 !important;
    }
  }

  /* 下拉选择框选项文字颜色 */
  :deep(.el-select-dropdown__item) {
    color: #333 !important;
  }

  :deep(.el-select) {
    width: 100%;
  }

  .btn-create-confirm {
    background: #b89b6b;
    border: none;
    color: #0d0d0f;
    font-weight: 500;

    &:hover {
      background: #c9ae7e;
    }
  }
}

.create-mode-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;

  .mode-btn {
    flex: 1;
    border-radius: 10px;
    padding: 10px 16px;
    border-color: rgba(255, 255, 255, 0.06);
    color: #888;
    background: rgba(255, 255, 255, 0.02);
    font-size: 14px;
    gap: 8px;

    .el-icon {
      font-size: 16px;
    }

    &:hover {
      border-color: rgba(255, 255, 255, 0.12);
      color: #eaeaea;
    }

    &.el-button--primary {
      background: rgba(184, 155, 107, 0.12);
      border-color: #b89b6b;
      color: #b89b6b;
    }
  }
}

.create-form {
  .field-hint {
    font-size: 12px;
    color: #444;
    display: block;
    margin-top: 4px;
  }
}

.password-input-group {
  display: flex;
  gap: 12px;

  .password-input {
    flex: 1;

    :deep(.el-input__wrapper) {
      background: rgba(255, 255, 255, 0.04) !important;
      border: 1px solid rgba(255, 255, 255, 0.06) !important;
      box-shadow: none !important;

      .el-input__inner {
        color: #eaeaea !important;
        font-size: 18px;
        letter-spacing: 8px;
        text-align: center;
      }
    }
  }

  .generate-btn {
    background: rgba(184, 155, 107, 0.12);
    border: 1px solid rgba(184, 155, 107, 0.15);
    color: #b89b6b;
    white-space: nowrap;

    &:hover {
      background: rgba(184, 155, 107, 0.2);
    }
  }
}

// ============================================================
// 输入口令弹窗
// ============================================================
.join-f2f-dialog {
  :deep(.el-dialog) {
    background: #1a1a1c;
    border-radius: 16px;
    border: 1px solid rgba(255, 255, 255, 0.04);
  }

  :deep(.el-dialog__title) {
    color: #eaeaea;
    font-weight: 500;
  }

  :deep(.el-dialog__body) {
    padding: 12px 24px 8px;
  }

  :deep(.el-dialog__footer) {
    padding: 12px 24px 20px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);
  }
}

.join-f2f-body {
  text-align: center;
  padding: 12px 0;

  .join-f2f-icon {
    margin-bottom: 12px;
    color: #b89b6b;
    opacity: 0.6;
  }

  .join-f2f-desc {
    font-size: 14px;
    color: #888;
    margin-bottom: 20px;
    line-height: 1.5;
  }
}

.code-input-group {
  max-width: 280px;
  margin: 0 auto 8px;

  .code-input {
    :deep(.el-input__wrapper) {
      background: rgba(255, 255, 255, 0.04) !important;
      border: 1px solid rgba(255, 255, 255, 0.06) !important;
      box-shadow: none !important;
      border-radius: 10px !important;
      height: 56px;

      .el-input__inner {
        color: #eaeaea !important;
        font-size: 28px;
        letter-spacing: 12px;
        text-align: center;
        font-weight: 600;
        caret-color: #b89b6b;

        &::placeholder {
          font-size: 16px;
          letter-spacing: 4px;
          color: #444;
        }
      }
    }
  }
}

.code-status {
  min-height: 24px;
  margin-bottom: 4px;

  .code-valid {
    font-size: 13px;
    color: #4caf50;
  }

  .code-invalid {
    font-size: 13px;
    color: #ef5350;
  }
}

.btn-join-f2f-confirm {
  background: #b89b6b;
  border: none;
  color: #0d0d0f;
  font-weight: 500;
  width: 100%;

  &:hover {
    background: #c9ae7e;
  }

  &:disabled {
    background: rgba(255, 255, 255, 0.04);
    color: #555;
    border: 1px solid rgba(255, 255, 255, 0.04);
  }
}

// ============================================================
// 输入口令按钮（操作栏）
// ============================================================
.btn-join-f2f {
  background: rgba(184, 155, 107, 0.08);
  border: 1px solid rgba(184, 155, 107, 0.12);
  color: #b89b6b;
  border-radius: 8px;

  &:hover {
    background: rgba(184, 155, 107, 0.15);
    color: #d4b87a;
  }
}

// ============================================================
// 输入密码弹窗
// ============================================================
.password-dialog {
  :deep(.el-dialog) {
    background: #1a1a1c;
    border-radius: 16px;
    border: 1px solid rgba(255, 255, 255, 0.04);
  }

  :deep(.el-dialog__title) {
    color: #eaeaea;
    font-weight: 500;
  }

  :deep(.el-dialog__body) {
    padding: 12px 24px 8px;
  }

  :deep(.el-dialog__footer) {
    padding: 12px 24px 20px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);
  }
}

.password-dialog-body {
  text-align: center;
  padding: 8px 0;

  .password-dialog-icon {
    margin-bottom: 12px;
  }

  .password-dialog-desc {
    font-size: 14px;
    color: #888;
    margin-bottom: 4px;
    line-height: 1.5;
  }

  .password-dialog-room {
    font-size: 15px;
    color: #eaeaea;
    font-weight: 500;
    margin-bottom: 20px;

    .room-no-small {
      font-size: 12px;
      color: #555;
      font-weight: 400;
    }
  }
}

.password-input-group {
  max-width: 280px;
  margin: 0 auto;

  .password-input-field {
    :deep(.el-input__wrapper) {
      background: #ffffff !important;
      border: 1px solid #d0d0d0 !important;
      box-shadow: none !important;
      border-radius: 10px !important;
      height: 48px;

      .el-input__inner {
        color: #000000 !important;
        font-size: 16px;
        text-align: center;
        letter-spacing: 2px;

        &::placeholder {
          color: #999 !important;
          letter-spacing: 0;
        }
      }
    }
  }
}

.btn-password-confirm {
  background: #b89b6b;
  border: none;
  color: #0d0d0f;
  font-weight: 500;
  width: 100%;

  &:hover {
    background: #c9ae7e;
  }

  &:disabled {
    background: rgba(255, 255, 255, 0.04);
    color: #555;
    border: 1px solid rgba(255, 255, 255, 0.04);
  }
}

.face-info {
  margin-top: 8px;

  :deep(.el-alert) {
    background: rgba(255, 255, 255, 0.02);
    border: 1px solid rgba(255, 255, 255, 0.04);
    border-radius: 8px;

    .el-alert__title {
      color: #eaeaea;
      font-weight: 500;
    }

    .el-alert__description {
      color: #666;
    }
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: stretch;

    .header-actions {

      .btn-match,
      .btn-create,
      .btn-join-f2f {
        flex: 1;
        justify-content: center;
      }
    }
  }

  .filter-bar {
    flex-direction: column;
    align-items: stretch;

    .filter-tabs {
      justify-content: center;
    }

    .filter-right {
      .search-input {
        width: 100%;
      }
    }
  }

  .room-grid {
    grid-template-columns: 1fr;
  }

  .create-mode-tabs {
    flex-direction: column;
  }

  .password-input-group {
    flex-direction: column;
  }
}
</style>