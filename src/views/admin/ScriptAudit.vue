<template>
  <div class="admin-audit">
    <NavBar />

    <main class="main-content">
      <!-- 页面头部 -->
      <div class="page-header">
        <div class="header-left">
          <div class="header-icon">
            <el-icon>
              <DocumentChecked />
            </el-icon>
          </div>
          <div>
            <h1>剧本审核</h1>
            <p class="header-sub">管理所有用户提交的剧本，审核通过后即可上架商城</p>
          </div>
        </div>
        <div class="header-right">
          <el-tag type="warning" size="large" effect="plain">
            待审核：{{ stats.pending }}
          </el-tag>
        </div>
      </div>

      <!-- 统计卡片 -->
      <div class="stat-cards">
        <div class="stat-card" :class="{ active: filters.status === undefined }" @click="setStatusFilter(undefined)">
          <div class="stat-icon all">
            <el-icon>
              <List />
            </el-icon>
          </div>
          <div class="stat-info">
            <span class="stat-number">{{ stats.total }}</span>
            <span class="stat-label">全部剧本</span>
          </div>
        </div>
        <div class="stat-card pending" :class="{ active: filters.status === 0 }" @click="setStatusFilter(0)">
          <div class="stat-icon">
            <el-icon>
              <Clock />
            </el-icon>
          </div>
          <div class="stat-info">
            <span class="stat-number">{{ stats.pending }}</span>
            <span class="stat-label">⏳ 待审核</span>
          </div>
        </div>
        <div class="stat-card approved" :class="{ active: filters.status === 1 }" @click="setStatusFilter(1)">
          <div class="stat-icon">
            <el-icon>
              <CircleCheck />
            </el-icon>
          </div>
          <div class="stat-info">
            <span class="stat-number">{{ stats.approved }}</span>
            <span class="stat-label">✅ 已通过</span>
          </div>
        </div>
        <div class="stat-card rejected" :class="{ active: filters.status === 2 }" @click="setStatusFilter(2)">
          <div class="stat-icon">
            <el-icon>
              <CircleClose />
            </el-icon>
          </div>
          <div class="stat-info">
            <span class="stat-number">{{ stats.rejected }}</span>
            <span class="stat-label">❌ 已驳回</span>
          </div>
        </div>
      </div>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-left">
          <el-select v-model="filters.scriptType" placeholder="剧本类型" clearable class="filter-select"
            @change="handleSearch">
            <el-option label="全部类型" :value="undefined" />
            <el-option label="悬疑" value="悬疑" />
            <el-option label="恐怖" value="恐怖" />
            <el-option label="情感" value="情感" />
            <el-option label="欢乐" value="欢乐" />
            <el-option label="硬核" value="硬核" />
          </el-select>

          <el-select v-model="filters.difficulty" placeholder="难度" clearable class="filter-select"
            @change="handleSearch">
            <el-option label="全部难度" :value="undefined" />
            <el-option label="简单" :value="1" />
            <el-option label="中等" :value="2" />
            <el-option label="困难" :value="3" />
          </el-select>
        </div>

        <div class="filter-right">
          <el-input v-model="filters.keyword" placeholder="搜索剧本名称..." prefix-icon="Search" class="search-input"
            clearable @keyup.enter="handleSearch" @clear="handleSearch" />
          <el-button type="primary" @click="handleSearch" class="btn-search">
            <el-icon>
              <Search />
            </el-icon> 搜索
          </el-button>
          <el-button @click="handleReset" class="btn-reset">
            <el-icon>
              <Refresh />
            </el-icon> 重置
          </el-button>
        </div>
      </div>

      <!-- 表格 -->
      <div class="table-wrapper" v-loading="loading">
        <el-table :data="tableData" style="width: 100%" row-key="scriptId">
          <el-table-column label="封面" width="80" align="center">
            <template #default="{ row }">
              <el-avatar :size="50" shape="square" :src="row.coverImage || ''" class="cover-avatar">
                📜
              </el-avatar>
            </template>
          </el-table-column>

          <el-table-column prop="scriptName" label="剧本名称" min-width="160">
            <template #default="{ row }">
              <span class="script-name">{{ row.scriptName }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="author" label="作者" width="120">
            <template #default="{ row }">
              <span class="author-name">{{ row.author || '未知' }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="scriptType" label="类型" width="100">
            <template #default="{ row }">
              <el-tag size="small" type="warning" effect="plain">{{ row.scriptType }}</el-tag>
            </template>
          </el-table-column>

          <el-table-column prop="playerCount" label="人数" width="70" align="center" />

          <el-table-column prop="difficulty" label="难度" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="getDifficultyType(row.difficulty)" size="small" effect="plain">
                {{ getDifficultyLabel(row.difficulty) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column prop="status" label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getStatusType(row.status)" size="small" effect="plain">
                {{ getStatusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column prop="createTime" label="提交时间" width="180">
            <template #default="{ row }">
              <span class="time-text">{{ formatTime(row.createTime) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="300" fixed="right" align="center">
            <template #default="{ row }">
              <el-button size="small" type="primary" plain @click="goDetail(row.scriptId)" class="btn-detail">
                <el-icon>
                  <View />
                </el-icon> 详情
              </el-button>

              <template v-if="row.status === 0">
                <el-button size="small" type="success" @click="handleApprove(row)" class="btn-approve">
                  <el-icon><Select /></el-icon> 通过
                </el-button>
                <el-button size="small" type="danger" plain @click="handleReject(row)" class="btn-reject">
                  <el-icon>
                    <Close />
                  </el-icon> 驳回
                </el-button>
              </template>

              <el-button v-else-if="row.status === 1" size="small" type="danger" plain @click="handleReject(row)"
                class="btn-offline">
                <el-icon>
                  <Bottom />
                </el-icon> 下架
              </el-button>

              <el-button v-else-if="row.status === 2" size="small" type="success" plain @click="handleApprove(row)"
                class="btn-reapprove">
                <el-icon>
                  <RefreshRight />
                </el-icon> 重新通过
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 -->
        <div class="pagination-wrapper">
          <el-pagination v-model:current-page="pagination.pageNum" v-model:page-size="pagination.pageSize"
            :page-sizes="[10, 20, 50, 100]" :total="pagination.total" layout="total, sizes, prev, pager, next, jumper"
            background @size-change="loadData" @current-change="loadData" />
        </div>
      </div>
    </main>

    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DocumentChecked,
  List,
  Clock,
  CircleCheck,
  CircleClose,
  Search,
  Refresh,
  View,
  Select,
  Close,
  Bottom,
  RefreshRight
} from '@element-plus/icons-vue'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import {
  getAdminScriptList,
  approveScript,
  rejectScript,
  type AdminScriptQueryParams,
  type ScriptInfoForAdmin
} from '@/api/admin'
import wsService from '@/services/websocket'

const router = useRouter()
const loading = ref(false)

const filters = reactive<AdminScriptQueryParams>({
  status: 0,
  keyword: '',
  scriptType: undefined,
  difficulty: undefined,
  pageNum: 1,
  pageSize: 20
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 20,
  total: 0
})

const tableData = ref<ScriptInfoForAdmin[]>([])

const stats = reactive({
  total: 0,
  pending: 0,
  approved: 0,
  rejected: 0
})

// ============================================================
// 辅助函数
// ============================================================
const getStatusLabel = (status: number): string => {
  const map: Record<number, string> = { 0: '待审核', 1: '已通过', 2: '已驳回' }
  return map[status] || '未知'
}

const getStatusType = (status: number): 'warning' | 'success' | 'danger' | 'info' => {
  const map: Record<number, any> = { 0: 'warning', 1: 'success', 2: 'danger' }
  return map[status] || 'info'
}

const getDifficultyLabel = (diff: number): string => {
  const map: Record<number, string> = { 1: '简单', 2: '中等', 3: '困难' }
  return map[diff] || '未知'
}

const getDifficultyType = (diff: number): 'success' | 'warning' | 'danger' | 'info' => {
  const map: Record<number, any> = { 1: 'success', 2: 'warning', 3: 'danger' }
  return map[diff] || 'info'
}

const formatTime = (time: string): string => {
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
// 数据加载
// ============================================================
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      ...filters,
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize
    }
    const res = await getAdminScriptList(params)
    const data = (res as any).data || res
    tableData.value = data.records || []
    pagination.total = data.total || 0

    const all = await getAdminScriptList({ ...filters, status: undefined, pageNum: 1, pageSize: 1000 })
    const allData = (all as any).data || all
    const allRecords = allData.records || []
    stats.total = allRecords.length
    stats.pending = allRecords.filter((s: any) => s.status === 0).length
    stats.approved = allRecords.filter((s: any) => s.status === 1).length
    stats.rejected = allRecords.filter((s: any) => s.status === 2).length
  } catch (error) {
    console.error('加载审核列表失败', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// ============================================================
// 操作
// ============================================================
const setStatusFilter = (status: 0 | 1 | 2 | undefined) => {
  filters.status = status
  pagination.pageNum = 1
  loadData()
}

const handleSearch = () => {
  pagination.pageNum = 1
  loadData()
}

const handleReset = () => {
  filters.keyword = ''
  filters.scriptType = undefined
  filters.difficulty = undefined
  filters.status = 0
  pagination.pageNum = 1
  loadData()
}

const goDetail = (scriptId: number) => {
  router.push(`/admin/script/${scriptId}/detail`)
}

const handleApprove = async (row: ScriptInfoForAdmin) => {
  try {
    await ElMessageBox.confirm(
      `确定要通过「${row.scriptName}」的审核吗？`,
      '审核通过',
      { confirmButtonText: '确认通过', cancelButtonText: '取消', type: 'info' }
    )
    await approveScript(row.scriptId)
    ElMessage.success(`「${row.scriptName}」审核已通过`)
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('审核通过失败', error)
      ElMessage.error('操作失败')
    }
  }
}

const handleReject = async (row: ScriptInfoForAdmin) => {
  try {
    await ElMessageBox.confirm(
      `确定要驳回「${row.scriptName}」吗？`,
      '审核驳回',
      { confirmButtonText: '确认驳回', cancelButtonText: '取消', type: 'warning' }
    )
    await rejectScript(row.scriptId)
    ElMessage.success(`「${row.scriptName}」已驳回`)
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('审核驳回失败', error)
      ElMessage.error('操作失败')
    }
  }
}

// 处理审核状态更新
const handleAuditUpdate = (data: any) => {
  console.log('[审核推送] 收到更新:', data)
  const { scriptId, scriptName, oldStatus, newStatus } = data

  // 1. 更新统计（无论是否在当前页都要更新）
  if (oldStatus === 0) stats.pending--
  else if (oldStatus === 1) stats.approved--
  else if (oldStatus === 2) stats.rejected--

  if (newStatus === 0) stats.pending++
  else if (newStatus === 1) stats.approved++
  else if (newStatus === 2) stats.rejected++

  // 2. 检查该剧本是否在当前页
  const index = tableData.value.findIndex(item => item.scriptId === scriptId)
  if (index !== -1) {
    // 在当前页 → 直接更新状态
    tableData.value[index].status = newStatus
    ElMessage.success(`「${scriptName}」状态已更新为：${getStatusLabel(newStatus)}`)
  } else {
    // 不在当前页 → 重新加载当前页
    ElMessage.info(`「${scriptName}」状态已变更，刷新列表`)
    loadData()
  }
}

// ✅ 连接管理员 WebSocket
const initAdminWS = () => {
  const userId = Number(localStorage.getItem('userId') || '0')
  if (!userId) return
  wsService.connect(userId, 'admin')
  wsService.on('audit_update', handleAuditUpdate)
}

// ✅ 清理
const destroyAdminWS = () => {
  wsService.off('audit_update', handleAuditUpdate)
}

onMounted(() => {
  loadData()
  initAdminWS()
})

onUnmounted(() => {
  destroyAdminWS()
})
</script>

<style scoped lang="scss">
.admin-audit {
  min-height: 100vh;
  background: #0d0d0f;
  padding-bottom: 80px;
}

.main-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 80px 24px 20px;
}

/* ============================================================
   页面头部
   ============================================================ */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
  padding: 20px 28px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 16px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 16px;

    .header-icon {
      width: 48px;
      height: 48px;
      border-radius: 12px;
      background: rgba(184, 155, 107, 0.12);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 24px;
      color: #b89b6b;
    }

    h1 {
      font-size: 24px;
      font-weight: 600;
      color: #eaeaea;
      margin: 0;
    }

    .header-sub {
      font-size: 14px;
      color: #666;
      margin: 2px 0 0;
    }
  }

  .header-right {
    .el-tag {
      font-size: 15px;
      padding: 8px 20px;
      border-color: rgba(230, 162, 60, 0.3);
      color: #e6a23c;
      background: rgba(230, 162, 60, 0.06);
    }
  }
}

/* ============================================================
   统计卡片
   ============================================================ */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;

  .stat-card {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 18px 24px;
    background: rgba(255, 255, 255, 0.02);
    border: 2px solid rgba(255, 255, 255, 0.04);
    border-radius: 14px;
    cursor: pointer;
    transition: all 0.3s ease;

    &:hover {
      background: rgba(255, 255, 255, 0.04);
      transform: translateY(-2px);
    }

    &.active {
      border-color: #b89b6b;
      background: rgba(184, 155, 107, 0.06);
      box-shadow: 0 4px 20px rgba(184, 155, 107, 0.06);
    }

    &.pending.active {
      border-color: #e6a23c;
      background: rgba(230, 162, 60, 0.06);
    }

    &.approved.active {
      border-color: #67c23a;
      background: rgba(103, 194, 58, 0.06);
    }

    &.rejected.active {
      border-color: #f56c6c;
      background: rgba(245, 108, 108, 0.06);
    }

    .stat-icon {
      width: 44px;
      height: 44px;
      border-radius: 10px;
      background: rgba(255, 255, 255, 0.04);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 20px;
      color: #888;
      flex-shrink: 0;

      &.all {
        color: #b89b6b;
        background: rgba(184, 155, 107, 0.08);
      }
    }

    .stat-info {
      flex: 1;

      .stat-number {
        display: block;
        font-size: 26px;
        font-weight: 600;
        color: #eaeaea;
        line-height: 1.2;
      }

      .stat-label {
        font-size: 13px;
        color: #666;
      }
    }
  }
}

/* ============================================================
   筛选栏
   ============================================================ */
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  padding: 16px 20px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;
  margin-bottom: 20px;

  .filter-left {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;

    .filter-select {
      width: 140px;

      :deep(.el-input__wrapper) {
        background: rgba(255, 255, 255, 0.04) !important;
        border: 1px solid rgba(255, 255, 255, 0.06) !important;
        border-radius: 8px !important;
        box-shadow: none !important;
        height: 36px;

        .el-input__inner {
          color: #eaeaea !important;
          font-size: 13px;
        }
      }
    }
  }

  .filter-right {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;

    .search-input {
      width: 220px;

      :deep(.el-input__wrapper) {
        background: rgba(255, 255, 255, 0.04) !important;
        border: 1px solid rgba(255, 255, 255, 0.06) !important;
        border-radius: 8px !important;
        box-shadow: none !important;
        height: 36px;

        .el-input__inner {
          color: #eaeaea !important;
          font-size: 13px;

          &::placeholder {
            color: #555 !important;
          }
        }
      }
    }

    .btn-search {
      background: #b89b6b;
      border: none;
      color: #0d0d0f;
      font-weight: 500;
      border-radius: 8px;
      padding: 0 20px;
      height: 36px;

      &:hover {
        background: #c9ae7e;
      }

      .el-icon {
        font-size: 16px;
      }
    }

    .btn-reset {
      border: 1px solid rgba(255, 255, 255, 0.06);
      color: #888;
      border-radius: 8px;
      height: 36px;

      &:hover {
        border-color: rgba(255, 255, 255, 0.12);
        color: #eaeaea;
      }
    }
  }
}

/* ============================================================
   表格
   ============================================================ */
.table-wrapper {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  padding: 16px 16px 0;
  overflow: hidden;

  :deep(.el-table) {
    background: transparent !important;
    border: none !important;

    /* ✅ 修复：表格行背景透明 */
    .el-table__body-wrapper {
      background: transparent !important;
    }

    .el-table__header-wrapper {
      background: transparent !important;
    }

    /* ✅ 修复：所有行背景透明 */
    tr {
      background: transparent !important;

      &:hover>td.el-table__cell {
        background: rgba(255, 255, 255, 0.03) !important;
      }
    }

    th.el-table__cell {
      background: rgba(255, 255, 255, 0.03) !important;
      color: #888 !important;
      font-weight: 500 !important;
      border-bottom: 1px solid rgba(255, 255, 255, 0.04) !important;
      padding: 12px 0 !important;

      .cell {
        font-size: 13px;
        color: #888 !important;
      }
    }

    td.el-table__cell {
      background: transparent !important;
      border-bottom: 1px solid rgba(255, 255, 255, 0.02) !important;
      padding: 12px 0 !important;

      .cell {
        color: #ccc;
      }
    }

    /* ✅ 修复：空状态样式 */
    .el-table__empty-block {
      background: transparent !important;

      .el-table__empty-text {
        color: #555 !important;
      }
    }

    /* ✅ 修复：斑马纹（如果启用） */
    .el-table__row--striped {
      background: rgba(255, 255, 255, 0.01) !important;
    }

    .script-name {
      color: #eaeaea;
      font-weight: 500;
      font-size: 14px;
    }

    .author-name {
      color: #888;
      font-size: 13px;
    }

    .time-text {
      color: #666;
      font-size: 12px;
    }

    .cover-avatar {
      border-radius: 8px !important;
      background: rgba(255, 255, 255, 0.04) !important;
    }

    /* 按钮样式 */
    .btn-detail {
      border-color: rgba(184, 155, 107, 0.3);
      color: #b89b6b;
      padding: 4px 12px;

      &:hover {
        background: rgba(184, 155, 107, 0.08);
        border-color: rgba(184, 155, 107, 0.5);
      }
    }

    .btn-approve {
      background: #67c23a;
      border: none;
      color: #fff;
      padding: 4px 12px;

      &:hover {
        background: #5daf34;
      }
    }

    .btn-reject {
      border-color: rgba(245, 108, 108, 0.3);
      color: #f56c6c;
      padding: 4px 12px;

      &:hover {
        background: rgba(245, 108, 108, 0.08);
        border-color: rgba(245, 108, 108, 0.5);
      }
    }

    .btn-offline {
      border-color: rgba(245, 108, 108, 0.3);
      color: #f56c6c;
      padding: 4px 12px;

      &:hover {
        background: rgba(245, 108, 108, 0.08);
        border-color: rgba(245, 108, 108, 0.5);
      }
    }

    .btn-reapprove {
      border-color: rgba(103, 194, 58, 0.3);
      color: #67c23a;
      padding: 4px 12px;

      &:hover {
        background: rgba(103, 194, 58, 0.08);
        border-color: rgba(103, 194, 58, 0.5);
      }
    }
  }

  .pagination-wrapper {
    display: flex;
    justify-content: flex-end;
    padding: 16px 0 20px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);
    margin-top: 8px;

    :deep(.el-pagination) {
      .el-pagination__total {
        color: #666;
      }

      .btn-prev,
      .btn-next {
        background: rgba(255, 255, 255, 0.04) !important;
        border-radius: 8px !important;
        border: 1px solid rgba(255, 255, 255, 0.04) !important;
        color: #888 !important;

        &:hover {
          background: rgba(255, 255, 255, 0.08) !important;
        }
      }

      .el-pager li {
        background: rgba(255, 255, 255, 0.04) !important;
        border-radius: 8px !important;
        color: #888 !important;
        border: 1px solid rgba(255, 255, 255, 0.04) !important;
        margin: 0 2px !important;

        &:hover {
          background: rgba(255, 255, 255, 0.08) !important;
        }

        &.is-active {
          background: #b89b6b !important;
          color: #0d0d0f !important;
          border-color: #b89b6b !important;
        }
      }

      .el-pagination__jump {
        color: #666;
      }

      .el-input__wrapper {
        background: rgba(255, 255, 255, 0.04) !important;
        border: 1px solid rgba(255, 255, 255, 0.04) !important;
        border-radius: 8px !important;
        box-shadow: none !important;
        height: 32px;

        .el-input__inner {
          color: #eaeaea !important;
        }
      }

      .el-select .el-input__wrapper {
        height: 32px;
      }
    }
  }
}

/* ============================================================
   响应式
   ============================================================ */
@media (max-width: 1024px) {
  .stat-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;

    .header-left .header-icon {
      width: 40px;
      height: 40px;
      font-size: 20px;
    }

    .header-left h1 {
      font-size: 20px;
    }
  }

  .stat-cards {
    grid-template-columns: 1fr 1fr;

    .stat-card {
      padding: 14px 16px;

      .stat-number {
        font-size: 20px;
      }
    }
  }

  .filter-bar {
    flex-direction: column;
    align-items: stretch;

    .filter-left {
      flex-wrap: wrap;
    }

    .filter-left .filter-select {
      width: 100%;
    }

    .filter-right {
      flex-wrap: wrap;
    }

    .filter-right .search-input {
      width: 100%;
    }

    .filter-right .btn-search,
    .filter-right .btn-reset {
      flex: 1;
    }
  }

  .table-wrapper {
    padding: 12px 8px 0;
    overflow-x: auto;
  }
}

@media (max-width: 480px) {
  .stat-cards {
    grid-template-columns: 1fr 1fr;
    gap: 10px;

    .stat-card {
      padding: 12px 14px;

      .stat-icon {
        width: 36px;
        height: 36px;
        font-size: 16px;
      }

      .stat-number {
        font-size: 18px;
      }

      .stat-label {
        font-size: 11px;
      }
    }
  }

  .page-header {
    padding: 16px 20px;

    .header-left h1 {
      font-size: 18px;
    }
  }
}
</style>