<template>
  <div class="game-play">
    <NavBar :hide-recharge="true" />
    <div class="page-content">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
        <h1 style="font-size: 22px; color: #eaeaea;">🎭 游戏进行中</h1>
        <el-button size="small" text style="color: #666;">退出</el-button>
      </div>

      <div style="background: rgba(255,255,255,0.02); border: 1px solid rgba(255,255,255,0.04); border-radius: 16px; padding: 32px; min-height: 400px; display: flex; flex-direction: column; justify-content: center; align-items: center; color: #555;">
        <el-icon style="font-size: 48px; color: #333;"><ChatLineSquare /></el-icon>
        <p style="margin-top: 16px;">游戏主界面开发中...</p>
        <p style="font-size: 13px; color: #444; margin-top: 8px;">AI 对话核心交互</p>
      </div>
    </div>
    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import { ChatLineSquare } from '@element-plus/icons-vue'
</script>

<style scoped lang="scss">
.game-play {
  min-height: 100vh;
  background: #111113;
  padding-bottom: 80px;
}

.page-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 80px 24px 20px;
}
</style>