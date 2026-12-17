<template>
  <header class="navbar">
    <div class="nav-inner">
      <!-- Logo -->
      <router-link to="/" class="logo">虚境书案</router-link>

      <!-- 导航菜单 -->
      <div class="nav-menu">
        <router-link v-for="item in menuItems" :key="item.route" :to="item.route" class="menu-item"
          :class="{ active: $route.path === item.route || $route.path.startsWith(item.route + '/') }">
          {{ item.label }}
        </router-link>
      </div>

      <!-- 搜索 -->
      <div class="search-wrapper">
        <el-input v-model="keyword" placeholder="搜索剧本、世界观..." prefix-icon="Search" size="default"
          @keyup.enter="doSearch" class="search-input" />
      </div>

      <!-- 右侧 -->
      <div class="nav-actions">
        <el-badge :value="3" :hidden="false" class="badge-item">
          <button class="icon-btn">
            <el-icon>
              <Bell />
            </el-icon>
          </button>
        </el-badge>

        <span v-if="!props.hideRecharge" class="points-display" @click="showRechargeDialog = true">
          <el-icon>
            <Coin />
          </el-icon>
          {{ userInfo?.balance || 0 }}
          <el-icon class="plus-icon">
            <Plus />
          </el-icon>
        </span>

        <el-dropdown trigger="click" @command="handleCommand">
          <div class="avatar-wrapper">
            <el-avatar :size="32" :src="userInfo?.avatar || ''">
              {{ userInfo?.nickname?.charAt(0) || userInfo?.username?.charAt(0) || 'U' }}
            </el-avatar>
            <span class="avatar-name">{{ userInfo?.nickname || userInfo?.username || '用户' }}</span>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <el-icon>
                  <User />
                </el-icon> 个人中心
              </el-dropdown-item>
              <el-dropdown-item command="scripts">
                <el-icon>
                  <Document />
                </el-icon> 我的剧本
              </el-dropdown-item>
              <el-dropdown-item command="creator">
                <el-icon>
                  <EditPen />
                </el-icon> 创作者工作台
              </el-dropdown-item>
              <!-- 后台管理：仅管理员可见，直接从 localStorage 判断 -->
              <el-dropdown-item v-if="isAdmin" command="admin" divided>
                <el-icon>
                  <Setting />
                </el-icon> 后台管理
              </el-dropdown-item>
              <el-dropdown-item divided command="logout">
                <el-icon>
                  <SwitchButton />
                </el-icon> 退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
  </header>
  <!-- 充值弹窗 -->
    <el-dialog
      v-model="showRechargeDialog"
      title="积分充值"
      width="480px"
      class="recharge-dialog"
      :show-close="true"
    >
      <div class="recharge-content">
        <div class="current-balance">
          <span class="balance-label">当前余额</span>
          <span class="balance-value">
            <el-icon><Coin /></el-icon>
            {{ userInfo?.balance || 0 }}
          </span>
        </div>

        <div class="recharge-tips">
          <el-icon><InfoFilled /></el-icon>
          <span>充值后积分立即到账，可用于购买剧本</span>
        </div>

        <div class="recharge-packages">
          <div 
            v-for="pkg in rechargePackages" 
            :key="pkg.id"
            class="package-item"
            :class="{ selected: selectedPackage === pkg.id }"
            @click="selectedPackage = pkg.id"
          >
            <div class="pkg-amount">
              <span class="amount-number">{{ pkg.amount }}</span>
              <span class="amount-unit">积分</span>
            </div>
            <div class="pkg-price">¥ {{ pkg.price }}</div>
            <div v-if="pkg.bonus" class="pkg-bonus">送{{ pkg.bonus }}积分</div>
          </div>
        </div>

        <div class="recharge-actions">
          <el-button 
            type="primary" 
            size="large" 
            class="recharge-btn"
            @click="handleRecharge"
            :loading="recharging"
          >
            立即充值
          </el-button>
        </div>
      </div>
    </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { Setting } from '@element-plus/icons-vue'
import { Plus, InfoFilled } from '@element-plus/icons-vue'

interface Props {
  /** 是否隐藏充值入口（游戏模式下使用） */
  hideRecharge?: boolean
  /** 是否隐藏导航菜单（沉浸模式） */
  hideMenu?: boolean
  /** 是否隐藏搜索框 */
  hideSearch?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  hideRecharge: false,
  hideMenu: false,
  hideSearch: false
})

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const keyword = ref('')
// 充值弹窗
const showRechargeDialog = ref(false)
const recharging = ref(false)
const selectedPackage = ref(2) // 默认选中第二个

// 充值档位
const rechargePackages = [
  { id: 1, amount: 6, price: 6, bonus: 0 },
  { id: 2, amount: 30, price: 30, bonus: 5 },
  { id: 3, amount: 68, price: 68, bonus: 10 },
  { id: 4, amount: 128, price: 128, bonus: 25 },
  { id: 5, amount: 256, price: 256, bonus: 50 },
  { id: 6, amount: 648, price: 648, bonus: 100 },
]

// ✅ 从 store 获取用户信息（保持原有方式）
const userInfo = computed(() => userStore.userInfo)

// ✅ 判断管理员：直接从 localStorage 读取，不依赖 store 响应式，不影响头像昵称渲染
const isAdmin = computed(() => {
  try {
    const stored = localStorage.getItem('userInfo')
    if (!stored) return false
    const parsed = JSON.parse(stored)
    return parsed.user_type === 3
  } catch {
    return false
  }
})

// 如果当前在市场页面且有搜索参数，回显到搜索框
if (route.path === '/market' && route.query.keyword) {
  keyword.value = route.query.keyword as string
}

const menuItems = [
  { label: '首页', route: '/' },
  { label: '广场', route: '/community' },
  { label: '商城', route: '/market' },
  { label: '房间', route: '/rooms' }
]

const doSearch = () => {
  const trimmed = keyword.value.trim()
  if (!trimmed) {
    ElMessage.info('请输入搜索关键词')
    return
  }
  router.push({
    path: '/market',
    query: { keyword: trimmed }
  })
}

const handleCommand = async (command: string) => {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'scripts':
      router.push({
        path: '/creator',
        query: { tab: 'my' }
      })
      break
    case 'creator':
      router.push('/creator')
      break
    case 'admin':
      router.push('/admin/scripts')
      break
    case 'logout':
      await userStore.logout()
      window.location.href = '/login'
      break
  }
}

// 充值
const handleRecharge = async () => {
  const pkg = rechargePackages.find(p => p.id === selectedPackage.value)
  if (!pkg) return

  recharging.value = true
  try {
    // TODO: 这里调用后端充值接口
    // const res = await recharge(pkg.id)
    // if (res.code === 200) { ... }

    // 先模拟充值成功，加上积分
    const currentBalance = Number(userInfo.value?.balance || 0)
    const newBalance = currentBalance + pkg.amount + pkg.bonus
    userStore.setUserInfo({
      ...userInfo.value,
      balance: newBalance
    })
    
    ElMessage.success(`充值成功！获得 ${pkg.amount + pkg.bonus} 积分`)
    showRechargeDialog.value = false
  } catch (err: any) {
    ElMessage.error(err.message || '充值失败')
  } finally {
    recharging.value = false
  }
}
</script>

<style scoped lang="scss">
/* ============================================================
   余额显示
   ============================================================ */
.points-display {
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    background: rgba(184, 155, 107, 0.12);
    border-color: rgba(184, 155, 107, 0.2);
  }

  .plus-icon {
    font-size: 12px;
    margin-left: 2px;
    opacity: 0.7;
  }
}

/* ============================================================
   充值弹窗
   ============================================================ */
.recharge-dialog {
  :deep(.el-dialog) {
    background: linear-gradient(180deg, #1a1a1c 0%, #151517 100%);
    border: 1px solid rgba(255, 255, 255, 0.06);
    border-radius: 16px;
  }

  :deep(.el-dialog__header) {
    border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    margin-right: 0;
    padding: 20px 24px;

    .el-dialog__title {
      color: #eaeaea;
      font-size: 18px;
      font-weight: 600;
    }

    .el-dialog__headerbtn {
      .el-dialog__close {
        color: #888;
        
        &:hover {
          color: #b89b6b;
        }
      }
    }
  }

  :deep(.el-dialog__body) {
    padding: 24px;
  }
}

.recharge-content {
  .current-balance {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px 20px;
    background: linear-gradient(135deg, rgba(184, 155, 107, 0.1) 0%, rgba(184, 155, 107, 0.05) 100%);
    border: 1px solid rgba(184, 155, 107, 0.15);
    border-radius: 12px;
    margin-bottom: 16px;

    .balance-label {
      font-size: 14px;
      color: #aaa;
    }

    .balance-value {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 24px;
      font-weight: 600;
      color: #b89b6b;

      .el-icon {
        font-size: 20px;
      }
    }
  }

  .recharge-tips {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 10px 14px;
    background: rgba(255, 255, 255, 0.02);
    border-radius: 8px;
    font-size: 12px;
    color: #888;
    margin-bottom: 20px;

    .el-icon {
      color: #b89b6b;
      font-size: 14px;
      flex-shrink: 0;
    }
  }

  .recharge-packages {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 12px;
    margin-bottom: 24px;
  }

  .package-item {
    position: relative;
    padding: 16px 12px;
    background: rgba(255, 255, 255, 0.02);
    border: 2px solid rgba(255, 255, 255, 0.06);
    border-radius: 12px;
    cursor: pointer;
    text-align: center;
    transition: all 0.3s ease;
    overflow: hidden;

    &:hover {
      border-color: rgba(184, 155, 107, 0.3);
      background: rgba(184, 155, 107, 0.04);
    }

    &.selected {
      border-color: #b89b6b;
      background: rgba(184, 155, 107, 0.08);

      &::after {
        content: '✓';
        position: absolute;
        top: 0;
        right: 0;
        width: 24px;
        height: 24px;
        background: #b89b6b;
        color: #1a1a1c;
        font-size: 14px;
        font-weight: bold;
        display: flex;
        align-items: center;
        justify-content: center;
        border-bottom-left-radius: 12px;
      }
    }

    .pkg-amount {
      margin-bottom: 6px;

      .amount-number {
        font-size: 22px;
        font-weight: 600;
        color: #eaeaea;
      }

      .amount-unit {
        font-size: 12px;
        color: #888;
        margin-left: 2px;
      }
    }

    .pkg-price {
      font-size: 14px;
      color: #b89b6b;
      font-weight: 500;
    }

    .pkg-bonus {
      margin-top: 4px;
      font-size: 11px;
      color: #e6a23c;
      background: rgba(230, 162, 60, 0.1);
      padding: 2px 8px;
      border-radius: 10px;
      display: inline-block;
    }
  }

  .recharge-actions {
    .recharge-btn {
      width: 100%;
      height: 48px;
      border-radius: 12px;
      font-size: 16px;
      font-weight: 500;
      background: linear-gradient(135deg, #c9ae7e 0%, #b89b6b 100%);
      border: none;
      color: #1a1a1c;

      &:hover {
        background: linear-gradient(135deg, #d4b88a 0%, #c9ae7e 100%);
      }
    }
  }
}
.navbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(13, 13, 15, 0.88);
  backdrop-filter: blur(16px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);
}

.nav-inner {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 28px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.logo {
  font-size: 20px;
  font-weight: 600;
  color: #b89b6b;
  text-decoration: none;
  letter-spacing: 4px;
  flex-shrink: 0;
}

.nav-menu {
  display: flex;
  gap: 4px;
  flex-shrink: 0;

  .menu-item {
    padding: 8px 16px;
    border-radius: 8px;
    font-size: 14px;
    color: #888;
    text-decoration: none;
    transition: all 0.3s ease;

    &:hover {
      color: #eaeaea;
      background: rgba(255, 255, 255, 0.04);
    }

    &.active {
      color: #b89b6b;
      background: rgba(184, 155, 107, 0.06);
    }
  }
}

.search-wrapper {
  flex: 1;
  max-width: 400px;

  .search-input {
    :deep(.el-input__wrapper) {
      background: rgba(255, 255, 255, 0.04) !important;
      border: 1px solid rgba(255, 255, 255, 0.06) !important;
      border-radius: 8px !important;
      height: 38px;

      .el-input__inner {
        font-size: 13px;
        color: #eaeaea !important;

        &::placeholder {
          color: #555 !important;
        }
      }

      &.is-focus {
        border-color: #b89b6b !important;
        box-shadow: 0 0 0 3px rgba(184, 155, 107, 0.06) !important;
      }
    }
  }
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.icon-btn {
  width: 38px;
  height: 38px;
  border: none;
  background: transparent;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #888;
  font-size: 18px;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    background: rgba(255, 255, 255, 0.04);
    color: #eaeaea;
  }
}

.badge-item {
  :deep(.el-badge__content) {
    background: #b89b6b;
    color: #0d0d0f;
    font-size: 10px;
    height: 18px;
    line-height: 18px;
    padding: 0 6px;
    border: none;
    top: 4px;
    right: 2px;
  }
}

.points-display {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: #b89b6b;
  background: rgba(184, 155, 107, 0.06);
  padding: 4px 16px;
  border-radius: 20px;
  border: 1px solid rgba(184, 155, 107, 0.06);
}

.avatar-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 12px 4px 4px;
  border-radius: 24px;
  transition: all 0.3s ease;

  &:hover {
    background: rgba(255, 255, 255, 0.04);
  }

  :deep(.el-avatar) {
    background: rgba(255, 255, 255, 0.06);
    color: #888;
    font-weight: 500;
    font-size: 13px;

    &:hover {
      border-color: #b89b6b;
    }
  }

  .avatar-name {
    font-size: 14px;
    color: #aaa;
  }
}

@media (max-width: 820px) {
  .nav-menu {
    display: none;
  }

  .avatar-name {
    display: none;
  }

  .search-wrapper {
    max-width: none;
  }
}

@media (max-width: 480px) {
  .nav-inner {
    padding: 0 16px;
  }

  .points-display {
    display: none;
  }
}
</style>