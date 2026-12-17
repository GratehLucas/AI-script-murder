<template>
  <footer class="bottom-nav">
    <div class="nav-inner">
      <router-link
        v-for="item in navItems"
        :key="item.route"
        :to="item.route"
        class="nav-item"
        :class="{
          active: $route.path === item.route || $route.path.startsWith(item.route + '/'),
          center: item.center
        }"
      >
        <div class="nav-icon">
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
        <span class="nav-label">{{ item.label }}</span>
      </router-link>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { House, Grid, EditPen, ShoppingBag, HomeFilled } from '@element-plus/icons-vue'

const navItems = [
  { label: '首页', icon: House, route: '/' },
  { label: '广场', icon: Grid, route: '/community' },
  { label: '创作', icon: EditPen, route: '/creator', center: true },
  { label: '商城', icon: ShoppingBag, route: '/market' },
  { label: '房间', icon: HomeFilled, route: '/rooms' }
]
</script>

<style scoped lang="scss">
.bottom-nav {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(13, 13, 15, 0.92);
  backdrop-filter: blur(16px);
  border-top: 1px solid rgba(255, 255, 255, 0.04);
  padding: 6px 0 env(safe-area-inset-bottom);
}

.nav-inner {
  max-width: 500px;
  margin: 0 auto;
  display: flex;
  justify-content: space-around;
  align-items: flex-end;
  padding: 0 8px;
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-decoration: none;
  color: #555;
  padding: 4px 12px;
  transition: all 0.3s ease;
  position: relative;
  min-width: 48px;
  cursor: pointer;

  .nav-icon {
    font-size: 22px;
    line-height: 1;
    transition: all 0.3s ease;
  }

  .nav-label {
    font-size: 10px;
    margin-top: 2px;
    transition: all 0.3s ease;
  }

  &.active {
    color: #b89b6b;

    .nav-icon {
      transform: translateY(-2px);
    }
  }

  &.center {
    position: relative;
    margin-top: -12px;

    .nav-icon {
      width: 48px;
      height: 48px;
      background: #b89b6b;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 24px;
      color: #0d0d0f;
      box-shadow: 0 4px 20px rgba(184, 155, 107, 0.2);
      transition: all 0.3s ease;

      &:hover {
        transform: scale(1.04);
        box-shadow: 0 6px 30px rgba(184, 155, 107, 0.3);
      }
    }

    .nav-label {
      margin-top: 4px;
      color: #b89b6b;
    }

    &.active .nav-icon {
      box-shadow: 0 4px 30px rgba(184, 155, 107, 0.35);
    }
  }
}
</style>