<template>
  <div class="home">
    <NavBar />

    <main class="main-content">
      <!-- ========== Hero 区域 ========== -->
      <ThreeHero />

      <!-- ========== 轮播 ========== -->
      <section class="carousel-section" v-loading="loading">
        <el-carousel :interval="4500" height="300px" indicator-position="outside" arrow="always" class="hero-carousel">
          <el-carousel-item v-for="item in carouselItems" :key="item.id">
            <div class="carousel-slide" :style="{ background: item.bg }">
              <div class="carousel-content">
                <span class="carousel-tag">{{ item.tag }}</span>
                <h2>{{ item.title }}</h2>
                <p>{{ item.desc }}</p>
                <el-button type="primary" size="small" @click="goDetail(item.scriptId)">
                  立即体验
                </el-button>
              </div>
              <div class="carousel-badge">
                <span>{{ item.badge }}</span>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
      </section>

      <!-- ========== 分类 ========== -->
      <section class="category-section">
        <div class="section-header">
          <h2>探索分类</h2>
          <router-link to="/market" class="more-link">查看全部 →</router-link>
        </div>
        <div class="category-grid">
          <div v-for="cat in categories" :key="cat.key" class="category-item" @click="activeCategory = cat.key">
            <div class="category-icon" :style="{ background: cat.color }">
              <el-icon>
                <component :is="cat.icon" />
              </el-icon>
            </div>
            <span>{{ cat.label }}</span>
          </div>
        </div>
      </section>

      <!-- ========== 热门推荐 ========== -->
      <section class="recommend-section">
        <div class="section-header">
          <h2>🔥 热门推荐</h2>
          <router-link to="/market" class="more-link">查看全部 →</router-link>
        </div>
        <div class="recommend-grid">
          <div v-for="script in recommendScripts" :key="script.script_id" class="recommend-card"
            @click="goDetail(script.script_id)">
            <div class="card-image"
              :style="{ background: script.coverBg || 'linear-gradient(135deg, #1a1a1a, #3a3a3a)' }">
              <span v-if="Number(script.price) === 0" class="badge free">免费</span>
              <span v-else class="badge paid">{{ script.price }} 积分</span>
            </div>
            <div class="card-info">
              <h4>{{ script.script_name }}</h4>
              <div class="card-meta">
                <span class="rating">✦ {{ script.rating }}</span>
                <span class="category">{{ script.script_type }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- ========== 热门榜单 ========== -->
      <section class="rank-section">
        <div class="section-header">
          <h2>🏆 热门榜单</h2>
        </div>
        <div class="rank-wrapper">
          <div class="rank-list">
            <div v-for="(item, index) in rankList" :key="item.script_id" class="rank-item"
              :class="{ active: selectedRank === item.script_id }" @click="selectedRank = item.script_id">
              <span class="rank-number" :class="getRankClass(index)">
                {{ index + 1 }}
              </span>
              <span class="rank-title">{{ item.script_name }}</span>
              <span class="rank-rating">✦ {{ item.rating }}</span>
            </div>
          </div>
          <div class="rank-detail" v-if="currentRank">
            <div class="rank-cover"
              :style="{ background: currentRank.coverBg || 'linear-gradient(135deg, #1a1a1a, #3a3a3a)' }"></div>
            <h3>{{ currentRank.script_name }}</h3>
            <p>{{ currentRank.description }}</p>
            <el-button type="primary" size="small" @click="goDetail(currentRank.script_id)">
              立即体验
            </el-button>
          </div>
        </div>
      </section>
    </main>

    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import ThreeHero from '@/components/ThreeHero.vue'
import { Search, View, Guide, Flag, Moon, Sunny } from '@element-plus/icons-vue'
import { getScriptList } from '@/api/script'

const router = useRouter()
const loading = ref(false)

// ============================================================
// 分类
// ============================================================
const categories = [
  { key: 'all', label: '全部', icon: Search, color: 'rgba(255,255,255,0.04)' },
  { key: '悬疑', label: '悬疑', icon: View, color: 'rgba(156,39,176,0.12)' },
  { key: '古风', label: '古风', icon: Guide, color: 'rgba(184,155,107,0.12)' },
  { key: '科幻', label: '科幻', icon: Flag, color: 'rgba(33,150,243,0.12)' },
  { key: '恐怖', label: '恐怖', icon: Moon, color: 'rgba(229,9,20,0.1)' },
  { key: '治愈', label: '治愈', icon: Sunny, color: 'rgba(76,175,80,0.12)' }
]

const activeCategory = ref('all')

// ============================================================
// 数据
// ============================================================
const carouselItems = ref<any[]>([])
const recommendScripts = ref<any[]>([])
const rankList = ref<any[]>([])

const selectedRank = ref<number>(0)

const currentRank = computed(() => {
  return rankList.value.find(r => r.script_id === selectedRank.value)
})

const getRankClass = (index: number) => {
  if (index === 0) return 'gold'
  if (index === 1) return 'silver'
  if (index === 2) return 'bronze'
  return ''
}

// ============================================================
// 加载数据
// ============================================================
const loadHomeData = async () => {
  loading.value = true

  try {
    const res = await getScriptList()
    const pageData = res.data || res
    const data = (pageData as any).data?.records || (pageData as any).records || []

    if (!Array.isArray(data) || data.length === 0) {
      return
    }

    // 按评分排序
    const sorted = [...data].sort((a, b) => Number(b.rating) - Number(a.rating))

    // 1. 轮播：取前3个
    carouselItems.value = sorted.slice(0, 3).map((item: any, index: number) => ({
      id: item.scriptId,
      title: item.scriptName,
      desc: item.description || 'AI 驱动的无限流剧本杀体验',
      tag: index === 0 ? '🏆 人气榜首' : index === 1 ? '🔥 限时免费' : '💀 口碑神作',
      badge: index === 0 ? '限时特惠' : index === 1 ? '新品上线' : '经典必玩',
      scriptId: item.scriptId,
      bg: getCoverBg(item.coverImage)
    }))

    // 2. 热门推荐：按评分取前4个
    recommendScripts.value = sorted.slice(0, 4).map((item: any) => ({
      script_id: item.scriptId,
      script_name: item.scriptName,
      cover_image: item.coverImage,
      script_type: item.scriptType,
      rating: item.rating,
      price: item.price,
      coverBg: getCoverBg(item.coverImage)
    }))

    // 3. 热门榜单：按评分取前3个
    rankList.value = sorted.slice(0, 8).map((item: any) => ({
      script_id: item.scriptId,
      script_name: item.scriptName,
      description: item.description,
      rating: item.rating,
      coverBg: getCoverBg(item.coverImage)
    }))

    if (rankList.value.length > 0) {
      selectedRank.value = rankList.value[0].script_id
    }

  } catch (error) {
    console.error('加载首页数据失败', error)
  } finally {
    loading.value = false
  }
}

// ============================================================
// 辅助函数
// ============================================================
const getCoverBg = (cover: string | null): string => {
  if (cover) return `url(${cover})`
  return 'linear-gradient(135deg, #1a1a1a, #3a3a3a)'
}

const goDetail = (id: number) => {
  router.push(`/script/${id}`)
}

// ============================================================
// 生命周期
// ============================================================
onMounted(() => {
  loadHomeData()
})
</script>

<style scoped lang="scss">
.home {
  min-height: 100vh;
  background: #0d0d0f;
  padding-bottom: 80px;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 80px 28px 20px;
}

// ============ 轮播 ============
.carousel-section {
  margin-bottom: 40px;

  .hero-carousel {
    border-radius: 16px;
    overflow: hidden;

    :deep(.el-carousel__container) {
      border-radius: 16px;
    }

    :deep(.el-carousel__arrow) {
      background: rgba(0, 0, 0, 0.4);
      backdrop-filter: blur(4px);
      border-radius: 50%;
      width: 40px;
      height: 40px;

      &:hover {
        background: rgba(0, 0, 0, 0.6);
      }
    }

    :deep(.el-carousel__indicators) {
      bottom: 16px;

      .el-carousel__button {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: rgba(255, 255, 255, 0.2);

        &.is-active {
          width: 24px;
          border-radius: 4px;
          background: #b89b6b;
        }
      }
    }
  }

  .carousel-slide {
    height: 100%;
    padding: 40px 48px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    position: relative;
    background-size: cover;
    background-position: center;

    .carousel-content {
      max-width: 500px;
      z-index: 1;

      .carousel-tag {
        display: inline-block;
        font-size: 12px;
        color: #b89b6b;
        background: rgba(184, 155, 107, 0.1);
        padding: 2px 14px;
        border-radius: 20px;
        border: 1px solid rgba(184, 155, 107, 0.08);
        margin-bottom: 8px;
      }

      h2 {
        font-size: 30px;
        font-weight: 600;
        color: #ffffff;
        margin-bottom: 6px;
        letter-spacing: 1px;
      }

      p {
        font-size: 14px;
        color: rgba(255, 255, 255, 0.5);
        margin-bottom: 14px;
        line-height: 1.6;
      }
    }

    .carousel-badge {
      align-self: flex-start;
      margin-top: 4px;

      span {
        display: inline-block;
        font-size: 11px;
        color: #b89b6b;
        background: rgba(0, 0, 0, 0.4);
        backdrop-filter: blur(4px);
        padding: 4px 16px;
        border-radius: 20px;
        border: 1px solid rgba(184, 155, 107, 0.08);
        letter-spacing: 2px;
      }
    }
  }
}

// ============ 通用 ============
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;

  h2 {
    font-size: 20px;
    font-weight: 500;
    color: #eaeaea;
  }

  .more-link {
    font-size: 14px;
    color: #666;
    text-decoration: none;
    transition: color 0.2s;

    &:hover {
      color: #b89b6b;
    }
  }
}

// ============ 分类 ============
.category-section {
  margin-bottom: 40px;
}

.category-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;

  .category-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    padding: 16px 0;
    background: rgba(255, 255, 255, 0.02);
    border: 1px solid rgba(255, 255, 255, 0.04);
    border-radius: 14px;
    cursor: pointer;
    transition: all 0.25s ease;

    &:hover {
      background: rgba(255, 255, 255, 0.04);
      transform: translateY(-2px);
    }

    .category-icon {
      width: 44px;
      height: 44px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 20px;
      color: #eaeaea;
    }

    span {
      font-size: 13px;
      color: #888;
    }
  }
}

// ============ 推荐 ============
.recommend-section {
  margin-bottom: 40px;
}

.recommend-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.recommend-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    transform: translateY(-4px);
    border-color: rgba(184, 155, 107, 0.12);
    box-shadow: 0 8px 30px rgba(0, 0, 0, 0.3);
  }

  .card-image {
    height: 160px;
    padding: 12px;
    display: flex;
    align-items: flex-start;
    justify-content: flex-end;
    background-size: cover;
    background-position: center;

    .badge {
      font-size: 11px;
      padding: 3px 14px;
      border-radius: 12px;
      background: rgba(0, 0, 0, 0.6);
      backdrop-filter: blur(4px);
      font-weight: 500;
      border: 1px solid rgba(255, 255, 255, 0.06);

      &.free {
        color: #7c7;
        border-color: rgba(100, 200, 100, 0.15);
      }

      &.paid {
        color: #b89b6b;
        border-color: rgba(184, 155, 107, 0.15);
      }
    }
  }

  .card-info {
    padding: 12px 16px 14px;

    h4 {
      font-size: 15px;
      font-weight: 500;
      color: #eaeaea;
      margin-bottom: 4px;
    }

    .card-meta {
      display: flex;
      justify-content: space-between;
      font-size: 13px;
      color: #666;

      .rating {
        color: #b89b6b;
      }
    }
  }
}

// ============ 榜单 ============
.rank-section {
  margin-bottom: 20px;
}

.rank-wrapper {
  display: flex;
  gap: 24px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 16px;
  padding: 24px 28px;

  .rank-list {
    flex: 1;

    .rank-item {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 10px 14px;
      border-radius: 10px;
      cursor: pointer;
      transition: all 0.2s ease;

      &:hover {
        background: rgba(255, 255, 255, 0.03);
      }

      &.active {
        background: rgba(184, 155, 107, 0.04);
        border: 1px solid rgba(184, 155, 107, 0.06);
      }

      .rank-number {
        font-size: 18px;
        font-weight: 600;
        color: #444;
        width: 28px;
        text-align: center;

        &.gold {
          color: #f5a623;
        }

        &.silver {
          color: #aab;
        }

        &.bronze {
          color: #cd7f32;
        }
      }

      .rank-title {
        flex: 1;
        font-size: 14px;
        color: #eaeaea;
      }

      .rank-rating {
        font-size: 13px;
        color: #b89b6b;
      }
    }
  }

  .rank-detail {
    width: 200px;
    flex-shrink: 0;
    text-align: center;

    .rank-cover {
      height: 120px;
      border-radius: 12px;
      background-size: cover;
      background-position: center;
    }

    h3 {
      font-size: 16px;
      color: #eaeaea;
      margin: 12px 0 4px;
      font-weight: 500;
    }

    p {
      font-size: 13px;
      color: #666;
      margin-bottom: 12px;
      line-height: 1.5;
    }
  }
}

@media (max-width: 900px) {
  .recommend-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .rank-wrapper {
    flex-direction: column;

    .rank-detail {
      width: 100%;
    }
  }

  .carousel-slide {
    padding: 28px 24px !important;
    flex-direction: column;
    align-items: flex-start !important;

    .carousel-content h2 {
      font-size: 22px !important;
    }

    .carousel-badge {
      margin-top: 12px;
    }
  }
}

@media (max-width: 600px) {
  .category-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .recommend-grid {
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .carousel-slide {
    padding: 20px 16px !important;

    .carousel-content h2 {
      font-size: 18px !important;
    }

    .carousel-content p {
      font-size: 12px !important;
    }
  }
}
</style>