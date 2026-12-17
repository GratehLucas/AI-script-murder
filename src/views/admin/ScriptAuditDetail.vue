<template>
  <div class="admin-script-detail">
    <NavBar />

    <main class="main-content">
      <div class="back-row">
        <el-button text @click="router.back()" class="back-btn">
          <el-icon><ArrowLeft /></el-icon>
          返回审核列表
        </el-button>
      </div>

      <div class="detail-card" v-loading="loading">
        <!-- 顶部操作栏 -->
        <div class="detail-actions">
          <div class="detail-status">
            状态：
            <el-tag :type="getStatusType(scriptInfo?.status)" size="large">
              {{ getStatusLabel(scriptInfo?.status) }}
            </el-tag>
            <span class="submit-time">提交时间：{{ formatTime(scriptInfo?.createTime) }}</span>
          </div>
          <div class="action-buttons">
            <template v-if="scriptInfo?.status === 0">
              <el-button type="success" size="large" @click="handleApprove">
                <el-icon><Select /></el-icon>
                审核通过
              </el-button>
              <el-button type="danger" plain size="large" @click="handleReject">
                <el-icon><Close /></el-icon>
                审核驳回
              </el-button>
            </template>
            <template v-else-if="scriptInfo?.status === 1">
              <el-button type="danger" plain size="large" @click="handleReject">
                下架
              </el-button>
            </template>
            <template v-else-if="scriptInfo?.status === 2">
              <el-button type="success" size="large" @click="handleApprove">
                重新通过
              </el-button>
            </template>
          </div>
        </div>

        <!-- 剧本信息 -->
        <div class="script-header">
          <div class="cover-wrapper">
            <el-avatar :size="140" shape="square" :src="scriptInfo?.coverImage || ''">
              📜
            </el-avatar>
          </div>
          <div class="script-info">
            <h1>{{ scriptInfo?.scriptName }}</h1>
            <div class="meta-row">
              <span>作者：{{ scriptInfo?.author || '未知' }}</span>
              <span>类型：{{ scriptInfo?.scriptType }}</span>
              <span>人数：{{ scriptInfo?.playerCount }}人</span>
              <span>难度：{{ getDifficultyLabel(scriptInfo?.difficulty) }}</span>
              <span>时长：{{ scriptInfo?.duration }}小时</span>
              <span v-if="scriptInfo?.isAiGenerated === 1" class="ai-tag">🤖 AI生成</span>
              <span v-else class="human-tag">✍️ 人工创作</span>
            </div>
            <div class="price-row">
              <span class="price">{{ scriptInfo?.price === '0' || scriptInfo?.price === '0.00' ? '免费' : scriptInfo?.price + ' 积分' }}</span>
              <span class="play-count">游玩 {{ scriptInfo?.playCount || 0 }} 次</span>
              <span class="rating">⭐ {{ scriptInfo?.rating || 0 }}</span>
            </div>
          </div>
        </div>

        <!-- Tab 切换 -->
        <div class="detail-tabs">
          <el-tabs v-model="activeTab">
            <el-tab-pane label="📖 背景故事" name="story">
              <div class="tab-content story-content">
                <p>{{ scriptInfo?.backgroundStory || '暂无背景故事' }}</p>
              </div>
            </el-tab-pane>

            <el-tab-pane label="📋 剧本简介" name="description">
              <div class="tab-content">
                <p>{{ scriptInfo?.description || '暂无简介' }}</p>
              </div>
            </el-tab-pane>

            <el-tab-pane label="🎭 分幕设计" name="stages">
              <div class="tab-content">
                <div v-for="stage in stages" :key="stage.stageId" class="stage-item">
                  <div class="stage-header">
                    <span class="stage-no">第 {{ stage.stageNo }} 幕</span>
                    <span class="stage-name">{{ stage.stageName }}</span>
                    <el-tag size="small">{{ getStageLabel(stage.unlockStage) }}</el-tag>
                  </div>
                </div>
                <div v-if="stages.length === 0" class="empty-tip">暂无分幕信息</div>
              </div>
            </el-tab-pane>

            <el-tab-pane label="👤 角色列表" name="roles">
              <div class="tab-content">
                <div v-for="role in roles" :key="role.roleInfo.roleId" class="role-item">
                  <div class="role-header">
                    <span class="role-name">{{ role.roleInfo.roleName }}</span>
                    <span class="role-gender">{{ role.roleInfo.gender }}</span>
                    <span class="role-age">{{ role.roleInfo.age }}岁</span>
                  </div>
                  <div class="role-story">{{ role.roleInfo.characterStory }}</div>
                  <div class="role-secret">
                    <el-icon><Lock /></el-icon>
                    {{ role.roleInfo.secretInfo }}
                  </div>
                  <div class="role-stages">
                    <span v-for="(content, idx) in role.stageContents" :key="idx" class="role-stage-tag">
                      第{{ idx + 1 }}幕
                    </span>
                  </div>
                </div>
                <div v-if="roles.length === 0" class="empty-tip">暂无角色信息</div>
              </div>
            </el-tab-pane>

            <el-tab-pane label="🔍 线索列表" name="clues">
              <div class="tab-content">
                <div v-for="clue in clues" :key="clue.clueId" class="clue-item">
                  <span class="clue-name">{{ clue.clueName }}</span>
                  <el-tag :type="clue.isPublic === 1 ? 'success' : 'info'" size="small">
                    {{ clue.isPublic === 1 ? '公开' : '私有' }}
                  </el-tag>
                  <el-tag size="small" type="warning">第{{ clue.scene }}幕</el-tag>
                  <span class="clue-desc">{{ clue.clueDescription }}</span>
                </div>
                <div v-if="clues.length === 0" class="empty-tip">暂无线索信息</div>
              </div>
            </el-tab-pane>

            <el-tab-pane label="💡 扶车提示" name="hints">
              <div class="tab-content">
                <div v-for="hint in hints" :key="hint.hintId" class="hint-item">
                  <el-tag :type="getHintLevelType(hint.hintLevel)" size="small">
                    {{ getHintLevelLabel(hint.hintLevel) }}
                  </el-tag>
                  <span class="hint-content">{{ hint.hintContent }}</span>
                  <span class="hint-condition" v-if="hint.triggerCondition">
                    触发条件：{{ hint.triggerCondition }}
                  </span>
                </div>
                <div v-if="hints.length === 0" class="empty-tip">暂无扶车提示</div>
              </div>
            </el-tab-pane>

            <el-tab-pane label="📋 复盘内容" name="review">
              <div class="tab-content review-content">
                <div v-if="review" class="review-section">
                  <div class="review-item">
                    <span class="review-label">🕵️ 凶手</span>
                    <span class="review-value">{{ getRoleName(review.murdererRoleId) || '未设置' }}</span>
                  </div>
                  <div class="review-item">
                    <span class="review-label">📖 完整复盘</span>
                    <pre class="review-text">{{ review.fullReview || '暂无' }}</pre>
                  </div>
                  <div class="review-item">
                    <span class="review-label">✅ 正确结局</span>
                    <pre class="review-text">{{ review.correctEnding || '暂无' }}</pre>
                  </div>
                  <div class="review-item">
                    <span class="review-label">❌ 错误结局</span>
                    <pre class="review-text">{{ review.wrongEnding || '暂无' }}</pre>
                  </div>
                  <div class="review-item">
                    <span class="review-label">🔧 手法解释</span>
                    <pre class="review-text">{{ review.trickExplanation || '暂无' }}</pre>
                  </div>
                  <div class="review-item">
                    <span class="review-label">⏰ 时间线</span>
                    <pre class="review-text">{{ review.timeline || '暂无' }}</pre>
                  </div>
                  <div class="review-item">
                    <span class="review-label">🎯 作案动机</span>
                    <pre class="review-text">{{ review.motivation || '暂无' }}</pre>
                  </div>
                </div>
                <div v-else class="empty-tip">暂无复盘内容</div>
              </div>
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>
    </main>

    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Lock, Select, Close } from '@element-plus/icons-vue'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import {
  getAdminScriptDetail,
  approveScript,
  rejectScript,
  type ScriptFullDetail,
  type ScriptInfoForAdmin,
  type ScriptStage,
  type ScriptRoleWithContent,
  type ScriptClue,
  type ScriptHint,
  type ScriptReview
} from '@/api/admin'

const router = useRouter()
const route = useRoute()
const scriptId = Number(route.params.id)

const loading = ref(false)
const activeTab = ref('story')

const scriptInfo = ref<ScriptInfoForAdmin | null>(null)
const stages = ref<ScriptStage[]>([])
const roles = ref<ScriptRoleWithContent[]>([])
const clues = ref<ScriptClue[]>([])
const hints = ref<ScriptHint[]>([])
const review = ref<ScriptReview | null>(null)

// ============================================================
// 辅助函数
// ============================================================
const getStatusLabel = (status?: number): string => {
  const map: Record<number, string> = { 0: '待审核', 1: '已通过', 2: '已驳回' }
  return status !== undefined ? map[status] || '未知' : '未知'
}

const getStatusType = (status?: number): 'warning' | 'success' | 'danger' | 'info' => {
  const map: Record<number, any> = { 0: 'warning', 1: 'success', 2: 'danger' }
  return status !== undefined ? map[status] || 'info' : 'info'
}

const getDifficultyLabel = (diff?: number): string => {
  const map: Record<number, string> = { 1: '简单', 2: '中等', 3: '困难' }
  return diff !== undefined ? map[diff] || '未知' : '未知'
}

const getStageLabel = (stage: string): string => {
  const map: Record<string, string> = {
    reading: '阅读剧本',
    discussion: '公聊讨论',
    searching: '搜证阶段',
    voting: '投票阶段',
    result: '复盘阶段'
  }
  return map[stage] || stage
}

const getHintLevelLabel = (level: number): string => {
  const map: Record<number, string> = { 1: '轻度', 2: '中度', 3: '重度' }
  return map[level] || '未知'
}

const getHintLevelType = (level: number): 'info' | 'warning' | 'danger' => {
  const map: Record<number, any> = { 1: 'info', 2: 'warning', 3: 'danger' }
  return map[level] || 'info'
}

const getRoleName = (roleId: number | null | undefined): string => {
  if (!roleId) return '未设置'
  const role = roles.value.find(r => r.roleInfo.roleId === roleId)
  return role?.roleInfo.roleName || '未知角色'
}

const formatTime = (time?: string): string => {
  if (!time) return '-'
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// ============================================================
// 加载数据
// ============================================================
const loadDetail = async () => {
  if (!scriptId) {
    ElMessage.warning('剧本ID不存在')
    router.back()
    return
  }

  loading.value = true
  try {
    const res = await getAdminScriptDetail(scriptId)
    const data = (res as any).data || res

    scriptInfo.value = data.scriptInfo || null
    stages.value = data.stages || []
    roles.value = data.roles || []
    clues.value = data.clues || []
    hints.value = data.hints || []
    review.value = data.review || null

    console.log('📋 加载审核详情成功:', data)
  } catch (error) {
    console.error('加载详情失败', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// ============================================================
// 审核操作
// ============================================================
const handleApprove = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要通过「${scriptInfo.value?.scriptName}」的审核吗？`,
      '审核通过',
      { confirmButtonText: '确认通过', cancelButtonText: '取消', type: 'info' }
    )
    await approveScript(scriptId)
    ElMessage.success('审核已通过')
    loadDetail()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('审核通过失败', error)
      ElMessage.error('操作失败')
    }
  }
}

const handleReject = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要驳回「${scriptInfo.value?.scriptName}」吗？`,
      '审核驳回',
      { confirmButtonText: '确认驳回', cancelButtonText: '取消', type: 'warning' }
    )
    await rejectScript(scriptId)
    ElMessage.success('已驳回')
    loadDetail()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('审核驳回失败', error)
      ElMessage.error('操作失败')
    }
  }
}

// ============================================================
// 生命周期
// ============================================================
onMounted(() => {
  loadDetail()
})
</script>

<style scoped lang="scss">
.admin-script-detail {
  min-height: 100vh;
  background: #0d0d0f;
  padding-bottom: 80px;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 80px 24px 20px;
}

.back-row {
  margin-bottom: 16px;

  .back-btn {
    color: #888;
    font-size: 14px;

    &:hover {
      color: #b89b6b;
    }
  }
}

.detail-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 16px;
  padding: 24px 28px;
}

.detail-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);
  margin-bottom: 20px;

  .detail-status {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 14px;
    color: #888;

    .submit-time {
      color: #666;
    }
  }

  .action-buttons {
    display: flex;
    gap: 10px;
  }
}

.script-header {
  display: flex;
  gap: 24px;
  margin-bottom: 24px;

  .cover-wrapper {
    flex-shrink: 0;
  }

  .script-info {
    flex: 1;

    h1 {
      font-size: 26px;
      font-weight: 600;
      color: #eaeaea;
      margin: 0 0 8px 0;
    }

    .meta-row {
      display: flex;
      gap: 16px;
      flex-wrap: wrap;
      font-size: 14px;
      color: #888;
      margin-bottom: 8px;

      .ai-tag {
        color: #4a9eff;
        background: rgba(74, 158, 255, 0.08);
        padding: 0 8px;
        border-radius: 4px;
      }

      .human-tag {
        color: #a855f7;
        background: rgba(168, 85, 247, 0.08);
        padding: 0 8px;
        border-radius: 4px;
      }
    }

    .price-row {
      display: flex;
      gap: 20px;
      align-items: center;

      .price {
        font-size: 22px;
        font-weight: 600;
        color: #b89b6b;
      }

      .play-count,
      .rating {
        font-size: 14px;
        color: #666;
      }
    }
  }
}

.detail-tabs {
  margin-top: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.04);
  padding-top: 16px;

  :deep(.el-tabs__item) {
    color: #888;

    &.is-active {
      color: #b89b6b;
    }
  }

  :deep(.el-tabs__active-bar) {
    background: #b89b6b;
  }
}

.tab-content {
  padding: 12px 0;
  min-height: 200px;
}

.story-content p {
  font-size: 15px;
  color: #ccc;
  line-height: 1.8;
}

.stage-item {
  padding: 10px 14px;
  background: rgba(255, 255, 255, 0.02);
  border-radius: 8px;
  margin-bottom: 8px;

  .stage-header {
    display: flex;
    align-items: center;
    gap: 12px;

    .stage-no {
      font-weight: 600;
      color: #b89b6b;
    }

    .stage-name {
      color: #eaeaea;
    }
  }
}

.role-item {
  padding: 14px 16px;
  background: rgba(255, 255, 255, 0.02);
  border-radius: 10px;
  margin-bottom: 12px;

  .role-header {
    display: flex;
    gap: 12px;
    align-items: center;
    margin-bottom: 4px;

    .role-name {
      font-size: 16px;
      font-weight: 500;
      color: #eaeaea;
    }

    .role-gender,
    .role-age {
      font-size: 13px;
      color: #666;
    }
  }

  .role-story {
    color: #aaa;
    font-size: 14px;
    line-height: 1.6;
    margin-bottom: 4px;
  }

  .role-secret {
    color: #b89b6b;
    font-size: 13px;
    display: flex;
    align-items: center;
    gap: 4px;
    background: rgba(184, 155, 107, 0.04);
    padding: 4px 10px;
    border-radius: 6px;
    margin-bottom: 6px;
  }

  .role-stages {
    display: flex;
    gap: 6px;

    .role-stage-tag {
      font-size: 11px;
      color: #666;
      background: rgba(255, 255, 255, 0.04);
      padding: 2px 10px;
      border-radius: 10px;
    }
  }
}

.clue-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  background: rgba(255, 255, 255, 0.02);
  border-radius: 8px;
  margin-bottom: 6px;

  .clue-name {
    color: #eaeaea;
    font-weight: 500;
    min-width: 100px;
  }

  .clue-desc {
    color: #888;
    font-size: 13px;
    margin-left: 8px;
  }
}

.hint-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  background: rgba(255, 255, 255, 0.02);
  border-radius: 8px;
  margin-bottom: 6px;

  .hint-content {
    color: #ccc;
    font-size: 14px;
  }

  .hint-condition {
    color: #666;
    font-size: 12px;
  }
}

.review-content {
  .review-section {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .review-item {
    .review-label {
      display: block;
      font-size: 14px;
      font-weight: 500;
      color: #aaa;
      margin-bottom: 2px;
    }

    .review-value {
      font-size: 14px;
      color: #ccc;
    }

    .review-text {
      font-size: 14px;
      color: #ccc;
      line-height: 1.7;
      background: rgba(255, 255, 255, 0.02);
      padding: 10px 14px;
      border-radius: 8px;
      white-space: pre-wrap;
      font-family: inherit;
      margin: 0;
    }
  }
}

.empty-tip {
  text-align: center;
  color: #444;
  padding: 40px 0;
}
</style>