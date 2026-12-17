<template>
  <div class="market">
    <NavBar />

    <main class="main-content">
      <div class="page-header">
        <h1>剧本商城</h1>
        <p>挑选你的下一个冒险</p>
      </div>

      <!-- 筛选区 -->
      <div class="filter-section">
        <div class="filter-row">
          <span class="filter-label">剧本类型</span>
          <div class="filter-options">
            <el-button v-for="item in filterOptions.types" :key="item.key"
              :type="filters.scriptType === item.key ? 'primary' : 'plain'" size="small" class="filter-btn"
              @click="filters.scriptType = item.key">
              {{ item.label }}
            </el-button>
          </div>
        </div>

        <div class="filter-row">
          <span class="filter-label">难度</span>
          <div class="filter-options">
            <el-button v-for="item in filterOptions.difficulties" :key="item.key"
              :type="filters.difficulty === item.key ? 'primary' : 'plain'" size="small" class="filter-btn"
              @click="filters.difficulty = item.key">
              {{ item.label }}
            </el-button>
          </div>
        </div>

        <div class="filter-row">
          <span class="filter-label">玩家人数</span>
          <div class="filter-options">
            <el-button v-for="item in filterOptions.playerCounts" :key="item.key"
              :type="filters.playerCount === item.key ? 'primary' : 'plain'" size="small" class="filter-btn"
              @click="filters.playerCount = item.key">
              {{ item.label }}
            </el-button>
          </div>
        </div>

        <div class="filter-row">
          <span class="filter-label">剧本来源</span>
          <div class="filter-options">
            <el-button v-for="item in filterOptions.sources" :key="item.key"
              :type="filters.source === item.key ? 'primary' : 'plain'" size="small" class="filter-btn"
              @click="filters.source = item.key">
              <el-icon v-if="item.icon">
                <component :is="item.icon" />
              </el-icon>
              {{ item.label }}
            </el-button>
          </div>
        </div>

        <div class="filter-actions">
          <span class="filter-result">已筛选 {{ activeFilterCount }} 个条件</span>
          <el-button size="small" text @click="resetFilters" class="reset-btn">
            重置筛选
          </el-button>
        </div>
      </div>

      <!-- 工具栏 -->
      <div class="toolbar">
        <div class="toolbar-left">
          <span class="result-count">共 {{ filteredScripts.length }} 个剧本</span>
        </div>
        <div class="toolbar-right">
          <el-select v-model="sortType" placeholder="排序" size="small" class="sort-select">
            <el-option label="最新上架" value="newest" />
            <el-option label="评分最高" value="rating" />
            <el-option label="价格最低" value="price-asc" />
            <el-option label="价格最高" value="price-desc" />
            <el-option label="时长最短" value="duration-asc" />
            <el-option label="时长最长" value="duration-desc" />
          </el-select>

        </div>
      </div>

      <!-- 剧本列表 -->
      <div v-if="loading" class="loading-state">
        <el-skeleton :rows="6" animated />
      </div>

      <div v-else-if="filteredScripts.length > 0" class="script-grid">
        <div v-for="script in paginatedScripts" :key="script.script_id" class="script-card"
          @click="goDetail(script.script_id)">
          <!-- ======== 上部：左图 + 右信息 ======== -->
          <div class="card-top">
            <!-- 左上：封面图（完整显示，同比缩小） -->
            <div class="card-cover">
              <div class="cover-image"
                :style="{ backgroundImage: script.cover_image ? 'url(' + script.cover_image + ')' : 'none' }">
                <!-- {{ type.trim() }} -->
                <el-tag size="small" type="info" effect="plain">
                  {{ getDifficultyLabel(script.difficulty) }}
                </el-tag>
                <el-tag size="small" type="info" effect="plain">
                  {{ script.player_count }}人
                </el-tag>
                <el-tag size="small" type="info" effect="plain">
                  {{ script.duration }}h
                </el-tag>
                <span v-if="!script.cover_image" class="cover-placeholder">📜</span>
              </div>
              <span v-if="Number(script.price) === 0" class="badge free">免费</span>
              <span v-else class="badge paid">{{ script.price }}积分</span>
              <span v-if="script.is_ai_generated === 1" class="badge official">官方</span>
              <span v-else class="badge community">社区</span>
            </div>

            <!-- 右上：标题 + 标签 -->
            <div class="card-info">
              <h3>{{ script.script_name }}</h3>
              <div class="card-tags">
                <el-tag v-for="type in (script.script_type || '').split(/[,，]\s*/).filter((t: string) => t.trim())"
                  :key="type" size="small" type="warning" effect="plain">
                  {{ type.trim() }}
                </el-tag>
                <el-tag size="small" type="info" effect="plain">
                  {{ getDifficultyLabel(script.difficulty) }}
                </el-tag>
                <el-tag size="small" type="info" effect="plain">
                  {{ script.player_count }}人
                </el-tag>
                <el-tag size="small" type="info" effect="plain">
                  {{ script.duration }}H
                </el-tag>
              </div>
            </div>
          </div>

          <!-- ======== 下部：简介 + 底部栏 ======== -->
          <div class="card-bottom">
            <p class="card-desc">{{ script.description }}</p>
            <div class="card-footer">
              <span class="rating">✦ {{ script.rating }}</span>
              <span class="price-tag">{{ Number(script.price) === 0 ? '免费' : script.price + ' 积分' }}</span>
              <el-button size="small" type="primary" class="buy-btn">
                {{ Number(script.price) === 0 ? '免费获取' : '立即购买' }}
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <div v-else class="empty-state">
        <el-empty description="没有符合条件的剧本">
          <el-button text @click="resetFilters">重置筛选条件</el-button>
        </el-empty>
      </div>

      <div class="load-more" v-if="hasMore">
        <el-button text @click="loadMore" :loading="loadingMore">加载更多</el-button>
      </div>
    </main>
    <!-- 悬浮球：我的已购 -->
    <div class="floating-ball" @click="showPurchasedDrawer = true">
      <el-icon class="ball-icon">
        <Wallet />
      </el-icon>
      <span class="ball-text">已购</span>
    </div>

    <!-- 已购剧本抽屉 -->
    <el-drawer
      v-model="showPurchasedDrawer"
      title="我购买的剧本"
      direction="rtl"
      size="400px"
      class="purchased-drawer"
    >
      <div v-if="purchasedLoading" class="drawer-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      
      <div v-else-if="purchasedScripts.length === 0" class="drawer-empty">
        <el-empty description="暂无购买的剧本" />
      </div>
      
      <div v-else class="purchased-list">
        <div 
          v-for="script in purchasedScripts" 
          :key="script.scriptId" 
          class="purchased-item"
          @click="goDetail(script.scriptId)"
        >
          <div class="purchased-cover">
            <img :src="script.coverImage || ''" alt="" />
          </div>
          <div class="purchased-info">
            <h4>{{ script.scriptName }}</h4>
            <p>{{ script.scriptType }} · {{ script.playerCount }}人 · {{ script.duration }}min</p>
          </div>
          <el-icon class="arrow-icon">
            <ArrowRight />
          </el-icon>
        </div>
      </div>
    </el-drawer>
    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import { getScriptList } from '@/api/script'
import { Wallet, Loading, ArrowRight } from '@element-plus/icons-vue'
import { getPurchasedScriptIds, getScriptDetail } from '@/api/script'

const router = useRouter()
const route = useRoute()
const searchKeyword = ref('')
// 已购剧本抽屉
const showPurchasedDrawer = ref(false)
const purchasedLoading = ref(false)
const purchasedScripts = ref<any[]>([])

// ============================================================
// 筛选选项
// ============================================================
const filterOptions = {
  types: [
    { key: 'all', label: '全部' },
    { key: '悬疑', label: '悬疑' },
    { key: '恐怖', label: '恐怖' },
    { key: '情感', label: '情感' },
    { key: '欢乐', label: '欢乐' },
    { key: '硬核', label: '硬核' }
  ],
  difficulties: [
    { key: 'all', label: '全部' },
    { key: '1', label: '简单' },
    { key: '2', label: '中等' },
    { key: '3', label: '困难' }
  ],
  playerCounts: [
    { key: 'all', label: '全部' },
    { key: '2-4', label: '2-4人' },
    { key: '5-6', label: '5-6人' },
    { key: '7-8', label: '7-8人' },
    { key: '9+', label: '9人及以上' }
  ],
  sources: [
    { key: 'all', label: '全部', icon: '' },
    { key: 'official', label: '官方出品', icon: 'Trophy' },
    { key: 'community', label: '社区创作', icon: 'Medal' }
  ]
}

// ============================================================
// 状态
// ============================================================
const loading = ref(true)
const loadingMore = ref(false)
const sortType = ref<string>('newest')

const filters = reactive({
  scriptType: 'all',
  difficulty: 'all',
  playerCount: 'all',
  source: 'all'
})

const allScripts = ref<any[]>([])
const pageSize = 8
const currentPage = ref(1)

// ============================================================
// 辅助函数
// ============================================================
const getDifficultyLabel = (diff: number): string => {
  const map: Record<number, string> = {
    1: '简单',
    2: '中等',
    3: '困难'
  }
  return map[diff] || '未知'
}

// ============================================================
// 加载数据
// ============================================================
const loadData = async () => {
  loading.value = true
  try {
    const res = await getScriptList()
    const pageData = res.data as any
    const list = pageData?.records || []

    allScripts.value = list.map((item: any) => ({
      script_id: item.scriptId,
      script_name: item.scriptName,
      script_type: item.scriptType || '',      // 关键：映射类型字段
      cover_image: item.coverImage,
      difficulty: item.difficulty,
      player_count: item.playerCount,
      male_count: item.maleCount || 0,
      female_count: item.femaleCount || 0,
      duration: item.duration || 120,
      description: item.description || '',
      background_story: item.backgroundStory || '',
      price: item.price || '0.00',
      author: item.author || '',
      is_ai_generated: item.isAiGenerated ?? 0,
      status: item.status ?? 1,
      play_count: item.playCount || 0,
      rating: item.rating || 0,
      isNew: false
    }))

    // 调试日志
    console.log('✅ 加载成功，共', allScripts.value.length, '个剧本')
    if (allScripts.value.length > 0) {
      console.log('✅ 第一条数据：', allScripts.value[0])
      console.log('✅ script_type 字段值：', allScripts.value[0].script_type)
    }

  } catch (error) {
    console.error('加载剧本列表失败', error)
    ElMessage.error('加载剧本列表失败')
  } finally {
    loading.value = false
  }
}

// ============================================================
// 筛选计算（关键修复）
// ============================================================
const activeFilterCount = computed(() => {
  let count = 0
  if (filters.scriptType !== 'all') count++
  if (filters.difficulty !== 'all') count++
  if (filters.playerCount !== 'all') count++
  if (filters.source !== 'all') count++
  return count
})

const resetFilters = () => {
  filters.scriptType = 'all'
  filters.difficulty = 'all'
  filters.playerCount = 'all'
  filters.source = 'all'
  ElMessage.success('已重置所有筛选条件')
}

const filteredScripts = computed(() => {
  let result = [...allScripts.value]

  // ✅ 搜索过滤
  if (searchKeyword.value.trim()) {
    const keyword = searchKeyword.value.trim().toLowerCase()
    result = result.filter(s =>
      s.script_name?.toLowerCase().includes(keyword) ||
      s.script_type?.toLowerCase().includes(keyword) ||
      s.author?.toLowerCase().includes(keyword) ||
      s.description?.toLowerCase().includes(keyword)
    )
  }

  // 调试日志
  console.log('🔍 筛选前数据量：', result.length)

  // 1. 内容种类（支持中英文逗号分隔的多类型）
  if (filters.scriptType !== 'all') {
    result = result.filter(s => {
      if (!s.script_type) {
        console.log('⚠️ 数据缺少 script_type 字段：', s)
        return false
      }
      const types = s.script_type.split(/[,，]\s*/).map((t: string) => t.trim()).filter((t: string) => t)
      const matched = types.includes(filters.scriptType)
      if (matched) {
        console.log('✅ 匹配成功：', s.script_name, '→', s.script_type, '包含', filters.scriptType)
      }
      return matched
    })
  }

  // 2. 难度
  if (filters.difficulty !== 'all') {
    const diffNum = Number(filters.difficulty)
    result = result.filter(s => s.difficulty === diffNum)
  }

  // 3. 玩家人数（区间）
  if (filters.playerCount !== 'all') {
    switch (filters.playerCount) {
      case '2-4':
        result = result.filter(s => s.player_count >= 2 && s.player_count <= 4)
        break
      case '5-6':
        result = result.filter(s => s.player_count >= 5 && s.player_count <= 6)
        break
      case '7-8':
        result = result.filter(s => s.player_count >= 7 && s.player_count <= 8)
        break
      case '9+':
        result = result.filter(s => s.player_count >= 9)
        break
    }
  }

  // 4. 剧本来源
  if (filters.source === 'official') {
    result = result.filter(s => s.is_ai_generated === 1)
  } else if (filters.source === 'community') {
    result = result.filter(s => s.is_ai_generated === 0)
  }

  // 5. 排序
  switch (sortType.value) {
    case 'newest':
      break
    case 'rating':
      result.sort((a, b) => Number(b.rating) - Number(a.rating))
      break
    case 'price-asc':
      result.sort((a, b) => Number(a.price) - Number(b.price))
      break
    case 'price-desc':
      result.sort((a, b) => Number(b.price) - Number(a.price))
      break
    case 'duration-asc':
      result.sort((a, b) => a.duration - b.duration)
      break
    case 'duration-desc':
      result.sort((a, b) => b.duration - a.duration)
      break
    default:
      break
  }

  console.log('🔍 筛选后数据量：', result.length)
  return result
})

const paginatedScripts = computed(() => {
  return filteredScripts.value.slice(0, currentPage.value * pageSize)
})

const hasMore = computed(() => {
  return paginatedScripts.value.length < filteredScripts.value.length
})

const loadMore = () => {
  loadingMore.value = true
  setTimeout(() => {
    currentPage.value += 1
    loadingMore.value = false
  }, 500)
}

const goDetail = (id: number) => {
  router.push(`/script/${id}`)
  showPurchasedDrawer.value = false
}

// 加载已购买的剧本
const loadPurchasedScripts = async () => {
  purchasedLoading.value = true
  try {
    const res: any = await getPurchasedScriptIds()
    if (res.code === 200) {
      const scriptIds = res.data || []
      const promises = scriptIds.map((id: number) => getScriptDetail(id))
      const results = await Promise.all(promises)
      purchasedScripts.value = results.map((r: any) => r.data?.scriptInfo || r.data)
    }
  } catch (err: any) {
    console.error('加载已购剧本失败:', err)
  } finally {
    purchasedLoading.value = false
  }
}

// 打开抽屉时加载
import { watch } from 'vue'
watch(showPurchasedDrawer, (val) => {
  if (val) {
    loadPurchasedScripts()
  }
})


// ============================================================
// 生命周期
// ============================================================
onMounted(() => {
  // 从 URL 获取搜索关键词
  const keyword = route.query.keyword as string
  if (keyword) {
    searchKeyword.value = keyword
    ElMessage.info(`搜索：${keyword}`)
  }
  loadData()
})

// ✅ 在 onMounted 后面添加这个 watch
watch(
  () => route.query.keyword,
  (newKeyword) => {
    const keyword = (newKeyword as string) || ''
    searchKeyword.value = keyword
    // 如果有关键词就提示，没有就不提示
    if (keyword) {
      ElMessage.info(`搜索：${keyword}`)
    }
    loadData()
  }
)
</script>

<style scoped lang="scss">
.market {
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
  margin-bottom: 28px;

  h1 {
    font-size: 28px;
    font-weight: 600;
    color: #eaeaea;
    margin-bottom: 2px;
  }

  p {
    font-size: 14px;
    color: #666;
  }
}

.filter-section {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 16px;
  padding: 20px 24px;
  margin-bottom: 20px;
}

.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 8px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.03);

  &:last-of-type {
    border-bottom: none;
  }

  .filter-label {
    font-size: 13px;
    font-weight: 500;
    color: #888;
    min-width: 80px;
    padding-top: 4px;
    flex-shrink: 0;
  }

  .filter-options {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;

    .filter-btn {
      border-radius: 20px;
      font-size: 12px;
      padding: 4px 16px;
      border-color: rgba(255, 255, 255, 0.06);
      color: #888;
      background: transparent;
      height: 30px;

      .el-icon {
        font-size: 14px;
        margin-right: 4px;
      }

      &:hover {
        color: #eaeaea;
        border-color: rgba(255, 255, 255, 0.12);
      }

      &.el-button--primary {
        background: rgba(184, 155, 107, 0.12);
        border-color: #b89b6b;
        color: #b89b6b;
      }
    }
  }
}

.filter-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  margin-top: 4px;
  border-top: 1px solid rgba(255, 255, 255, 0.03);

  .filter-result {
    font-size: 13px;
    color: #666;
  }

  .reset-btn {
    color: #888;
    font-size: 13px;

    &:hover {
      color: #b89b6b;
    }
  }
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
  padding: 12px 0;

  .toolbar-left {
    .result-count {
      font-size: 14px;
      color: #666;
    }
  }

  .toolbar-right {
    display: flex;
    align-items: center;
    gap: 12px;

    .sort-select {
      width: 140px;

      :deep(.el-input__wrapper) {
        background: rgba(255, 255, 255, 0.04) !important;
        border: 1px solid rgba(255, 255, 255, 0.06) !important;
        border-radius: 8px !important;
        box-shadow: none !important;
        height: 34px;

        .el-input__inner {
          color: #eaeaea !important;
          font-size: 13px;
        }
      }
    }
  }
}

.loading-state {
  padding: 40px 0;
}

.script-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.script-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;

  &:hover {
    transform: translateY(-3px);
    border-color: rgba(184, 155, 107, 0.15);
    box-shadow: 0 12px 40px rgba(0, 0, 0, 0.3);
  }

  /* ===== 上部：左图 + 右信息 ===== */
  .card-top {
    display: flex;
    min-height: 0;
  }

  .card-cover {
    position: relative;
    width: 120px;
    min-height: 160px;
    flex-shrink: 0;
    background: #1a1a1a;
    border-radius: 10px;
    overflow: hidden;
    display: flex;
    align-items: center;
    justify-content: center;

    .cover-image {
      width: 100%;
      height: 100%;
      position: absolute;
      inset: 0;
      background-size: cover;
      background-position: center;
      background-repeat: no-repeat;
    }

    .cover-placeholder {
      font-size: 32px;
      opacity: 0.25;
    }

    .badge {
      position: absolute;
      font-size: 9px;
      padding: 1px 8px;
      border-radius: 8px;
      background: rgba(0, 0, 0, 0.65);
      backdrop-filter: blur(4px);
      border: 1px solid rgba(255, 255, 255, 0.06);
      z-index: 1;

      &.free {
        top: 6px;
        left: 6px;
        color: #7c7;
        border-color: rgba(100, 200, 100, 0.15);
      }

      &.paid {
        top: 6px;
        left: 6px;
        color: #b89b6b;
        border-color: rgba(184, 155, 107, 0.15);
      }

      &.official {
        top: 6px;
        right: 6px;
        color: #4a9eff;
        border-color: rgba(74, 158, 255, 0.2);
        background: rgba(74, 158, 255, 0.1);
      }

      &.community {
        top: 6px;
        right: 6px;
        color: #a855f7;
        border-color: rgba(168, 85, 247, 0.2);
        background: rgba(168, 85, 247, 0.1);
      }
    }
  }

  .card-info {
    flex: 1;
    padding: 14px 14px 10px;
    display: flex;
    flex-direction: column;
    gap: 8px;
    min-width: 0;

    h3 {
      font-size: 15px;
      color: #eaeaea;
      font-weight: 600;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .card-tags {
      display: flex;
      gap: 4px;
      flex-wrap: wrap;

      .el-tag {
        font-size: 10px;
        padding: 0 8px;
        height: 20px;
        line-height: 20px;
        border-color: rgba(255, 255, 255, 0.04);
        color: #888;
        background: rgba(255, 255, 255, 0.02);
      }
    }
  }

  /* ===== 下部：简介 + 底部栏 ===== */
  .card-bottom {
    padding: 0 14px 14px;
    display: flex;
    flex-direction: column;
    gap: 10px;

    .card-desc {
      font-size: 13px;
      color: #666;
      line-height: 1.6;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
      text-overflow: ellipsis;
      margin: 0;
    }

    .card-footer {
      display: flex;
      align-items: center;
      gap: 8px;

      .rating {
        font-size: 13px;
        color: #b89b6b;
        font-weight: 500;
      }

      .price-tag {
        font-size: 13px;
        font-weight: 500;
        color: #b89b6b;
        margin-left: auto;
      }

      .buy-btn {
        background: #b89b6b;
        border: none;
        color: #0d0d0f;
        font-weight: 500;
        border-radius: 6px;
        padding: 4px 12px;
        font-size: 12px;

        &:hover {
          background: #c9ae7e;
        }
      }
    }
  }
}

.empty-state {
  padding: 60px 0;
}

.load-more {
  text-align: center;
  padding: 32px 0;

  .el-button {
    color: #666;
    font-size: 14px;

    &:hover {
      color: #b89b6b;
    }
  }
}

@media (max-width: 1000px) {
  .script-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
  }
}

@media (max-width: 768px) {
  .filter-row {
    flex-direction: column;
    gap: 8px;
    padding: 10px 0;

    .filter-label {
      min-width: auto;
      font-size: 12px;
    }
  }

  .toolbar {
    flex-direction: column;
    align-items: stretch;

    .toolbar-right {
      flex-wrap: wrap;
      justify-content: space-between;
    }
  }
}

@media (max-width: 640px) {
  .script-grid {
    grid-template-columns: 1fr;
    gap: 14px;
  }

  .script-card {
    .card-cover {
      width: 100px;
      min-height: 133px;
    }

    .card-info {
      padding: 12px 12px 8px;

      h3 {
        font-size: 14px;
      }
    }

    .card-bottom {
      padding: 0 12px 12px;
    }
  }
}

/* ============================================================
   悬浮球
   ============================================================ */
.floating-ball {
  position: fixed;
  right: 24px;
  bottom: 100px;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: linear-gradient(135deg, #c9ae7e 0%, #b89b6b 50%, #9a7f50 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 
    0 4px 16px rgba(184, 155, 107, 0.3),
    0 0 0 3px rgba(184, 155, 107, 0.1),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
  z-index: 999;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  animation: floatBall 3s ease-in-out infinite;

  &:hover {
    transform: translateY(-4px) scale(1.05);
    box-shadow: 
      0 8px 24px rgba(184, 155, 107, 0.4),
      0 0 0 4px rgba(184, 155, 107, 0.15),
      inset 0 1px 0 rgba(255, 255, 255, 0.3);
  }

  &:active {
    transform: translateY(-2px) scale(0.98);
  }

  .ball-icon {
    font-size: 18px;
    color: #1a1a1c;
    filter: drop-shadow(0 1px 1px rgba(255, 255, 255, 0.3));
  }

  .ball-text {
    font-size: 10px;
    color: #1a1a1c;
    font-weight: 600;
    margin-top: 1px;
    letter-spacing: 0.5px;
  }
}

@keyframes floatBall {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-6px);
  }
}

/* ============================================================
   已购抽屉
   ============================================================ */
.purchased-drawer {
  :deep(.el-drawer) {
    background: linear-gradient(180deg, #1a1a1c 0%, #151517 100%);
    border-left: 1px solid rgba(255, 255, 255, 0.06);
  }

  :deep(.el-drawer__header) {
    color: #eaeaea;
    border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    padding: 20px 24px;
    margin-bottom: 0;

    .el-drawer__title {
      font-size: 18px;
      font-weight: 600;
      letter-spacing: 1px;
    }

    .el-drawer__close-btn {
      color: #888;
      
      &:hover {
        color: #b89b6b;
      }
    }
  }

  :deep(.el-drawer__body) {
    padding: 16px 20px;
  }
}

.drawer-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 80px 0;
  color: #888;
  font-size: 14px;

  .el-icon {
    font-size: 22px;
    color: #b89b6b;
  }
}

.drawer-empty {
  padding: 80px 0;

  :deep(.el-empty__description) {
    color: #666;
    font-size: 14px;
  }

  :deep(.el-empty__image) {
    opacity: 0.5;
  }
}

.purchased-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.purchased-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    left: 0;
    top: 0;
    bottom: 0;
    width: 3px;
    background: linear-gradient(180deg, #b89b6b 0%, #9a7f50 100%);
    transform: scaleY(0);
    transition: transform 0.3s ease;
  }

  &:hover {
    background: rgba(184, 155, 107, 0.06);
    border-color: rgba(184, 155, 107, 0.2);
    transform: translateX(4px);

    &::before {
      transform: scaleY(1);
    }

    .arrow-icon {
      color: #b89b6b;
      transform: translateX(4px);
    }
  }

  .purchased-cover {
    width: 64px;
    height: 84px;
    border-radius: 8px;
    overflow: hidden;
    flex-shrink: 0;
    background: linear-gradient(135deg, #2a2a2c 0%, #1f1f21 100%);
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
    display: flex;
    align-items: center;
    justify-content: center;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    &::after {
      content: '📜';
      position: absolute;
      font-size: 24px;
      opacity: 0.3;
    }
  }

  .purchased-info {
    flex: 1;
    min-width: 0;

    h4 {
      font-size: 15px;
      color: #eaeaea;
      margin: 0 0 8px 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      font-weight: 500;
    }

    p {
      font-size: 12px;
      color: #888;
      margin: 0;
      display: flex;
      align-items: center;
      gap: 8px;

      span {
        display: inline-flex;
        align-items: center;
      }
    }
  }

  .arrow-icon {
    color: #555;
    font-size: 16px;
    flex-shrink: 0;
    transition: all 0.3s ease;
  }
}
</style>