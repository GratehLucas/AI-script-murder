<template>
  <el-button
    size="small"
    type="warning"
    :loading="loading"
    @click="handleExpand"
    class="ai-expand-btn"
  >
    <el-icon><MagicStick /></el-icon>
    {{ loading ? '扩写中...' : 'AI扩写' }}
  </el-button>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { MagicStick } from '@element-plus/icons-vue'
import { aiExpand } from '@/api/ai'

const props = defineProps<{
  modelValue: string
  label?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const loading = ref(false)

const handleExpand = async () => {
  const text = props.modelValue?.trim()
  if (!text) {
    ElMessage.warning('请先输入内容')
    return
  }

  loading.value = true
  // 记录当前文本长度，增量追加
  const baseText = props.modelValue
  let fullResult = ''
  try {
    await aiExpand(text, props.label, (delta) => {
      fullResult += delta
      // 每次收到增量就更新，实现逐字显示效果
      emit('update:modelValue', baseText + fullResult)
    })
    ElMessage.success('扩写完成')
  } catch (error) {
    ElMessage.error('扩写失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.ai-expand-btn {
  margin-left: 8px;
  flex-shrink: 0;
}
</style>
