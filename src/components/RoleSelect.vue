<template>
  <div class="role-select-area">
    <div class="role-select-header">
      <h2>🎭 选择你的角色</h2>
      <p class="select-hint">点击角色卡片查看详情，确认后锁定</p>
    </div>

    <div class="role-select-grid">
      <div
        v-for="role in availableRoles"
        :key="role.roleId"
        class="role-select-card"
        :class="{
          selected: mySelectedRoleId === role.roleId,
          'preview': previewRoleId === role.roleId && mySelectedRoleId !== role.roleId,
          taken: isRoleTaken(role.roleId) && mySelectedRoleId !== role.roleId
        }"
        @click="handleCardClick(role.roleId)"
      >
        <div class="role-avatar">
          <el-avatar :size="56">
            {{ role.roleName?.charAt(0) || '?' }}
          </el-avatar>
        </div>
        <div class="role-name">{{ role.roleName }}</div>
        <div class="role-gender">{{ role.gender === '男' ? '♂' : '♀' }}</div>
        <div class="role-story">{{ truncateText(role.characterStory, 50) }}</div>
        <div class="role-status">
          <el-tag v-if="mySelectedRoleId === role.roleId" type="success" size="small">✅ 已选择</el-tag>
          <el-tag v-else-if="isRoleTaken(role.roleId)" type="info" size="small">已被选</el-tag>
          <el-tag v-else type="primary" size="small">点击查看</el-tag>
        </div>
      </div>
    </div>

    <!-- 角色详情 & 确认弹窗 -->
    <el-dialog v-model="showDetail" width="480px" :title="detailRole?.roleName" class="role-detail-dialog">
      <div v-if="detailRole" class="role-detail-content">
        <div class="role-detail-header">
          <el-avatar :size="64">
            {{ detailRole.roleName?.charAt(0) || '?' }}
          </el-avatar>
          <div class="role-detail-info">
            <div class="role-detail-name">{{ detailRole.roleName }}</div>
            <div class="role-detail-meta">
              <span>{{ detailRole.gender === '男' ? '♂ 男' : '♀ 女' }}</span>
              <span v-if="detailRole.age"> · {{ detailRole.age }}岁</span>
            </div>
          </div>
        </div>

        <div class="role-detail-section">
          <div class="role-detail-label">角色故事</div>
          <div class="role-detail-desc">{{ truncateText(detailRole.characterStory, 50) || '暂无介绍' }}</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="showDetail = false" :disabled="selectingLoading">再想想</el-button>
        <el-button type="primary" :disabled="confirmBtnDisabled" :loading="selectingLoading" @click="handleConfirmSelect">
          {{ confirmBtnText }}
        </el-button>
      </template>
    </el-dialog>

    <div v-if="allSelected" class="role-select-done">
      <el-alert title="所有玩家已选完角色，点击底部「准备就绪」开始游戏" type="success" show-icon :closable="false" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAvailableRoles, selectRole as selectRoleApi, unselectRole } from '@/api/room'

const props = defineProps<{
  roomId: string
  players: any[]
  currentUserId: number
  currentStage: string
  stageReadyMap: Map<number, boolean>
}>()

const emit = defineEmits<{
  (e: 'role-selected'): void
  (e: 'stage-change', stage: string): void
}>()

const availableRoles = ref<any[]>([])
const mySelectedRoleId = ref<number | null>(null)
const previewRoleId = ref<number | null>(null)
const showDetail = ref(false)
const selectingLoading = ref(false)
const detailRole = computed(() => availableRoles.value.find(r => r.roleId === previewRoleId.value))

const isMySelectedRole = computed(() => {
  return mySelectedRoleId.value !== null && mySelectedRoleId.value === previewRoleId.value
})

const amIReady = computed(() => {
  return props.stageReadyMap?.get(props.currentUserId) || false
})

const confirmBtnDisabled = computed(() => {
  if (selectingLoading.value) return true
  // 自己选的 → 如果已就绪，不能取消；否则可以取消
  if (isMySelectedRole.value) {
    return amIReady.value
  }
  // 被别人选了 → 禁用
  if (detailRole.value?.taken) return true
  // 没选的 → 如果已就绪，也不能选新的
  if (amIReady.value) return true
  return false
})

const confirmBtnText = computed(() => {
  if (isMySelectedRole.value) {
    return amIReady.value ? '已就绪，无法取消' : '取消选择'
  }
  if (detailRole.value?.taken) return '已被他人选择'
  if (amIReady.value) return '已就绪，无法更换'
  return '确认选择'
})

const selectedCount = computed(() => {
  return props.players.filter(p => p.roleId).length
})

const totalPlayers = computed(() => {
  return props.players.length
})

const allSelected = computed(() => {
  return selectedCount.value === totalPlayers.value && totalPlayers.value > 0
})

const isRoleTaken = (roleId: number) => {
  const role = availableRoles.value.find(r => r.roleId === roleId)
  return role?.taken || false
}

const truncateText = (text: string | undefined | null, maxLen: number) => {
  if (!text) return ''
  if (text.length <= maxLen) return text
  return text.slice(0, maxLen) + '...'
}

const loadAvailableRoles = async () => {
  try {
    const res = await getAvailableRoles(props.roomId)
    availableRoles.value = (res as any).data || []
  } catch (error) {
    console.error('加载可选角色失败', error)
  }
}

const handleCardClick = (roleId: number) => {
  // 已选的角色 → 可以取消
  if (mySelectedRoleId.value === roleId) {
    previewRoleId.value = roleId
    showDetail.value = true
    return
  }

  // 已被选的 → 也可以看详情
  if (isRoleTaken(roleId)) {
    previewRoleId.value = roleId
    showDetail.value = true
    return
  }

  // 未选的 → 打开详情确认
  previewRoleId.value = roleId
  showDetail.value = true
}

const handleConfirmSelect = async () => {
  if (!previewRoleId.value || selectingLoading.value) return
  const roleId = previewRoleId.value

  // 如果是已选的 → 取消
  if (mySelectedRoleId.value === roleId) {
    selectingLoading.value = true
    try {
      await unselectRole(props.roomId, roleId)
      mySelectedRoleId.value = null
      ElMessage.success('已取消选择')
      emit('role-selected')
      showDetail.value = false
      await loadAvailableRoles()
    } catch (error: any) {
      ElMessage.error(error.message || '取消选择失败')
    } finally {
      selectingLoading.value = false
    }
    return
  }

  // 已选了其他角色 → 不能选新的
  if (mySelectedRoleId.value) {
    ElMessage.warning('你已选择角色，请先取消再换')
    return
  }

  // 确认选择
  selectingLoading.value = true
  try {
    await selectRoleApi(props.roomId, roleId)
    mySelectedRoleId.value = roleId
    ElMessage.success('角色选择成功！')
    emit('role-selected')
    showDetail.value = false
    await loadAvailableRoles()
  } catch (error: any) {
    ElMessage.error(error.message || '选择失败')
    // 选择失败，刷新列表
    await loadAvailableRoles()
  } finally {
    selectingLoading.value = false
  }
}


// 监听 currentStage 变化
watch(() => props.currentStage, (newStage) => {
  if (newStage === 'selecting') {
    loadAvailableRoles()
    const me = props.players.find(p => p.userId === props.currentUserId)
    if (me?.roleId) {
      mySelectedRoleId.value = me.roleId
    }
  }
}, { immediate: true })

onMounted(() => {
  if (props.currentStage === 'selecting') {
    loadAvailableRoles()
  }
})
</script>

<style scoped lang="scss">
.role-select-area {
  padding: 24px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 16px;
  margin-bottom: 16px;

  .role-select-header {
    text-align: center;
    margin-bottom: 16px;

    h2 {
      font-size: 24px;
      color: #eaeaea;
      margin-bottom: 4px;
    }

    .select-hint {
      font-size: 14px;
      color: #666;
    }
  }

  .role-select-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
    gap: 16px;
  }

  .role-select-card {
    background: rgba(255, 255, 255, 0.02);
    border: 2px solid rgba(255, 255, 255, 0.04);
    border-radius: 12px;
    padding: 16px;
    text-align: center;
    cursor: pointer;
    transition: all 0.3s ease;

    &:hover:not(.taken):not(.selected) {
      border-color: rgba(184, 155, 107, 0.3);
      transform: translateY(-2px);
    }

    &.selected {
      border-color: #4caf50;
      background: rgba(76, 175, 80, 0.06);
    }

    &.taken {
      opacity: 0.5;
      cursor: not-allowed;
    }

    .role-avatar {
      margin-bottom: 8px;
    }

    .role-name {
      font-size: 16px;
      font-weight: 500;
      color: #eaeaea;
    }

    .role-gender {
      font-size: 14px;
      color: #666;
      margin: 2px 0;
    }

    .role-story {
      font-size: 12px;
      color: #666;
      margin: 4px 0 8px;
      line-height: 1.4;
      min-height: 32px;
    }

    .role-status {
      .el-tag {
        font-size: 12px;
      }
    }

    &.preview {
      border-color: rgba(79, 70, 229, 0.5);
      background: rgba(79, 70, 229, 0.06);
    }
  }

  .role-select-done {
    margin-top: 16px;

    :deep(.el-alert) {
      background: rgba(76, 175, 80, 0.06) !important;
      border: 1px solid rgba(76, 175, 80, 0.1) !important;
      border-radius: 8px !important;

      .el-alert__title {
        color: #4caf50 !important;
      }
    }
  }
}

.role-detail-dialog {
  :deep(.el-dialog) {
    background: #1a1a2e;
    border: 1px solid rgba(255, 255, 255, 0.06);

    .el-dialog__title {
      color: #eaeaea;
    }

    .el-dialog__headerbtn {
      color: #888;
    }
  }
}

.role-detail-content {
  .role-detail-header {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-bottom: 20px;
    padding-bottom: 16px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  }

  .role-detail-info {
    flex: 1;
  }

  .role-detail-name {
    font-size: 20px;
    font-weight: 600;
    color: #eaeaea;
    margin-bottom: 4px;
  }

  .role-detail-meta {
    font-size: 13px;
    color: #888;
  }

  .role-detail-section {
    margin-bottom: 16px;
  }

  .role-detail-label {
    font-size: 13px;
    color: #b89b6b;
    margin-bottom: 6px;
    font-weight: 500;
  }

  .role-detail-desc {
    font-size: 14px;
    color: #ccc;
    line-height: 1.6;
  }
}
</style>