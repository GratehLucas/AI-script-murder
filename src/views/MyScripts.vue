<template>
  <div class="my-scripts">
    <!-- Tab 切换 -->
    <div class="tabs-wrapper">
      <div 
        class="tab-item" 
        :class="{ active: activeTab === 'created' }"
        @click="activeTab = 'created'"
      >
        我创作的
      </div>
      <div 
        class="tab-item" 
        :class="{ active: activeTab === 'purchased' }"
        @click="activeTab = 'purchased'"
      >
        我购买的
      </div>
    </div>
    <!-- 加载中 -->
    <div v-if="loading" class="loading-tip">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>加载中...</span>
    </div>

    <!-- 空状态 -->
    <div v-else-if="(activeTab === 'created' ? scripts.length : purchasedScripts.length) === 0" class="my-scripts-placeholder">
      <el-empty :description="activeTab === 'created' ? '暂无上传的剧本' : '暂无购买的剧本'">
        <el-button v-if="activeTab === 'created'" type="primary" @click="handleGoUpload">去上传剧本</el-button>
      </el-empty>
    </div>

    <!-- 剧本列表 -->
    <div v-else class="scripts-list">
        <div v-for="script in (activeTab === 'created' ? scripts : purchasedScripts)" :key="script.scriptId" class="script-card">
        <!-- 封面 -->
        <div class="card-cover">
          <img :src="script.coverImage || defaultCover" alt="封面" />
          <span class="status-tag" :class="statusClass(script.status)">
            {{ statusText(script.status) }}
          </span>
        </div>

        <!-- 信息 -->
        <div class="card-info">
          <h3 class="script-title" :title="script.scriptName">
            {{ script.scriptName }}
          </h3>
          <div class="script-meta">
            <span>{{ script.playerCount }}人</span>
            <span>{{ script.duration }}小时</span>
            <span>{{ script.scriptType }}</span>
          </div>
          <div class="script-stats">
            <span>阅读 {{ script.playCount }}</span>
            <span>评分 {{ script.rating }}</span>
          </div>

          <!-- 操作按钮 -->
          <div v-if="activeTab === 'created'" class="card-actions">
            <!-- 只有待审核状态可以编辑 -->
            <el-button 
              size="small" 
              type="primary" 
              plain
              @click="handleEdit(script)"
              :disabled="script.status == 1"
              :title="script.status == 1 ? '仅待审核状态可编辑' : ''"
            >
              编辑
            </el-button>
            <el-button 
              size="small" 
              type="danger" 
              plain 
              @click="handleDelete(script)"
              :disabled="script.status === 1"
              :title="script.status === 1 ? '已发布剧本不可删除' : ''"
            >
              删除
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getMyScripts, getScriptDetail, getPurchasedScriptIds , deleteScript} from '@/api/script'
import type { Script } from '@/api/script'
import { watch } from 'vue'

const emit = defineEmits<{
  (e: 'goUpload'): void
  (e: 'edit', script: Script): void
}>()

// 状态
const scripts = ref<Script[]>([])
const loading = ref(false)
const activeTab = ref<'created' | 'purchased'>('created') // 当前 Tab
const purchasedScripts = ref<any[]>([]) // 已购买的剧本

// 默认封面（占位图）
const defaultCover = 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjEyMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMTAwJSIgaGVpZ2h0PSIxMDAlIiBmaWxsPSIjMWExYTFmIi8+PHRleHQgeD0iNTAlIiB5PSI1MCUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM2NjYiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGR5PSIuM2VtIj7liJjnmoTnroDpgIFdPC90ZXh0Pjwvc3ZnPg=='

// 状态映射（和后端对齐）
const statusMap: Record<number, { text: string; class: string }> = {
  0: { text: '待审核', class: 'status-pending' },   // 待审核
  1: { text: '已发布', class: 'status-published' }, // 已发布
  2: { text: '已驳回', class: 'status-rejected' }   // 已驳回
}

const statusText = (status: number) => statusMap[status]?.text || '未知'
const statusClass = (status: number) => statusMap[status]?.class || ''

// 跳转到上传页
const handleGoUpload = () => {
  emit('goUpload')
}

// 编辑剧本
const handleEdit = (script: Script) => {
  if (script.status === 1) {
    ElMessage.warning('已发布的剧本不可编辑')
    return
  }
  emit('edit', script)
}

const handleDelete = async (script: Script) => {
  if (script.status === 1) {
    ElMessage.warning('已发布的剧本不可删除')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定要删除「${script.scriptName}」吗？删除后不可恢复。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '确认删除', confirmButtonClass: 'btn-danger' }
    )
    const res: any = await deleteScript(script.scriptId)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      await loadScripts()
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (err: any) {
    if (err?.message) {
      ElMessage.error(err.message)
    }
    // 用户取消不做处理
  }
}

// 加载我的剧本列表
const loadScripts = async () => {
  loading.value = true
  try {
    const res: any = await getMyScripts()
    if (res.code === 200) {
      scripts.value = res.data || []
    } else {
      ElMessage.error(res.msg || '获取列表失败')
    }
  } catch (err: any) {
    console.error('加载剧本列表失败:', err)
    ElMessage.error(err.message || '加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
  
}

// 加载已购买的剧本
const loadPurchasedScripts = async () => {
  loading.value = true
  try {
    const res: any = await getPurchasedScriptIds()
    if (res.code === 200) {
      const scriptIds = res.data || []
      // 根据 ID 逐个获取剧本详情
      const promises = scriptIds.map((id: number) => getScriptDetail(id))
      const results = await Promise.all(promises)
      purchasedScripts.value = results.map((r: any) => r.data?.scriptInfo || r.data)
    } else {
      ElMessage.error(res.msg || '获取列表失败')
    }
  } catch (err: any) {
    console.error('加载已购剧本失败:', err)
    ElMessage.error(err.message || '加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (activeTab.value === 'created') {
    loadScripts()
  } else {
    loadPurchasedScripts()
  }
})

watch(activeTab, (newTab) => {
  if (newTab === 'created') {
    loadScripts()
  } else {
    loadPurchasedScripts()
  }
})

// 暴露给父组件调用
defineExpose({
  loadScripts
})
</script>

<style scoped lang="scss">
.tabs-wrapper {
  display: flex;
  gap: 24px;
  margin-bottom: 24px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);
  padding-bottom: 12px;

  .tab-item {
    font-size: 16px;
    color: #888;
    cursor: pointer;
    padding: 8px 0;
    position: relative;
    transition: all 0.3s ease;

    &:hover {
      color: #eaeaea;
    }

    &.active {
      color: #b89b6b;
      font-weight: 500;

      &::after {
        content: '';
        position: absolute;
        bottom: -13px;
        left: 0;
        right: 0;
        height: 2px;
        background: #b89b6b;
        border-radius: 2px;
      }
    }
  }
}
.my-scripts {
  min-height: 400px;
}

.loading-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 80px 0;
  color: #666;
  font-size: 14px;

  .el-icon {
    font-size: 20px;
    color: #b89b6b;
  }
}

.my-scripts-placeholder {
  padding: 80px 0;

  :deep(.el-empty__description) {
    color: #666;
  }

  :deep(.el-button--primary) {
    background: #b89b6b;
    border: none;
    color: #0a0a0f;
    border-radius: 10px;

    &:hover {
      background: #c9ae7e;
    }
  }
}

// 剧本列表
.scripts-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.script-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  overflow: hidden;
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(184, 155, 107, 0.2);
    transform: translateY(-2px);
  }
}

.card-cover {
  position: relative;
  height: 160px;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .status-tag {
    position: absolute;
    top: 10px;
    right: 10px;
    padding: 4px 10px;
    border-radius: 6px;
    font-size: 12px;
    backdrop-filter: blur(10px);

    &.status-pending {
      background: rgba(230, 162, 60, 0.15);
      color: #e6a23c;
    }

    &.status-published {
      background: rgba(103, 194, 58, 0.15);
      color: #67c23a;
    }

    &.status-rejected {
      background: rgba(245, 108, 108, 0.15);
      color: #f56c6c;
    }
  }
}

.card-info {
  padding: 16px;

  .script-title {
    font-size: 16px;
    font-weight: 500;
    color: #f0ece4;
    margin-bottom: 8px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .script-meta {
    display: flex;
    gap: 12px;
    font-size: 12px;
    color: #666;
    margin-bottom: 8px;
  }

  .script-stats {
    display: flex;
    gap: 16px;
    font-size: 12px;
    color: #888;
    margin-bottom: 12px;
  }

  .card-actions {
    display: flex;
    gap: 8px;

    .el-button {
      flex: 1;

      &.is-disabled {
        opacity: 0.4;
        cursor: not-allowed;
      }
    }
  }
}
</style>