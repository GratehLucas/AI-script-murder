<template>
  <div class="ai-create-page">
    <NavBar />

    <main class="main-content">
      <!-- 页面头部 -->
      <div class="page-header">
        <div class="header-left">
          <div class="breadcrumb">
            <router-link to="/creator">创作者工作台</router-link>
            <span class="sep">/</span>
            <span class="current">AI 剧本生成</span>
          </div>
          <h1>AI 剧本创作</h1>
          <p class="subtitle">输入你的创意灵感，让 AI 为你生成完整的剧本杀作品</p>
        </div>
        <div class="header-right">
          <div class="gen-stats">
            <div class="stat-dot" />
            <span>已生成 <strong>{{ generatedCount }}</strong> 部剧本</span>
          </div>
        </div>
      </div>

      <!-- 双栏布局 -->
      <div class="create-layout">
        <!-- 左栏：填写表单 -->
        <div class="form-column">
          <div class="form-card">
            <div class="card-head">
              <div class="card-icon">
                <el-icon><EditPen /></el-icon>
              </div>
              <div>
                <h3>剧本设定</h3>
                <span class="card-hint">填写以下信息，描述你想要的剧本</span>
              </div>
            </div>

            <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="gen-form">
              <!-- 主题 -->
              <el-form-item label="剧本主题" prop="theme" required>
                <el-input
                  v-model="form.theme"
                  placeholder="如：民国家族的恩怨情仇、未来太空站的密室谋杀"
                  maxlength="100"
                  clearable
                  size="large"
                />
                <span class="field-hint">用一句话高度概括剧本的核心主题与时代背景</span>
              </el-form-item>

              <!-- 类型 -->
              <el-form-item label="剧本类型" prop="scriptType" required>
                <el-select
                  v-model="form.scriptType"
                  placeholder="选择剧本类型"
                  size="large"
                  style="width: 100%"
                  popper-class="type-popper"
                >
                  <template #prefix>
                    <el-icon><Collection /></el-icon>
                  </template>
                  <el-option-group label="🕵️ 推理类">
                    <el-option label="本格推理" value="本格推理">
                      <span class="opt-label">本格推理</span>
                      <span class="opt-desc">基于现实逻辑，注重物理手法和证据链</span>
                    </el-option>
                    <el-option label="变格推理" value="变格推理">
                      <span class="opt-label">变格推理</span>
                      <span class="opt-desc">包含超自然元素，注重脑洞和反转</span>
                    </el-option>
                    <el-option label="新本格推理" value="新本格推理">
                      <span class="opt-label">新本格推理</span>
                      <span class="opt-desc">在本格框架下融入创新诡计</span>
                    </el-option>
                  </el-option-group>
                  <el-option-group label="💔 情感类">
                    <el-option label="情感沉浸本" value="情感沉浸本">
                      <span class="opt-label">情感沉浸本</span>
                      <span class="opt-desc">注重角色情感体验和故事代入感</span>
                    </el-option>
                    <el-option label="亲情/友情/爱情本" value="亲情/友情/爱情本">
                      <span class="opt-label">亲情/友情/爱情本</span>
                      <span class="opt-desc">以特定情感为主线推动剧情</span>
                    </el-option>
                  </el-option-group>
                  <el-option-group label="🎲 机制类">
                    <el-option label="阵营对抗本" value="阵营对抗本">
                      <span class="opt-label">阵营对抗本</span>
                      <span class="opt-desc">玩家分为不同阵营进行对抗</span>
                    </el-option>
                    <el-option label="欢乐机制本" value="欢乐机制本">
                      <span class="opt-label">欢乐机制本</span>
                      <span class="opt-desc">包含各种小游戏和互动环节</span>
                    </el-option>
                  </el-option-group>
                  <el-option-group label="👻 恐怖类">
                    <el-option label="恐怖氛围本" value="恐怖氛围本">
                      <span class="opt-label">恐怖氛围本</span>
                      <span class="opt-desc">注重营造恐怖氛围和心理压迫</span>
                    </el-option>
                    <el-option label="微恐推理本" value="微恐推理本">
                      <span class="opt-label">微恐推理本</span>
                      <span class="opt-desc">轻度恐怖，以推理为主</span>
                    </el-option>
                  </el-option-group>
                </el-select>
                <span class="field-hint">选择最契合你创意的剧本类型</span>
              </el-form-item>

              <!-- 人数 + 难度 -->
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="玩家人数" prop="playerCount" required>
                    <el-input-number
                      v-model="form.playerCount"
                      :min="2"
                      :max="12"
                      size="large"
                      style="width: 100%"
                    />
                    <span class="field-hint">建议 4-8 人体验最佳</span>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="难度" prop="difficulty" required>
                    <el-select v-model="form.difficulty" placeholder="选择难度" size="large" style="width: 100%">
                      <el-option label="⭐ 简单 — 新手友好" value="简单" />
                      <el-option label="⭐⭐ 中等 — 略有挑战" value="中等" />
                      <el-option label="⭐⭐⭐ 困难 — 硬核推理" value="困难" />
                    </el-select>
                    <span class="field-hint">决定剧本的推理复杂度</span>
                  </el-form-item>
                </el-col>
              </el-row>

              <!-- 描述 -->
              <el-form-item label="剧情描述 / 创意说明" prop="description">
                <el-input
                  v-model="form.description"
                  type="textarea"
                  placeholder="详细描述你想要的剧情走向、核心诡计、特殊设定等&#10;越详细 AI 生成的剧本就越精准、越符合你的预期"
                  :rows="6"
                  maxlength="1000"
                  show-word-limit
                  size="large"
                />
                <span class="field-hint">细节越丰富，AI 越能理解你的创作意图</span>
              </el-form-item>

              <!-- 提交区 -->
              <div class="form-actions">
                <el-button size="large" plain class="btn-reset" @click="handleReset" :disabled="generating">
                  <el-icon><Refresh /></el-icon>
                  重置
                </el-button>
                <el-button
                  type="primary"
                  size="large"
                  class="btn-generate"
                  :loading="generating"
                  @click="handleGenerate"
                >
                  <el-icon><MagicStick /></el-icon>
                  <span v-if="!generating">开始 AI 生成</span>
                  <span v-else>正在生成…</span>
                </el-button>
              </div>
            </el-form>
          </div>
        </div>

        <!-- 右栏：提示/结果 -->
        <div class="result-column">
          <!-- 未生成时：创作建议 -->
          <div v-if="!generating && !taskId" class="tips-card">
            <div class="tips-head">
              <el-icon><InfoFilled /></el-icon>
              <span>创作建议</span>
            </div>
            <ul class="tips-list">
              <li>
                <div class="tip-num">1</div>
                <div class="tip-text">
                  <strong>主题明确</strong>
                  <p>用一句话清晰说明剧本的核心背景，比如时代、地点、氛围</p>
                </div>
              </li>
              <li>
                <div class="tip-num">2</div>
                <div class="tip-text">
                  <strong>细节丰富</strong>
                  <p>描述你想要的诡计类型、人物关系、特殊设定，越细越好</p>
                </div>
              </li>
              <li>
                <div class="tip-num">3</div>
                <div class="tip-text">
                  <strong>类型匹配</strong>
                  <p>选择合适的类型和难度，AI 会据此调整写作风格</p>
                </div>
              </li>
            </ul>
          </div>

          <!-- 生成中：仅保留状态文字+任务ID，移除进度条 -->
          <div v-if="generating || taskStatus" class="progress-card">
            <div class="progress-head">
              <el-icon><Money /></el-icon>
              <span>生成状态</span>
            </div>
            <div class="progress-body">
              <div class="task-status">
                <span class="status-badge" :class="statusClass">{{ statusText }}</span>
              </div>
              <div class="task-id">任务 ID：{{ taskId }}</div>
            </div>
          </div>

          <!-- 【删除整块成功卡片，不再弹窗展示】 -->

          <!-- 生成失败 -->
          <div v-if="errorMsg" class="error-card">
            <div class="error-icon">
              <el-icon><WarningFilled /></el-icon>
            </div>
            <h3>生成失败</h3>
            <p class="error-text">{{ errorMsg }}</p>
            <el-button size="large" @click="retryGenerate" class="btn-retry">
              <el-icon><Refresh /></el-icon>
              重新生成
            </el-button>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  MagicStick,
  Refresh,
  EditPen,
  Collection,
  InfoFilled,
  Money,
  CircleCheckFilled,
  WarningFilled,
  Document
} from '@element-plus/icons-vue'
import NavBar from '@/components/NavBar.vue'
import { aiGenerateScript } from '@/api/ai'
import { useUserStore } from '@/stores/user'
import request from '@/api/request'
const userStore =useUserStore()

const router = useRouter()
// ============================================================
// 表单
// ============================================================
interface GenForm {
  theme: string
  scriptType: string
  playerCount: number
  description: string
  difficulty: string
}

const formRef = ref()
const form = reactive<GenForm>({
  theme: '',
  scriptType: '',
  playerCount: 6,
  description: '',
  difficulty: '中等'
})

const rules = {
  theme: [
    { required: true, message: '请输入剧本主题', trigger: 'blur' },
    { min: 2, max: 100, message: '长度在 2 到 100 个字符', trigger: 'blur' }
  ],
  scriptType: [{ required: true, message: '请选择剧本类型', trigger: 'change' }],
  playerCount: [
    { required: true, message: '请输入玩家人数', trigger: 'blur' },
    { type: 'number', min: 2, max: 12, message: '玩家人数在 2-12 之间', trigger: 'blur' }
  ],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }]
}

const generatedCount = ref(0)

// ============================================================
// 生成 & 状态轮询
// ============================================================
const generating = ref(false)
const taskId = ref<number | null>(null)
const taskStatus = ref<any>(null)
const errorMsg = ref('')
const resultScriptId = ref<number | null>(null)

let pollTimer: ReturnType<typeof setInterval> | null = null
// 新增轮询控制变量
let lastProgress = -1 // 记录上一次进度
let noChangeCount = 0 // 连续无进度次数
const MIN_INTERVAL = 15000 // 基础轮询间隔15秒
const LONG_INTERVAL = 30000 // 无进度拉长间隔30秒
let currentPollInterval = MIN_INTERVAL


const statusText = computed(() => {
  if (!taskStatus.value) return '准备中'
  const s = taskStatus.value.taskStatus
  if (s === 0) return '队列中'
  if (s === 1) return '生成中…'
  if (s === 2) return '已完成 ✅'
  if (s === -1) return '失败 ❌'
  return '未知'
})

const statusClass = computed(() => {
  if (!taskStatus.value) return ''
  const s = taskStatus.value.taskStatus
  if (s === 0) return 'queued'
  if (s === 1) return 'running'
  if (s === 2) return 'done'
  if (s === -1) return 'failed'
  return ''
})

const progressPercent = computed(() => {
  if (!taskStatus.value) return 0
  return taskStatus.value.progress || 0
})

const progressColors = [
  { color: '#b89b6b', percentage: 40 },
  { color: '#c9ae7e', percentage: 70 },
  { color: '#d4be8e', percentage: 100 }
]

const handleGenerate = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  generating.value = true
  taskId.value = null
  taskStatus.value = null
  errorMsg.value = ''
  resultScriptId.value = null

  try {
    const payload = {
      userId: userStore.userInfo?.userId,
      theme: form.theme,
      scriptType: form.scriptType,
      playerCount: form.playerCount,
      description: form.description,
      difficulty: form.difficulty
    }
    
    console.log("完整用户信息：", userStore.userInfo)
    console.log("userId:",payload.userId)
    console.log("完整用户信息：", userStore.userInfo)
    console.log("userId:",payload.userId)
    const res: any = await aiGenerateScript(payload)
    if (res.code === 200) {
      taskId.value = res.data
      ElMessage.success('已提交生成任务，正在处理…')
      startPolling()
    } else {
      errorMsg.value = res.msg || '提交失败'
      generating.value = false
    }
  } catch (err: any) {
    errorMsg.value = err.message || '生成失败，请稍后重试'
    generating.value = false
  }
}

// 抽离独立命名轮询执行函数（替代 arguments.callee）
// 轮询核心逻辑
const pollTask = async () => {
  if (!taskId.value || !generating.value) {
    stopPolling()
    return
  }
  try {
    const res: any = await request.get(`/AiScript/ai/task/${taskId.value}`)
    if (res.code === 200 && res.data) {
      taskStatus.value = res.data
      const statusData = res.data
      const nowProgress = statusData.progress || 0

      // 任务完成：仅顶部弹窗提示，移除页面成功卡片
      if (statusData.taskStatus === 2) {
        resultScriptId.value = statusData.scriptId
        generatedCount.value++
        stopPolling()
        generating.value = false
        ElMessage.success('剧本生成完成！已存入我的剧本列表')
        router.push('/creator?tab=my')
        return
      }
      // 任务失败
      if (statusData.taskStatus === -1) {
        errorMsg.value = statusData.errorMsg || '生成失败'
        stopPolling()
        generating.value = false
        return
      }

      // 进度无变化，拉长间隔
      if (nowProgress === lastProgress) {
        noChangeCount++
        if (noChangeCount >= 3 && currentPollInterval !== LONG_INTERVAL) {
          stopPolling()
          currentPollInterval = LONG_INTERVAL
          pollTimer = setInterval(pollTask, currentPollInterval)
        }
      } else {
        // 进度更新，恢复短间隔
        lastProgress = nowProgress
        noChangeCount = 0
        if (currentPollInterval !== MIN_INTERVAL) {
          stopPolling()
          currentPollInterval = MIN_INTERVAL
          pollTimer = setInterval(pollTask, currentPollInterval)
        }
      }
    }
  } catch (err: any) {
    stopPolling()
    generating.value = false
    if (err.status === 502 || err.message?.includes('timeout')) {
      errorMsg.value = '服务连接失败，请稍后重新提交任务'
    } else {
      errorMsg.value = err.message || '查询任务状态失败，请重试'
    }
  }
}

// 启动轮询入口
const startPolling = () => {
  stopPolling()
  pollTimer = setInterval(pollTask, currentPollInterval)
}

// 页面卸载销毁定时器
onUnmounted(() => {
  stopPolling()
})
const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  lastProgress = -1
  noChangeCount = 0
  currentPollInterval = MIN_INTERVAL
  lastProgress = -1
  noChangeCount = 0
  currentPollInterval = MIN_INTERVAL
}

const handleReset = () => {
  formRef.value?.resetFields()
  form.theme = ''
  form.scriptType = ''
  form.playerCount = 6
  form.description = ''
  form.difficulty = '中等'
  stopPolling()
  taskId.value = null
  taskStatus.value = null
  errorMsg.value = ''
  resultScriptId.value = null
  generating.value = false
}

const retryGenerate = () => {
  errorMsg.value = ''
  taskStatus.value = null
  taskId.value = null
  resultScriptId.value = null
  handleGenerate()
}

const goToMyScripts = () => {
  router.push('/creator?tab=my')
}

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped lang="scss">
.ai-create-page {
  min-height: 100vh;
  background: #0a0a0f;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 100px 24px 60px;
}

/* ---------- 头部 ---------- */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 40px;

  .breadcrumb {
    font-size: 13px;
    color: #555;
    margin-bottom: 8px;

    a {
      color: #777;
      text-decoration: none;
      transition: color 0.2s;
      &:hover { color: #b89b6b; }
    }
    .sep { margin: 0 8px; color: #333; }
    .current { color: #b89b6b; }
  }

  h1 {
    font-size: 32px;
    font-weight: 600;
    color: #f0ece4;
    letter-spacing: 1px;
    margin: 0 0 8px;
  }

  .subtitle {
    font-size: 15px;
    color: #555;
    margin: 0;
  }

  .header-right {
    .gen-stats {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;
      color: #555;
      background: rgba(255,255,255,0.02);
      border: 1px solid rgba(255,255,255,0.04);
      padding: 8px 16px;
      border-radius: 8px;

      .stat-dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: #b89b6b;
        animation: pulse 2s infinite;
      }

      strong { color: #b89b6b; }
    }
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}

/* ---------- 双栏 ---------- */
.create-layout {
  display: grid;
  grid-template-columns: 1fr 380px;
  gap: 28px;
  align-items: start;
}

/* ---------- 左栏：表单 ---------- */
.form-card {
  background: rgba(255,255,255,0.02);
  border: 1px solid rgba(255,255,255,0.04);
  border-radius: 20px;
  padding: 36px 40px;
  transition: border-color 0.3s;

  &:hover { border-color: rgba(255,255,255,0.06); }
}

.card-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 32px;
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(255,255,255,0.04);

  .card-icon {
    width: 44px;
    height: 44px;
    border-radius: 12px;
    background: linear-gradient(135deg, rgba(184,155,107,0.15), rgba(184,155,107,0.05));
    border: 1px solid rgba(184,155,107,0.1);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #b89b6b;
    font-size: 20px;
    flex-shrink: 0;
  }

  h3 {
    font-size: 18px;
    font-weight: 500;
    color: #f0ece4;
    margin: 0 0 2px;
  }

  .card-hint {
    font-size: 13px;
    color: #555;
  }
}

.gen-form {
  :deep(.el-form-item) { margin-bottom: 24px; }

  :deep(.el-form-item__label) {
    color: #aaa;
    font-weight: 400;
    font-size: 14px;
    padding-bottom: 6px;
    &::before { color: #b89b6b !important; }
  }

  :deep(.el-input__wrapper),
  :deep(.el-textarea__inner) {
    background: rgba(255,255,255,0.03) !important;
    border: 1px solid rgba(255,255,255,0.06) !important;
    border-radius: 10px !important;
    box-shadow: none !important;
    color: #f0ece4 !important;
    transition: all 0.3s ease;

    .el-input__inner { color: #f0ece4 !important; }

    &::placeholder { color: #444 !important; }

    &:hover {
      border-color: rgba(255,255,255,0.1) !important;
      background: rgba(255,255,255,0.05) !important;
    }

    &.is-focus {
      border-color: #b89b6b !important;
      box-shadow: 0 0 0 4px rgba(184,155,107,0.06) !important;
      background: rgba(255,255,255,0.04) !important;
    }
  }

  :deep(.el-textarea__inner) {
    line-height: 1.7;
    font-size: 14px;
  }

  :deep(.el-input-number) {
    .el-input__wrapper {
      background: rgba(255,255,255,0.03) !important;
      border: 1px solid rgba(255,255,255,0.06) !important;
      border-radius: 10px !important;
      &.is-focus { border-color: #b89b6b !important; }
    }
    .el-input-number__decrease,
    .el-input-number__increase {
      background: transparent !important;
      border: none !important;
      color: #666 !important;
      &:hover { color: #eaeaea !important; }
    }
  }

  :deep(.el-select) {
    .el-input__wrapper {
      background: rgba(255,255,255,0.03) !important;
      border: 1px solid rgba(255,255,255,0.06) !important;
      border-radius: 10px !important;
      &.is-focus { border-color: #b89b6b !important; }
    }
  }

  :deep(.el-select-group__title) {
    color: #b89b6b !important;
    font-size: 13px !important;
    font-weight: 500 !important;
    padding-left: 16px !important;
  }

  :deep(.el-input__count),
  :deep(.el-textarea__count) {
    background: rgba(255,255,255,0.03) !important;
    color: #888 !important;
    padding: 2px 10px !important;
    border-radius: 4px !important;
    font-size: 12px !important;
  }

  .field-hint {
    font-size: 12px;
    color: #444;
    display: block;
    margin-top: 6px;
    font-style: italic;
  }
}

.form-actions {
  display: flex;
  gap: 14px;
  justify-content: flex-end;
  padding-top: 28px;
  border-top: 1px solid rgba(255,255,255,0.04);

  .btn-reset {
    border: 1px solid rgba(255,255,255,0.06);
    color: #888;
    border-radius: 10px;
    padding: 12px 28px;
    font-weight: 400;
    transition: all 0.3s ease;
    &:hover {
      border-color: rgba(255,255,255,0.12);
      color: #eaeaea;
      background: rgba(255,255,255,0.03);
    }
  }

  .btn-generate {
    background: linear-gradient(135deg, #b89b6b, #c9ae7e);
    border: none;
    color: #0a0a0f;
    font-weight: 500;
    border-radius: 10px;
    padding: 12px 36px;
    font-size: 15px;
    letter-spacing: 1px;
    transition: all 0.3s ease;
    &:hover {
      background: linear-gradient(135deg, #c9ae7e, #d4be8e);
      transform: translateY(-2px);
      box-shadow: 0 8px 30px rgba(184,155,107,0.2);
    }
    .el-icon { margin-right: 6px; }
  }
}

/* ---------- 右栏：结果/提示 ---------- */
.result-column {
  display: flex;
  flex-direction: column;
  gap: 20px;
  position: sticky;
  top: 100px;
}

/* 创作建议 */
.tips-card {
  background: rgba(255,255,255,0.02);
  border: 1px solid rgba(255,255,255,0.04);
  border-radius: 20px;
  padding: 28px;

  .tips-head {
    display: flex;
    align-items: center;
    gap: 8px;
    color: #b89b6b;
    font-size: 15px;
    font-weight: 500;
    margin-bottom: 20px;
  }

  .tips-list {
    list-style: none;
    padding: 0;
    margin: 0;
    display: flex;
    flex-direction: column;
    gap: 18px;

    li {
      display: flex;
      gap: 14px;
      align-items: flex-start;

      .tip-num {
        width: 28px;
        height: 28px;
        border-radius: 8px;
        background: linear-gradient(135deg, rgba(184,155,107,0.15), rgba(184,155,107,0.05));
        border: 1px solid rgba(184,155,107,0.08);
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 13px;
        font-weight: 600;
        color: #b89b6b;
        flex-shrink: 0;
      }

      .tip-text {
        strong {
          display: block;
          color: #ddd;
          font-size: 14px;
          font-weight: 500;
          margin-bottom: 3px;
        }
        p {
          margin: 0;
          font-size: 13px;
          color: #555;
          line-height: 1.5;
        }
      }
    }
  }
}

/* 进度 */
.progress-card {
  background: rgba(255,255,255,0.02);
  border: 1px solid rgba(255,255,255,0.04);
  border-radius: 20px;
  padding: 28px;

  .progress-head {
    display: flex;
    align-items: center;
    gap: 8px;
    color: #b89b6b;
    font-size: 15px;
    font-weight: 500;
    margin-bottom: 20px;
  }

  .progress-body {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .task-status {
    text-align: center;
    .status-badge {
      display: inline-block;
      padding: 4px 16px;
      border-radius: 20px;
      font-size: 13px;
      font-weight: 500;
      &.queued { background: rgba(255,193,7,0.1); color: #ffc107; }
      &.running { background: rgba(184,155,107,0.1); color: #b89b6b; }
      &.done { background: rgba(76,175,80,0.1); color: #4caf50; }
      &.failed { background: rgba(244,67,54,0.1); color: #f44336; }
    }
  }

  .task-id {
    text-align: center;
    font-size: 12px;
    color: #444;
    font-family: monospace;
  }
}

/* 成功 */
.success-card {
  background: rgba(76,175,80,0.03);
  border: 1px solid rgba(76,175,80,0.1);
  border-radius: 20px;
  padding: 36px 28px;
  text-align: center;

  .success-icon {
    font-size: 48px;
    color: #4caf50;
    margin-bottom: 16px;
  }

  h3 {
    color: #f0ece4;
    font-size: 20px;
    font-weight: 500;
    margin: 0 0 8px;
  }

  .success-text {
    color: #666;
    font-size: 14px;
    margin: 0 0 24px;
  }

  .success-actions {
    display: flex;
    flex-direction: column;
    gap: 12px;
    align-items: center;

    .btn-view {
      background: linear-gradient(135deg, #b89b6b, #c9ae7e);
      border: none;
      color: #0a0a0f;
      border-radius: 10px;
      width: 100%;
      &:hover {
        background: linear-gradient(135deg, #c9ae7e, #d4be8e);
        transform: translateY(-2px);
        box-shadow: 0 8px 30px rgba(184,155,107,0.2);
      }
    }

    .btn-back {
      border: 1px solid rgba(255,255,255,0.06);
      color: #888;
      border-radius: 10px;
      width: 100%;
      &:hover {
        border-color: rgba(255,255,255,0.12);
        color: #eaeaea;
      }
    }
  }
}

/* 失败 */
.error-card {
  background: rgba(244,67,54,0.03);
  border: 1px solid rgba(244,67,54,0.1);
  border-radius: 20px;
  padding: 36px 28px;
  text-align: center;

  .error-icon {
    font-size: 48px;
    color: #f44336;
    margin-bottom: 16px;
  }

  h3 {
    color: #f0ece4;
    font-size: 20px;
    font-weight: 500;
    margin: 0 0 8px;
  }

  .error-text {
    color: #888;
    font-size: 13px;
    margin: 0 0 24px;
    word-break: break-all;
  }

  .btn-retry {
    background: rgba(244,67,54,0.1);
    border: 1px solid rgba(244,67,54,0.15);
    color: #f44336;
    border-radius: 10px;
    &:hover {
      background: rgba(244,67,54,0.15);
    }
  }
}

/* ---------- 下拉选项描述 ---------- */
:deep(.type-popper) {
  .el-select-dropdown__item {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    padding: 10px 16px !important;
    height: auto !important;
    line-height: 1.4 !important;

    .opt-label {
      font-size: 14px;
      font-weight: 500;
      color: #ddd;
    }
    .opt-desc {
      font-size: 11px;
      color: #555;
      margin-top: 2px;
    }

    &.is-selected .opt-desc { color: rgba(184,155,107,0.6); }
  }
}

/* ---------- 响应式 ---------- */
@media (max-width: 900px) {
  .create-layout {
    grid-template-columns: 1fr;
  }

  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }
}
</style>
