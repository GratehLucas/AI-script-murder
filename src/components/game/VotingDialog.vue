<template>
  <el-dialog v-model="visible" title="投票指认" width="520px" :close-on-click-modal="false" :close-on-press-escape="false"
    class="voting-dialog" @close="handleClose">
    <div class="voting-content">
      <div class="voting-hint">
        <el-icon>
          <InfoFilled />
        </el-icon>
        <span>请投出你认为的凶手，每人仅限一票</span>
      </div>

      <div class="voting-options">
        <div v-for="player in players" :key="player.userId" class="voting-option" :class="{
          selected: selectedUserId === player.userId,
          disabled: hasVoted || votingEnded
        }" @click="selectPlayer(player)">
          <el-avatar :size="44" :src="player.avatar">
            {{ getDisplayName(player)?.charAt(0) || '?' }}
          </el-avatar>
          <div class="voting-option-info">
            <span class="voting-option-name">{{ getDisplayName(player) }}</span>
            <span class="voting-option-role">{{ getRoleName(player.userId) }}</span>
          </div>
          <span v-if="selectedUserId === player.userId" class="selected-check">
            <el-icon>
              <Check />
            </el-icon>
          </span>
        </div>
      </div>

      <div v-if="hasVoted" class="voting-status voted">
        <el-icon>
          <CircleCheck />
        </el-icon>
        <span>您已投票，等待其他玩家...</span>
      </div>

      <div v-if="votingEnded" class="voting-status ended">
        <el-icon>
          <Timer />
        </el-icon>
        <span>投票已结束，正在统计结果...</span>
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose" :disabled="submitting">
        {{ hasVoted || votingEnded ? '关闭' : '取消' }}
      </el-button>
      <el-button type="primary" @click="handleSubmit"
        :disabled="!selectedUserId || hasVoted || votingEnded || submitting" :loading="submitting">
        {{ submitting ? '提交中...' : '确认投票' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled, Check, CircleCheck, Timer } from '@element-plus/icons-vue'
import { submitVote } from '@/api/dm'
import { stageReady } from '@/api/room'

// ============================================================
// Props
// ============================================================
interface Player {
  userId: number
  nickname: string
  avatar: string | null
  roleId: number | null
  roleName?: string | null
}

const props = defineProps<{
  modelValue: boolean
  roomId: string
  players: Player[]
  currentUserId: number
  getRoleName: (userId: number) => string
}>()

// ============================================================
// Emits
// ============================================================
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'vote-submitted'): void
  (e: 'vote-closed'): void
}>()

// ============================================================
// 状态
// ============================================================
const visible = ref(false)
const selectedUserId = ref<number | null>(null)
const hasVoted = ref(false)
const votingEnded = ref(false)
const submitting = ref(false)

// ============================================================
// 计算属性
// ============================================================
const selectablePlayers = computed(() => {
  // 过滤掉当前玩家自己
  return props.players.filter(p => p.userId !== props.currentUserId)
})

// ============================================================
// 方法
// ============================================================
const selectPlayer = (player: Player) => {
  if (hasVoted.value || votingEnded.value) return
  if (player.userId === props.currentUserId) {
    ElMessage.warning('不能投给自己')
    return
  }
  selectedUserId.value = player.userId
}

const handleSubmit = async () => {
  if (!selectedUserId.value) {
    ElMessage.warning('请选择一名玩家')
    return
  }

  // 获取被投票玩家的角色ID
  const targetPlayer = props.players.find(p => p.userId === selectedUserId.value)
  if (!targetPlayer?.roleId) {
    ElMessage.warning('该玩家尚未分配角色')
    return
  }

  submitting.value = true
  try {
    await submitVote(props.roomId, targetPlayer.roleId)
    hasVoted.value = true
    ElMessage.success('投票成功！')
    emit('vote-submitted')

    // ✅ 投票成功后标记该玩家已就绪，触发阶段推进
    await stageReady(props.roomId)

  } catch (error: any) {
    ElMessage.error(error.message || '投票失败')
  } finally {
    submitting.value = false
  }
}

// 获取显示名称（游戏开始后显示角色名，否则显示昵称）
const getDisplayName = (player: Player) => {
  // 如果玩家已分配角色且有角色名，显示角色名
  if (player.roleId && player.roleName) {
    return player.roleName
  }
  // 否则显示用户昵称
  return player.nickname || '玩家'
}

const handleClose = () => {
  visible.value = false
  emit('update:modelValue', false)
  emit('vote-closed')
}

const resetState = () => {
  selectedUserId.value = null
  hasVoted.value = false
  votingEnded.value = false
  submitting.value = false
}

// 监听外部控制显示
watch(
  () => props.modelValue,
  (val) => {
    visible.value = val
    if (val) {
      resetState()
    }
  },
  { immediate: true }
)

// ============================================================
// 对外暴露方法（供父组件调用）
// ============================================================
defineExpose({
  resetState,
  setVotingEnded: () => { votingEnded.value = true }
})
</script>

<style scoped lang="scss">
.voting-dialog {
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
}

.voting-content {
  .voting-hint {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    color: #888;
    padding: 10px 14px;
    background: rgba(255, 255, 255, 0.02);
    border-radius: 8px;
    margin-bottom: 16px;
    border: 1px solid rgba(255, 255, 255, 0.04);

    .el-icon {
      font-size: 18px;
      color: #b89b6b;
    }
  }

  .voting-options {
    display: flex;
    flex-direction: column;
    gap: 8px;
    max-height: 320px;
    overflow-y: auto;

    &::-webkit-scrollbar {
      width: 4px;
    }

    &::-webkit-scrollbar-thumb {
      background: rgba(255, 255, 255, 0.06);
      border-radius: 4px;
    }
  }

  .voting-option {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px 16px;
    background: rgba(255, 255, 255, 0.02);
    border: 2px solid rgba(255, 255, 255, 0.04);
    border-radius: 10px;
    cursor: pointer;
    transition: all 0.3s ease;

    &:hover:not(.disabled) {
      background: rgba(255, 255, 255, 0.04);
      border-color: rgba(255, 255, 255, 0.08);
    }

    &.selected {
      border-color: #b89b6b;
      background: rgba(184, 155, 107, 0.06);

      .selected-check {
        opacity: 1;
      }
    }

    &.disabled {
      cursor: not-allowed;
      opacity: 0.6;
    }

    .voting-option-info {
      flex: 1;
      display: flex;
      flex-direction: column;

      .voting-option-name {
        font-size: 15px;
        color: #230303;
        font-weight: 500;
      }

      .voting-option-role {
        font-size: 12px;
        color: #666;
      }
    }

    .selected-check {
      color: #b89b6b;
      font-size: 20px;
      opacity: 0;
      transition: opacity 0.3s ease;
    }
  }

  .voting-status {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 12px;
    border-radius: 8px;
    margin-top: 12px;
    font-size: 14px;

    .el-icon {
      font-size: 18px;
    }

    &.voted {
      background: rgba(76, 175, 80, 0.06);
      border: 1px solid rgba(76, 175, 80, 0.1);
      color: #4caf50;
    }

    &.ended {
      background: rgba(255, 183, 77, 0.06);
      border: 1px solid rgba(255, 183, 77, 0.1);
      color: #ffb74d;
    }
  }
}
</style>