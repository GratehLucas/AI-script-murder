<template>
  <div class="script-detail">
    <NavBar />

    <main class="main-content">
      <div class="back-row">
        <el-button text @click="router.back()" class="back-btn">
          <el-icon>
            <ArrowLeft />
          </el-icon> 返回
        </el-button>
      </div>

      <div class="detail-card" v-loading="loading">
        <!-- ========================================================== -->
        <!-- 顶部：封面 + 基本信息 -->
        <!-- ========================================================== -->
        <div class="detail-top">
          <div class="cover-wrapper">
            <div class="cover-image" :style="{ backgroundImage: 'url(' + (scriptInfo?.coverImage || '') + ')' }">
              <span v-if="!scriptInfo?.coverImage" class="cover-placeholder">📜</span>
            </div>
          </div>

          <div class="info-wrapper">
            <div class="info-header">
              <h1>{{ scriptInfo?.scriptName || '未命名剧本' }}</h1>
              <div class="tags-row">
                <el-tag size="small" type="warning">{{ scriptInfo?.scriptType || '未知类型' }}</el-tag>
                <el-tag size="small" :type="getDifficultyType(scriptInfo?.difficulty)">
                  {{ getDifficultyLabel(scriptInfo?.difficulty) }}
                </el-tag>
                <el-tag size="small" type="info">{{ scriptInfo?.playerCount || 0 }}人</el-tag>
                <el-tag size="small" type="info">{{ scriptInfo?.duration || 0 }}H</el-tag>
                <el-tag v-if="scriptInfo?.isAiGenerated === 1" size="small" type="primary">AI生成</el-tag>
                <el-tag v-else size="small" type="info">人工创作</el-tag>
              </div>
            </div>

            <!-- 信息卡片网格 -->
            <div class="info-grid">
              <div class="info-card">
                <div class="info-card-icon author">
                  <el-icon>
                    <User />
                  </el-icon>
                </div>
                <div class="info-card-content">
                  <span class="info-card-label">作者</span>
                  <span class="info-card-value">{{ scriptInfo?.author || '未知' }}</span>
                </div>
              </div>
              <div class="info-card">
                <div class="info-card-icon rating">
                  <el-icon>
                    <Star />
                  </el-icon>
                </div>
                <div class="info-card-content">
                  <span class="info-card-label">评分</span>
                  <span class="info-card-value">{{ scriptInfo?.rating || '暂无' }}</span>
                </div>
              </div>
              <div class="info-card">
                <div class="info-card-icon plays">
                  <el-icon>
                    <View />
                  </el-icon>
                </div>
                <div class="info-card-content">
                  <span class="info-card-label">游玩次数</span>
                  <span class="info-card-value">{{ scriptInfo?.playCount ? '99+' : '99+' }}</span>
                </div>
              </div>
              <div class="info-card">
                <div class="info-card-icon gender">
                  <el-icon>
                    <Male />
                  </el-icon>
                </div>
                <div class="info-card-content">
                  <span class="info-card-label">角色性别</span>
                  <span class="info-card-value">
                    <span class="male-count">♂ {{ maleCount }}</span>
                    <span class="female-count">♀ {{ femaleCount }}</span>
                  </span>
                </div>
              </div>
            </div>

            <div class="info-actions">
              <span class="price-tag">
                {{ Number(scriptInfo?.price) === 0 ? '免费' : scriptInfo?.price + ' 积分' }}
              </span>
              <el-button type="primary" size="large" class="btn-buy" @click="handleBuy" :disabled="isOwned">
                {{ isOwned ? '已购买' : (Number(scriptInfo?.price) === 0 ? '免费获取' : '立即购买') }}
              </el-button>
              <el-button type="success" size="large" class="btn-create-room" @click="handleCreateRoom">
                <el-icon>
                  <Plus />
                </el-icon> 创建房间
              </el-button>
            </div>
          </div>
        </div>

        <!-- ========================================================== -->
        <!-- Tab 切换 -->
        <!-- ========================================================== -->
        <div class="detail-tabs">
          <el-tabs v-model="activeTab" class="custom-tabs">
            <el-tab-pane label="📖 剧本简介" name="desc">
              <div class="tab-content">
                <p class="content-text">{{ scriptInfo?.description || '暂无简介' }}</p>
              </div>
            </el-tab-pane>

            <el-tab-pane label="🌍 背景故事" name="story">
              <div class="tab-content">
                <p class="content-text">{{ scriptInfo?.backgroundStory || '暂无背景故事' }}</p>
              </div>
            </el-tab-pane>

            <el-tab-pane label="🎭 角色列表" name="roles">
              <div class="tab-content">
                <div class="roles-list">
                  <div v-for="role in roles" :key="role.roleId" class="role-item">
                    <div class="role-avatar">
                      <el-avatar :size="44" :class="{
                        'gender-male': role.gender === '男',
                        'gender-female': role.gender === '女',
                        'gender-unknown': role.gender !== '男' && role.gender !== '女'
                      }">
                        {{ role.roleName?.charAt(0) || '?' }}
                      </el-avatar>
                    </div>
                    <div class="role-info">
                      <span class="role-name">{{ role.roleName }}</span>
                      <span class="role-meta">
                        <span class="role-gender">{{ role.gender === '男' ? '♂' : role.gender === '女' ? '♀' : '未知'
                        }}</span>
                        <span v-if="role.age" class="role-age">{{ role.age }}岁</span>
                      </span>
                    </div>
                  </div>
                  <div v-if="roles.length === 0" class="empty-tip">
                    <el-empty description="暂无角色信息" />
                  </div>
                </div>
              </div>
            </el-tab-pane>

            <el-tab-pane label="🔍 线索" name="clues">
              <div class="tab-content">
                <div class="clue-summary">
                  <div class="clue-number-display">
                    <span class="clue-number">{{ clues.length }}</span>
                    <span class="clue-label">条线索</span>
                  </div>
                  <p class="clue-hint">💡 线索将在游戏过程中逐步解锁</p>
                </div>
              </div>
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>
    </main>

    <BottomNav />

    <!-- 购买弹窗 -->
    <el-dialog v-model="showBuyDialog" title="确认购买" width="420px" class="buy-dialog">
      <div class="buy-content">
        <div class="buy-script-info">
          <span class="buy-name">{{ scriptInfo?.scriptName }}</span>
          <span class="buy-price">{{ Number(scriptInfo?.price) === 0 ? '免费' : scriptInfo?.price + ' 积分' }}</span>
        </div>
        <p class="buy-tip">确认购买后，该剧本将加入「我的剧本」列表</p>
      </div>
      <template #footer>
        <el-button @click="showBuyDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmBuy">确认购买</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft, User, Star, View, Male, Plus
} from '@element-plus/icons-vue'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import { getScriptDetail, buyScript, checkScriptOwnership } from '@/api/script'
import { createRoom } from '@/api/room'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const scriptId = Number(route.params.id)

// ============================================================
// 状态
// ============================================================
const loading = ref(false)
const activeTab = ref('desc')
const showBuyDialog = ref(false)

const scriptInfo = ref<any>(null)
const roles = ref<any[]>([])
const clues = ref<any[]>([])
const isOwned = ref(false) // 是否已购买

// ✅ 计算男女数量
const maleCount = computed(() => {
  return roles.value.filter(r => r.gender === '男').length
})

const femaleCount = computed(() => {
  return roles.value.filter(r => r.gender === '女').length
})

// ============================================================
// 辅助函数
// ============================================================
const getDifficultyLabel = (diff: number): string => {
  const map: Record<number, string> = { 1: '简单', 2: '中等', 3: '困难' }
  return map[diff] || '未知'
}

const getDifficultyType = (diff: number): 'success' | 'warning' | 'danger' | 'info' => {
  const map: Record<number, any> = { 1: 'success', 2: 'warning', 3: 'danger' }
  return map[diff] || 'info'
}

// ============================================================
// 加载数据
// ============================================================
const loadData = async () => {
  if (!scriptId) {
    ElMessage.warning('剧本ID不存在')
    router.back()
    return
  }

  loading.value = true
  try {
    const res = await getScriptDetail(scriptId) as any
    const data = res.data || res

    scriptInfo.value = data.scriptInfo || data
    roles.value = data.roles?.map((r: any) => r.roleInfo || r) || []
    clues.value = data.clues || []

    await checkOwnership()
  } catch (error) {
    console.error('加载剧本详情失败', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}
// 检查是否已购买
const checkOwnership = async () => {
  if (!scriptId) return
  try {
    const res = await checkScriptOwnership(scriptId) as any
    isOwned.value = res.data?.owned ?? false
  } catch (error) {
    console.error('检查购买状态失败', error)
  }
}

// ============================================================
// 操作
// ============================================================
const handleBuy = () => {
  showBuyDialog.value = true
}

const confirmBuy = async () => {
  try {
    const res = await buyScript(scriptId) as any
    if (res.code === 200 || res.data) {
      ElMessage.success('购买成功！')
      isOwned.value = true
      showBuyDialog.value = false

      // 购买成功后刷新用户余额（更新导航栏的显示）
      const userStore = useUserStore()
      if (userStore.userInfo) {
        const newBalance = Number(userStore.userInfo.balance) - Number(scriptInfo.value?.price || 0)
        userStore.setUserInfo({
          ...userStore.userInfo,
          balance: newBalance
        })
      }
    } else {
      ElMessage.error(res.msg || '购买失败')
    }
  } catch (error: any) {
    ElMessage.error(error.message || '购买失败')
  }
}

const handleCreateRoom = async () => {
  try {
    const res = await createRoom({
      scriptId: scriptInfo.value.scriptId,
      roomName: scriptInfo.value.scriptName,
      password: undefined
    })
    const data = res.data
    if (data?.roomId) {
      router.push(`/room/${data.roomId}`)
    } else {
      ElMessage.error('创建房间失败')
    }
  } catch (error: any) {
    ElMessage.error(error.message || '创建房间失败')
  }
}

// ============================================================
// 生命周期
// ============================================================
onMounted(() => {
  loadData()
})
</script>

<style scoped lang="scss">
.script-detail {
  min-height: 100vh;
  background: #0d0d0f;
  padding-bottom: 80px;
}

.main-content {
  max-width: 1100px;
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
  padding: 36px 40px 28px;
}

/* ============================================================
   顶部区域
   ============================================================ */
.detail-top {
  display: flex;
  gap: 36px;
  padding-bottom: 28px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);

  .cover-wrapper {
    flex-shrink: 0;

    .cover-image {
      width: 240px;
      height: 320px;
      border-radius: 14px;
      background-size: cover;
      background-position: center;
      display: flex;
      align-items: center;
      justify-content: center;
      background-color: #1a1a1a;

      .cover-placeholder {
        font-size: 52px;
        color: rgba(255, 255, 255, 0.08);
      }
    }
  }

  .info-wrapper {
    flex: 1;
    display: flex;
    flex-direction: column;

    .info-header {
      h1 {
        font-size: 30px;
        font-weight: 600;
        color: #eaeaea;
        margin: 0 0 12px 0;
      }

      .tags-row {
        display: flex;
        gap: 8px;
        flex-wrap: wrap;
      }
    }

    // 信息卡片网格
    .info-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 10px;
      margin: 16px 0 18px;

      .info-card {
        display: flex;
        align-items: center;
        gap: 12px;
        padding: 10px 16px;
        background: rgba(255, 255, 255, 0.02);
        border: 1px solid rgba(255, 255, 255, 0.04);
        border-radius: 10px;
        transition: all 0.3s ease;

        &:hover {
          background: rgba(255, 255, 255, 0.04);
          border-color: rgba(255, 255, 255, 0.08);
        }

        .info-card-icon {
          width: 36px;
          height: 36px;
          border-radius: 8px;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 16px;
          flex-shrink: 0;

          &.author {
            background: rgba(184, 155, 107, 0.12);
            color: #b89b6b;
          }

          &.rating {
            background: rgba(255, 183, 77, 0.12);
            color: #ffb74d;
          }

          &.plays {
            background: rgba(74, 158, 255, 0.12);
            color: #4a9eff;
          }

          &.gender {
            background: rgba(168, 85, 247, 0.12);
            color: #a855f7;
          }
        }

        .info-card-content {
          display: flex;
          flex-direction: column;

          .info-card-label {
            font-size: 11px;
            color: #555;
            text-transform: uppercase;
            letter-spacing: 0.5px;
          }

          .info-card-value {
            font-size: 15px;
            font-weight: 500;
            color: #eaeaea;

            .male-count {
              color: #4a9eff;
              margin-right: 10px;
            }

            .female-count {
              color: #f06292;
            }
          }
        }
      }
    }

    .info-actions {
      display: flex;
      align-items: center;
      gap: 16px;
      padding-top: 16px;
      border-top: 1px solid rgba(255, 255, 255, 0.04);
      margin-top: auto;

      .price-tag {
        font-size: 28px;
        font-weight: 600;
        color: #b89b6b;
      }

      .btn-buy {
        background: #b89b6b;
        border: none;
        color: #0d0d0f;
        font-weight: 500;
        padding: 10px 32px;

        &:hover {
          background: #c9ae7e;
        }
      }

      .btn-create-room {
        background: rgba(255, 255, 255, 0.06);
        border: 1px solid rgba(255, 255, 255, 0.08);
        color: #eaeaea;
        font-weight: 500;
        padding: 10px 32px;

        &:hover {
          background: rgba(255, 255, 255, 0.1);
        }
      }
    }
  }
}

/* ============================================================
   Tab 区域
   ============================================================ */
.detail-tabs {
  margin-top: 24px;

  .custom-tabs {
    :deep(.el-tabs__header) {
      margin-bottom: 16px;
      border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    }

    :deep(.el-tabs__item) {
      color: #888;
      font-size: 15px;
      padding: 0 24px;
      height: 44px;
      line-height: 44px;

      &:hover {
        color: #eaeaea;
      }

      &.is-active {
        color: #b89b6b;
      }
    }

    :deep(.el-tabs__active-bar) {
      background: #b89b6b;
      height: 2px;
      border-radius: 2px;
    }
  }
}

.tab-content {
  min-height: 160px;
  padding: 4px 0;

  .content-text {
    font-size: 15px;
    color: #ccc;
    line-height: 1.8;
    margin: 0;
    padding: 4px 0;
  }
}

/* ============================================================
   角色列表
   ============================================================ */
.roles-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.role-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 18px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 10px;
  transition: all 0.3s ease;

  &:hover {
    background: rgba(255, 255, 255, 0.04);
    border-color: rgba(255, 255, 255, 0.08);
  }

  .role-avatar {
    flex-shrink: 0;

    :deep(.el-avatar) {
      color: #130c0c;
      font-weight: 700;
      border: none;
    }

    // 男角色 - 蓝色系
    &:has(.gender-male) :deep(.el-avatar),
    .gender-male :deep(.el-avatar) {
      background: #a0c7f2;
    }

    // 女角色 - 粉色系
    &:has(.gender-female) :deep(.el-avatar),
    .gender-female :deep(.el-avatar) {
      background: #f6b8cd;
    }

    // 未知性别 - 金色
    &:has(.gender-unknown) :deep(.el-avatar),
    .gender-unknown :deep(.el-avatar) {
      background: #b89b6b;
    }
  }

  .role-info {
    display: flex;
    align-items: center;
    gap: 14px;

    .role-name {
      font-size: 16px;
      font-weight: 500;
      color: #eaeaea;
    }

    .role-meta {
      display: flex;
      gap: 10px;
      font-size: 13px;
      color: #666;

      .role-gender {
        color: #888;
      }

      .role-age {
        color: #555;
      }
    }
  }
}

.empty-tip {
  padding: 30px 0;
}

/* ============================================================
   线索统计
   ============================================================ */
.clue-summary {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 30px 0;

  .clue-number-display {
    display: flex;
    align-items: baseline;
    gap: 10px;

    .clue-number {
      font-size: 48px;
      font-weight: 600;
      color: #b89b6b;
    }

    .clue-label {
      font-size: 16px;
      color: #888;
    }
  }

  .clue-hint {
    margin-top: 10px;
    font-size: 14px;
    color: #555;
  }
}

/* ============================================================
   购买弹窗
   ============================================================ */
.buy-dialog {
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

  .buy-content {
    text-align: center;

    .buy-script-info {
      display: flex;
      justify-content: center;
      align-items: center;
      gap: 16px;

      .buy-name {
        font-size: 18px;
        color: #eaeaea;
        font-weight: 500;
      }

      .buy-price {
        font-size: 22px;
        font-weight: 600;
        color: #b89b6b;
      }
    }

    .buy-tip {
      font-size: 14px;
      color: #666;
      margin: 12px 0 0;
    }
  }

  .el-button--primary {
    background: #b89b6b;
    border: none;
    color: #0d0d0f;
    font-weight: 500;

    &:hover {
      background: #c9ae7e;
    }
  }
}

/* ============================================================
   响应式
   ============================================================ */
@media (max-width: 820px) {
  .detail-card {
    padding: 24px 20px;
  }

  .detail-top {
    flex-direction: column;
    align-items: center;
    gap: 24px;

    .cover-wrapper .cover-image {
      width: 200px;
      height: 270px;
    }

    .info-wrapper {
      width: 100%;

      .info-grid {
        grid-template-columns: 1fr 1fr;
      }

      .info-actions {
        flex-wrap: wrap;
        justify-content: center;
      }
    }
  }
}

@media (max-width: 500px) {
  .detail-top .info-wrapper .info-grid {
    grid-template-columns: 1fr;
  }

  .detail-top .info-wrapper .info-actions {
    flex-direction: column;
    align-items: stretch;

    .btn-buy,
    .btn-create-room {
      width: 100%;
      justify-content: center;
    }
  }

  .role-item {
    .role-info {
      flex-wrap: wrap;
      gap: 6px;
    }
  }
}
</style>