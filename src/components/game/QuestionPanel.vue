<template>
  <div class="question-panel">
    <div v-if="loading" class="question-loading">
      <el-icon class="is-loading">
        <Loading />
      </el-icon>
      <span>加载题目中...</span>
    </div>

    <div v-else-if="questionList.length === 0" class="question-empty">
      <el-icon>
        <Document />
      </el-icon>
      <span>暂无题目</span>
    </div>

    <div v-else class="question-list">
      <div v-for="(q, index) in questionList" :key="q.questionId" class="question-card"
        :class="{ answered: q.showResult }">
        <div class="question-header">
          <span class="question-num">
            <span class="num-badge">{{ index + 1 }}</span>
            <span class="question-title">{{ q.questionTitle }}</span>
          </span>
          <span v-if="q.showResult" class="question-score">
            <el-tag :type="q.score > 0 ? 'success' : 'danger'" size="small">
              {{ q.score > 0 ? `+${q.score}分` : '答错了' }}
            </el-tag>
          </span>
        </div>

        <div class="question-options">
          <div v-for="opt in q.options" :key="opt.optionCode" class="question-option" :class="{
            selected: selectedAnswers[q.questionId] === opt.optionCode && !q.showResult,
            correct: q.showResult && opt.isCorrect === 1,
            wrong: q.showResult && selectedAnswers[q.questionId] === opt.optionCode && opt.isCorrect === 0,
            disabled: q.showResult
          }" @click="selectOption(q.questionId, opt.optionCode)">
            <span class="option-label">{{ opt.optionCode }}</span>
            <span class="option-content">{{ opt.optionContent }}</span>
            <span v-if="q.showResult && opt.isCorrect === 1" class="option-result correct">✅</span>
            <span v-else-if="q.showResult && selectedAnswers[q.questionId] === opt.optionCode && opt.isCorrect === 0"
              class="option-result wrong">❌</span>
          </div>
        </div>

        <div v-if="q.showResult" class="question-analysis">
          <div class="analysis-header">
            <el-icon>
              <Reading />
            </el-icon>
            <span>📖 解析</span>
          </div>
          <div class="analysis-content">{{ q.analysis }}</div>
        </div>

        <div class="question-actions">
          <el-button v-if="!q.showResult" type="primary" size="small"
            :disabled="!selectedAnswers[q.questionId] || submitting"
            :loading="submitting && submittingQuestionId === q.questionId" @click="submitQuestion(q)">
            {{ submitting && submittingQuestionId === q.questionId ? '提交中...' : '提交答案' }}
          </el-button>
          <span v-else class="answered-tag">
            <el-icon>
              <CircleCheck />
            </el-icon> 已作答
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Loading, Document, Reading, CircleCheck } from '@element-plus/icons-vue'
import { gameQuestionApi } from '@/api/questions'
import type { QuestionDetailVO } from '@/api/questionType'

const props = defineProps<{
  scriptId: number
  roleId: number
  roomId: string 

}>()

const emit = defineEmits<{
  (e: 'question-answered', questionId: number, score: number): void
}>()

interface QuestionWithState extends QuestionDetailVO {
  questionId: number
  showResult: boolean
  score: number
}

const loading = ref(false)
const submitting = ref(false)
const submittingQuestionId = ref<number | null>(null)
const questionList = ref<QuestionWithState[]>([])
const selectedAnswers = ref<Record<number, string>>({})

const loadQuestions = async () => {
  console.log('[答题] 加载, scriptId:', props.scriptId, 'roleId:', props.roleId)

  if (!props.scriptId || !props.roleId) {
    console.warn('[答题] scriptId 或 roleId 为空')
    return
  }

  loading.value = true
  try {
    const res = await gameQuestionApi.getQuestionByRole(props.scriptId, props.roleId)
    const data = (res as any).data || []
    console.log('[答题] 获取到', data.length, '条题目')

    questionList.value = data.map((q: any) => ({
      ...q,
      questionId: q.questionId, 
      showResult: false,
      score: 0,
      analysis: q.analysis || ''
    }))
  } catch (error) {
    console.error('加载题目失败', error)
    ElMessage.error('加载题目失败')
  } finally {
    loading.value = false
  }
}

const selectOption = (questionId: number, optionCode: string) => {
  const q = questionList.value.find(item => item.questionId === questionId)
  if (!q || q.showResult) return

  if (selectedAnswers.value[questionId] === optionCode) {
    delete selectedAnswers.value[questionId]
  } else {
    selectedAnswers.value[questionId] = optionCode
  }
}

const submitQuestion = async (q: QuestionWithState) => {
  if (!selectedAnswers.value[q.questionId]) {
    ElMessage.warning('请先选择一个选项')
    return
  }

  submitting.value = true
  submittingQuestionId.value = q.questionId

  try {
    const res = await gameQuestionApi.submitAnswer(
      props.scriptId,
      props.roleId,
      {
        questionId: q.questionId,
        selectCodes: [selectedAnswers.value[q.questionId]]
      },
      props.roomId
    )
    const result = (res as any).data

    q.showResult = true
    q.score = result?.totalScore || 0
    q.analysis = result?.analysis || '暂无解析'

    if (q.score > 0) {
      ElMessage.success(`✅ 答对了！获得 ${q.score} 分`)
    } else {
      ElMessage.warning('❌ 答错了，看看解析吧')
    }

    emit('question-answered', q.questionId, q.score)
  } catch (error: any) {
    ElMessage.error(error.message || '提交失败')
  } finally {
    submitting.value = false
    submittingQuestionId.value = null
  }
}

watch([() => props.scriptId, () => props.roleId], () => {
  if (props.scriptId && props.roleId) {
    loadQuestions()
  }
}, { immediate: true })

defineExpose({ loadQuestions })
</script>

<style scoped lang="scss">
.question-panel {
  height: 100%;
  overflow-y: auto;
  padding: 4px 0;

  &::-webkit-scrollbar {
    width: 4px;
  }

  &::-webkit-scrollbar-thumb {
    background: rgba(255, 255, 255, 0.06);
    border-radius: 4px;
  }
}

.question-loading,
.question-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #444;
  gap: 12px;

  .el-icon {
    font-size: 36px;
    color: #333;
  }

  span {
    font-size: 14px;
  }

  .is-loading {
    animation: rotating 1.5s linear infinite;
  }
}

@keyframes rotating {
  from {
    transform: rotate(0deg);
  }

  to {
    transform: rotate(360deg);
  }
}

.question-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.question-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;
  padding: 16px 20px;

  &.answered {
    border-color: rgba(76, 175, 80, 0.1);
  }

  .question-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 12px;
    margin-bottom: 12px;

    .question-num {
      display: flex;
      align-items: flex-start;
      gap: 10px;

      .num-badge {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 24px;
        height: 24px;
        background: rgba(184, 155, 107, 0.12);
        color: #b89b6b;
        border-radius: 50%;
        font-size: 12px;
        font-weight: 600;
        flex-shrink: 0;
        margin-top: 1px;
      }

      .question-title {
        font-size: 15px;
        font-weight: 500;
        color: #eaeaea;
        line-height: 1.5;
      }
    }

    .question-score {
      flex-shrink: 0;
    }
  }

  .question-options {
    display: flex;
    flex-direction: column;
    gap: 6px;
    margin-bottom: 12px;
  }

  .question-option {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 16px;
    background: rgba(255, 255, 255, 0.03);
    border: 2px solid rgba(255, 255, 255, 0.06);
    border-radius: 10px;
    cursor: pointer;
    transition: all 0.25s ease;

    &:hover:not(.disabled) {
      background: rgba(184, 155, 107, 0.12) !important;
      border-color: rgba(184, 155, 107, 0.35) !important;
      transform: translateX(4px);
      box-shadow: 0 4px 16px rgba(184, 155, 107, 0.08);
    }

    &.selected {
      border-color: #b89b6b !important;
      background: rgba(184, 155, 107, 0.15) !important;
      box-shadow: 0 0 0 3px rgba(184, 155, 107, 0.08), 0 4px 16px rgba(184, 155, 107, 0.06);

      &:hover:not(.disabled) {
        background: rgba(184, 155, 107, 0.18) !important;
        border-color: #b89b6b !important;
        transform: translateX(4px);
      }

      .option-label {
        background: #b89b6b !important;
        color: #0d0d0f !important;
      }
    }

    &.correct {
      border-color: #4caf50 !important;
      background: rgba(76, 175, 80, 0.10) !important;

      &:hover:not(.disabled) {
        background: rgba(76, 175, 80, 0.15) !important;
      }

      .option-label {
        background: #4caf50 !important;
        color: #fff !important;
      }
    }

    &.wrong {
      border-color: #f56c6c !important;
      background: rgba(245, 108, 108, 0.10) !important;

      &:hover:not(.disabled) {
        background: rgba(245, 108, 108, 0.15) !important;
      }

      .option-label {
        background: #f56c6c !important;
        color: #fff !important;
      }
    }

    &.disabled {
      cursor: not-allowed;
      opacity: 0.7;
    }

    .option-label {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-width: 28px;
      height: 28px;
      background: rgba(255, 255, 255, 0.06);
      border-radius: 50%;
      font-size: 13px;
      font-weight: 600;
      color: #888;
      flex-shrink: 0;
      transition: all 0.25s ease;
    }

    .option-content {
      flex: 1;
      font-size: 14px;
      color: #ccc;
      line-height: 1.5;
      transition: color 0.25s ease;
    }

    &.selected .option-content {
      color: #eaeaea;
    }

    .option-result {
      font-size: 18px;
      flex-shrink: 0;
    }
  }

  .question-analysis {
    background: rgba(255, 255, 255, 0.02);
    border: 1px solid rgba(255, 255, 255, 0.04);
    border-radius: 8px;
    padding: 12px 16px;
    margin-bottom: 12px;

    .analysis-header {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      font-weight: 500;
      color: #888;
      margin-bottom: 4px;
    }

    .analysis-content {
      font-size: 14px;
      color: #aaa;
      line-height: 1.7;
      padding-left: 4px;
    }
  }

  .question-actions {
    display: flex;
    justify-content: flex-end;

    .el-button--primary {
      background: #b89b6b;
      border: none;
      color: #0d0d0f;
      font-weight: 500;
      border-radius: 6px;

      &:hover {
        background: #c9ae7e;
      }

      &:disabled {
        background: rgba(255, 255, 255, 0.06);
        color: #555;
      }
    }

    .answered-tag {
      display: flex;
      align-items: center;
      gap: 4px;
      font-size: 13px;
      color: #4caf50;
    }
  }
}
</style>