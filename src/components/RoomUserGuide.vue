<template>
  <!-- ============================================================ -->
  <!-- 1. 新手/老手选择弹窗 — 玻璃质感 -->
  <!-- ============================================================ -->
  <Transition name="g-mask">
    <div v-if="showChoice" class="g-mask">
      <div class="g-dialog">
        <div class="g-dialog-glow"></div>
        <div class="g-dialog-icon">🎭</div>
        <h2 class="g-dialog-title">欢迎来到<br/><strong>剧本杀世界</strong></h2>
        <p class="g-dialog-desc">选择你的身份，开启推理之旅</p>

        <div class="g-dialog-cards">
          <button class="g-card g-card-vet" @click="handleVeteran">
            <span class="g-card-emoji">🦸</span>
            <span class="g-card-label">我是老手</span>
            <span class="g-card-hint">跳过引导，直接开玩</span>
          </button>

          <button class="g-card g-card-new" @click="handleNewbie">
            <span class="g-card-emoji">📖</span>
            <span class="g-card-label">我是新手</span>
            <span class="g-card-hint">分步了解全部玩法</span>
          </button>
        </div>
      </div>
    </div>
  </Transition>

  <!-- ============================================================ -->
  <!-- 2. 右上角重置引导入口 -->
  <!-- ============================================================ -->
  <el-tooltip v-if="showResetBtn && !gameStarted" content="重置新手引导" placement="left">
    <el-button
      class="g-reset-btn"
      :icon="QuestionFilled"
      circle
      size="small"
      @click="handleResetGuide"
    />
  </el-tooltip>

  <!-- ============================================================ -->
  <!-- 3. 分步引导教学 — 稳定无跳版本 -->
  <!-- ============================================================ -->
  <Transition name="g-mask">
    <div v-if="showGuide" :class="['g-overlay', { 'g-overlay-light': stepNoOverlay }]">
      <!-- 高亮框（仅非纯讲解步骤显示） -->
      <div v-if="!stepNoOverlay" class="g-highlight" :style="hlStyle" />

      <!-- 气泡 -->
      <div class="g-bubble" :class="{ 'g-bubble-center': stepNoOverlay }" :style="bubbleStyle">
        <!-- 顶部进度条 + 步骤计数 -->
        <div class="g-progress-wrap">
          <div class="g-progress-track">
            <div
              class="g-progress-fill"
              :style="{ width: progressPct + '%' }"
            ></div>
          </div>
          <span class="g-step-num">{{ currentStep + 1 }}<small>/{{ steps.length }}</small></span>
        </div>

        <!-- 步骤内容：只 crossfade，不滑动，无间隙 -->
        <Transition name="g-xfade" mode="out-in">
          <div :key="currentStep" class="g-body">
            <div class="g-head">
              <span class="g-badge">{{ currentStep + 1 }}</span>
              <span class="g-head-title">{{ steps[currentStep].title.replace(/^.\s/, '') }}</span>
            </div>

            <div class="g-text" v-html="renderText(steps[currentStep].text)" />

            <div class="g-footer">
              <button class="g-btn g-btn-ghost" @click="handleSkip">跳过全部</button>
              <div class="g-nav">
                <button class="g-btn g-btn-icon" title="重新开始" @click="handleRestart">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="15" height="15">
                    <path d="M1 4v6h6M23 20v-6h-6" />
                    <path d="M20.49 9A9 9 0 005.64 5.64L1 10m22 4l-4.64 4.36A9 9 0 013.51 15" />
                  </svg>
                </button>
                <button v-if="currentStep > 0" class="g-btn g-btn-nav" @click="handlePrev">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="13" height="13">
                    <path d="M19 12H5M12 19l-7-7 7-7" />
                  </svg>
                  上一步
                </button>
                <button
                  v-if="currentStep < steps.length - 1"
                  class="g-btn g-btn-primary"
                  @click="handleNext"
                >
                  下一步
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="13" height="13">
                    <path d="M5 12h14M12 5l7 7-7 7" />
                  </svg>
                </button>
                <button v-else class="g-btn g-btn-primary" @click="handleFinish">完成引导</button>
              </div>
            </div>
          </div>
        </Transition>
      </div>
    </div>
  </Transition>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import type { CSSProperties } from 'vue'
import { ElMessageBox } from 'element-plus'
import { QuestionFilled } from '@element-plus/icons-vue'

// ============================================================
// 常量
// ============================================================
const props = withDefaults(defineProps<{
  gameStarted?: boolean
}>(), {
  gameStarted: false
})

const STORAGE_KEY = 'scriptMurderRoomGuide'

// ============================================================
// 术语词典
// ============================================================
const glossary: Record<string, string> = {
  '搜证': '探索场景获取线索卡，分公开/私有两种',
  '公聊': '所有玩家可发送消息、分享线索的公共聊天区域',
  '投凶': '每位玩家选一怀疑对象投票，票高者被指为凶手',
  '复盘': 'AI 自动生成完整解析：真凶、动机、时间线复盘',
  '笔记': '右下角悬浮推理笔记，记录证词/疑点，跨房间不丢',
  '白板': '推理白板：添加彩色便签、画线关联角色、标注线索关系',
  '时间线': '按时间轴整理各角色的行为轨迹，辅助推理时间矛盾',
  '计分板': '跟踪每个角色的嫌疑分数，自动排名显示头号嫌疑人'
}

// ============================================================
// 6 步配置
// ============================================================
const steps = [
  {
    selector: '.stage-progress-bar',
    title: '① 房间阶段状态栏',
    text: '顶部阶段栏展示当前游戏阶段：选角 → 阅读 → 讨论 → 搜证 → 投票 → 复盘。<br>每个阶段所有玩家就绪后自动推进，进度条实时显示就绪人数。',
    placement: 'bottom' as const
  },
  {
    selector: '.stage-ready-btn',
    title: '② 玩家就绪面板',
    text: '每阶段完成后点击「准备就绪」按钮，等待其他玩家都就绪后自动进入下一阶段。<br>点错可再次点击取消就绪，灵活掌控节奏。',
    placement: 'top' as const
  },
  {
    selector: '.clue-tab',
    title: '③ 线索查看区域',
    text: '在搜证阶段可以探索场景获取线索。<br>分「公开线索」所有人可见和「私有线索」仅自己可见，帮助还原案件真相。',
    placement: 'left' as const
  },
  {
    selector: '#voting-panel',
    title: '④ 投票功能入口',
    text: '投票阶段开启后弹出投票弹窗，选择你心目中的凶手提交。<br>全部投完后自动进入复盘，公布投凶结果。',
    placement: 'top' as const
  },
  {
    selector: '.dm-control-panel',
    title: '⑤ AI 主持人',
    text: 'AI 全自动管理：发布章节剧情、控制阶段推进、复盘生成完整总结。<br>可手动开启/关闭 AI，查看 AI 操作日志。',
    placement: 'left' as const
  },
  {
    selector: '.gn-float',
    title: '⑥ 推理笔记 — 总览',
    text: '右下角紫色悬浮球「<span class="g-term" data-tip="右下角悬浮推理笔记，记录证词/疑点，跨房间不丢">笔记</span>」，打开后包含<b>4 个工具</b>：<br><br>📝 <b>记录</b>：自由记录证词、疑点、推理想法<br>🎨 <b>白板</b>：彩色便签 + 画线关联，可视化线索关系<br>⏱ <b>时间线</b>：按时间轴整理角色行为轨迹<br>📊 <b>计分板</b>：跟踪嫌疑分数，自动排名<br><br>所有数据<b>自动保存</b>在本地，切换房间不丢失。',
    placement: 'left' as const,
    noOverlay: true
  },
  {
    selector: '.gn-float',
    title: '⑦ 推理白板 — 可视化推理',
    text: '白板是一个自由画布，帮助你<b>可视化线索关系</b>：<br><br>🎯 <b>添加便签</b>：点击「＋便签」添加彩色推理卡片<br>✏️ <b>编辑内容</b>：双击便签文字直接修改，点击图标切换类型（💬文本/🔍线索/👤角色）<br>🔄 <b>切换颜色</b>：点击便签底部颜色圆点，循环切换 6 种颜色<br>↔️ <b>调整宽度</b>：拖拽便签右下角 ↕ 手柄调整卡片宽度<br>🔗 <b>关联连线</b>：开启「连线」开关，依次点击两张便签建立关系，可选关系类型（有关联/矛盾/支持/猜测）<br>✖️ <b>删除</b>：选中便签后按 Delete 键或点击「✕」按钮<br>↩️ <b>撤销</b>：Ctrl+Z 或点击「↩」撤销上一步操作<br>🗑 <b>清空</b>：点击「清空」一键重置白板<br><br>提示：第一次切换到白板时会自动弹出教程。',
    placement: 'left' as const,
    noOverlay: true
  },
  {
    selector: '.gn-float',
    title: '⑧ 时间线与计分板',
    text: '<b>⏱ 时间线</b><br>按时间顺序整理各角色行为：<br>• 输入人物名（可自由打字）、时间、行为<br>• 点击人物名/时间/描述直接修改（行内编辑）<br>• 自动统计：共 N 条 · N 个人物 · 时间范围<br><br><b>📊 计分板</b><br>跟踪每个角色的嫌疑度：<br>• 添加角色后用 +1/+5 累计嫌疑，-1/-5 排除嫌疑<br>• 分数列显示嫌疑等级：重大嫌疑🔴 → 高度怀疑🟡 → 中度怀疑🟠 → 低度怀疑🟢<br>• 自动排名：🥇🥈🥉 前 3 名高亮<br>• 点击分数可输入自定义值',
    placement: 'left' as const,
    noOverlay: true
  }
]

// ============================================================
// 状态
// ============================================================
const showChoice = ref(false)
const showGuide = ref(false)
const showResetBtn = ref(false)
const currentStep = ref(0)
const targetEl = ref<HTMLElement | null>(null)

// ============================================================
// 进度百分比
// ============================================================
const progressPct = computed(() =>
  ((currentStep.value + 1) / steps.length) * 100
)

// 当前步骤是否为纯讲解模式（无高亮/遮罩）
const stepNoOverlay = computed(() =>
  (steps[currentStep.value] as any).noOverlay === true
)

// ============================================================
// 渲染术语
// ============================================================
const renderText = (text: string) => {
  let result = text
  for (const [term, desc] of Object.entries(glossary)) {
    result = result.replace(
      new RegExp(`(${term})`, 'g'),
      `<span class="g-term" data-tip="${desc}">${term}</span>`
    )
  }
  return result
}

// ============================================================
// 高亮框样式
// ============================================================
const hlStyle = computed<CSSProperties>(() => {
  const el = targetEl.value
  if (!el) return { display: 'none' }
  const r = el.getBoundingClientRect()
  return {
    position: 'fixed',
    left: r.left - 5 + 'px',
    top: r.top - 5 + 'px',
    width: r.width + 10 + 'px',
    height: r.height + 10 + 'px',
    display: 'block'
  }
})

// ============================================================
// 气泡定位
// ============================================================
const bubbleStyle = computed<CSSProperties>(() => {
  const el = targetEl.value
  if (!el) {
    return {
      position: 'fixed',
      top: '50%',
      left: '50%',
      transform: 'translate(-50%, -50%)',
      display: 'block',
      maxWidth: '380px'
    }
  }

  const r = el.getBoundingClientRect()
  const p = steps[currentStep.value].placement
  const gap = 14
  const bw = 360
  let top = 0, l = 0

  switch (p) {
    case 'top':
      top = r.top - gap - 10
      l = r.left + r.width / 2 - bw / 2
      break
    case 'bottom':
      top = r.bottom + gap
      l = r.left + r.width / 2 - bw / 2
      break
    case 'left':
      top = r.top + r.height / 2 - 10
      l = r.left - gap - bw
      break
    default:
      top = r.top + r.height / 2 - 10
      l = r.right + gap
  }

  if (l < 12) l = 12
  if (l + bw > window.innerWidth - 12) l = window.innerWidth - bw - 12
  if (top < 12) top = 12
  if (top + 220 > window.innerHeight - 12) top = window.innerHeight - 220 - 12

  return { position: 'fixed', top: top + 'px', left: l + 'px', display: 'block', maxWidth: bw + 'px' }
})

// ============================================================
// 定位目标
// ============================================================
const locate = async () => {
  await nextTick()
  if (stepNoOverlay.value) { targetEl.value = null; return }
  targetEl.value = document.querySelector(steps[currentStep.value].selector)
}

// ============================================================
// 生命周期
// ============================================================
onMounted(() => {
  const v = localStorage.getItem(STORAGE_KEY)
  if (!v && !props.gameStarted) {
    showChoice.value = true
  } else if (v) {
    showResetBtn.value = true
  }
})

watch(currentStep, () => locate())

// ============================================================
// 操作
// ============================================================
const handleVeteran = async () => {
  showChoice.value = false
  try {
    await ElMessageBox.confirm('确认跳过全部操作教学？后续可在设置中重置引导。', '提示', {
      confirmButtonText: '确认跳过',
      cancelButtonText: '我再想想',
      type: 'info',
      distinguishCancelAndClose: true
    })
    localStorage.setItem(STORAGE_KEY, 'veteran')
    showResetBtn.value = true
  } catch {
    showChoice.value = true
  }
}

const handleNewbie = async () => {
  showChoice.value = false
  showGuide.value = true
  currentStep.value = 0
  await locate()
}

const handleNext = () => { if (currentStep.value < steps.length - 1) currentStep.value++ }
const handlePrev = () => { if (currentStep.value > 0) currentStep.value-- }
const handleRestart = () => { currentStep.value = 0 }

const handleSkip = () => {
  localStorage.setItem(STORAGE_KEY, 'newUser')
  showGuide.value = false
  showResetBtn.value = true
}

const handleFinish = () => {
  localStorage.setItem(STORAGE_KEY, 'newUser')
  showGuide.value = false
  showResetBtn.value = true
}

const handleResetGuide = () => {
  ElMessageBox.confirm('重置后将重新弹出新手引导弹窗，确定重置？', '重置新手引导', {
    confirmButtonText: '确定重置',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.removeItem(STORAGE_KEY)
    window.location.reload()
  }).catch(() => {})
}
</script>

<style scoped>
/* ============================================================
   选择弹窗 — 毛玻璃
   ============================================================ */
.g-mask {
  position: fixed;
  inset: 0;
  z-index: 99999;
  background: rgba(0, 0, 0, 0.55);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  display: flex;
  align-items: center;
  justify-content: center;
}

.g-dialog {
  position: relative;
  background: rgba(255, 255, 255, 0.97);
  border-radius: 24px;
  padding: 44px 36px 36px;
  max-width: 420px;
  width: 90%;
  text-align: center;
  box-shadow: 0 24px 80px rgba(0, 0, 0, 0.25);
  overflow: hidden;
  animation: g-dialog-in 0.35s cubic-bezier(0.16, 1, 0.3, 1);
}

.g-dialog-glow {
  position: absolute;
  top: -60px;
  left: 50%;
  transform: translateX(-50%);
  width: 240px;
  height: 240px;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.1) 0%, transparent 70%);
  pointer-events: none;
}

@keyframes g-dialog-in {
  from { opacity: 0; transform: translateY(15px) scale(0.97); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

.g-dialog-icon { font-size: 52px; margin-bottom: 12px; position: relative; }

.g-dialog-title {
  font-size: 20px; font-weight: 500; color: #1a1a2e;
  margin: 0 0 4px; line-height: 1.5;
}

.g-dialog-title strong {
  font-weight: 800;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.g-dialog-desc { font-size: 14px; color: #999; margin: 0 0 28px; }

.g-dialog-cards { display: flex; gap: 12px; }

.g-card {
  flex: 1; display: flex; flex-direction: column; align-items: center;
  gap: 6px; padding: 20px 12px; border-radius: 14px;
  border: 1.5px solid #eee; background: #fafafa;
  cursor: pointer; transition: all 0.25s cubic-bezier(0.16, 1, 0.3, 1);
  font-family: inherit;
}

.g-card:hover { transform: translateY(-2px); box-shadow: 0 8px 24px rgba(0,0,0,0.08); }
.g-card:active { transform: scale(0.97); }
.g-card-vet:hover { border-color: #f59e0b; background: #fffbeb; }
.g-card-new:hover { border-color: #6366f1; background: #f0f0ff; }
.g-card-emoji { font-size: 32px; }
.g-card-label { font-size: 15px; font-weight: 700; color: #1a1a2e; }
.g-card-hint { font-size: 12px; color: #bbb; }

/* ============================================================
   右上角重置按钮
   ============================================================ */
.g-reset-btn {
  position: fixed !important; top: 12px; right: 12px;
  z-index: 99990; opacity: 0.45;
  transition: opacity 0.2s, transform 0.2s;
}
.g-reset-btn:hover { opacity: 1; transform: rotate(90deg); }

/* ============================================================
   教学遮罩
   ============================================================ */
.g-overlay { position: fixed; inset: 0; z-index: 99998; }
/* 纯讲解模式 — 无黑幕遮罩，可正常操作页面元素 */
.g-overlay-light { background: rgba(0,0,0,.04); backdrop-filter: blur(1px); pointer-events: none; }
.g-overlay-light .g-bubble { pointer-events: auto; }

/* ============================================================
   高亮框 — 呼吸
   ============================================================ */
.g-highlight {
  position: fixed; z-index: 99999;
  border: 2.5px solid #6366f1; border-radius: 10px;
  background: transparent; pointer-events: none;
  box-shadow: 0 0 0 9999px rgba(0, 0, 0, 0.45);
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
  animation: g-pulse 3s ease-in-out infinite;
}

@keyframes g-pulse {
  0%, 100% { box-shadow: 0 0 0 9999px rgba(0,0,0,0.45), 0 0 18px rgba(99,102,241,0.2); }
  50% { box-shadow: 0 0 0 9999px rgba(0,0,0,0.45), 0 0 30px rgba(99,102,241,0.35); }
}

/* ============================================================
   气泡
   ============================================================ */
.g-bubble {
  position: fixed; z-index: 100000;
  background: #fff; border-radius: 16px;
  width: 90vw; overflow: hidden;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.18);
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
}
/* 纯讲解模式 — 气泡居中 */
.g-bubble-center {
  position: fixed !important;
  top: 50% !important;
  left: 50% !important;
  transform: translate(-50%, -50%) !important;
  max-width: 420px;
}

/* -------- 进度条 -------- */
.g-progress-wrap {
  display: flex; align-items: center; gap: 10px;
  padding: 14px 20px 0;
}

.g-progress-track {
  flex: 1; height: 4px; border-radius: 2px;
  background: #f0f0f5; overflow: hidden;
}

.g-progress-fill {
  height: 100%; border-radius: 2px;
  background: linear-gradient(90deg, #6366f1, #8b5cf6, #a78bfa);
  background-size: 200% 100%;
  animation: g-shimmer 2.5s ease infinite;
  transition: width 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

@keyframes g-shimmer {
  0%, 100% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
}

.g-step-num {
  font-size: 13px; font-weight: 700; color: #6366f1;
  flex-shrink: 0; min-width: 32px; text-align: right;
}

.g-step-num small { font-weight: 400; color: #ccc; font-size: 11px; }

/* -------- 步骤内容 -------- */
.g-body { padding: 16px 20px 18px; }

/* 纯 crossfade，不滑动 */
.g-xfade-enter-active { transition: opacity 0.2s ease; }
.g-xfade-leave-active { transition: opacity 0.12s ease; }
.g-xfade-enter-from,
.g-xfade-leave-to { opacity: 0; }

.g-head { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }

.g-badge {
  width: 26px; height: 26px; border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff; font-size: 12px; font-weight: 800;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}

.g-head-title { font-size: 15px; font-weight: 700; color: #1a1a2e; }

.g-text {
  font-size: 13.5px; color: #555;
  line-height: 1.75; margin-bottom: 16px;
  min-height: 60px;
}

/* 术语 */
.g-text :deep(.g-term) {
  color: #6366f1; cursor: help;
  border-bottom: 1px dashed #a5b4fc;
  position: relative; font-weight: 500;
}

.g-text :deep(.g-term):hover::after {
  content: attr(data-tip);
  position: absolute; bottom: calc(100% + 6px); left: 50%;
  transform: translateX(-50%);
  background: #1e1e2e; color: #fff;
  font-size: 11.5px; padding: 6px 10px; border-radius: 8px;
  white-space: normal; max-width: 220px; width: max-content;
  z-index: 100001; box-shadow: 0 4px 16px rgba(0,0,0,0.25);
  line-height: 1.5; font-weight: 400;
}

.g-text :deep(.g-term):hover::before {
  content: '';
  position: absolute; bottom: calc(100% + 2px); left: 50%;
  transform: translateX(-50%);
  border: 5px solid transparent;
  border-top-color: #1e1e2e;
  z-index: 100001;
}

/* -------- 底部 -------- */
.g-footer {
  display: flex; align-items: center;
  justify-content: space-between; gap: 8px;
  padding-top: 12px; border-top: 1px solid #f0f0f5;
}

.g-nav { display: flex; align-items: center; gap: 6px; }

.g-btn {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 7px 14px; border: none; border-radius: 9px;
  font-size: 13px; font-weight: 500; cursor: pointer;
  transition: all 0.15s ease; font-family: inherit; line-height: 1;
}

.g-btn-ghost { background: #f5f5fa; color: #888; }
.g-btn-ghost:hover { background: #eeeef5; color: #555; }

.g-btn-nav { background: #f5f5fa; color: #555; }
.g-btn-nav:hover { background: #eeeef5; }

.g-btn-icon {
  width: 32px; height: 32px; padding: 0; border-radius: 8px;
  background: #f5f5fa; color: #aaa; justify-content: center;
}
.g-btn-icon:hover { background: #eeeef5; color: #6366f1; }

.g-btn-primary {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  box-shadow: 0 2px 10px rgba(99, 102, 241, 0.2);
}
.g-btn-primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.3);
}
.g-btn-primary:active { transform: scale(0.97); }

/* ============================================================
   弹窗过渡
   ============================================================ */
.g-mask-enter-active,
.g-mask-leave-active { transition: opacity 0.25s ease; }
.g-mask-enter-from,
.g-mask-leave-to { opacity: 0; }
</style>
