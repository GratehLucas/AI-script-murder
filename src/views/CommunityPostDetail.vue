<template>
  <div class="detail-page">
    <NavBar />

    <main class="main-content">
      <div class="back-bar">
        <el-button text size="small" class="back-btn" @click="goBack">
          ← 返回广场
        </el-button>
      </div>

      <!-- 加载中 -->
      <div v-if="loading" class="loading-state">
        <el-skeleton :rows="5" animated />
      </div>

      <!-- 帖子不存在 -->
      <div v-else-if="!post" class="empty-state">
        <el-empty description="帖子不存在或已被删除">
          <el-button size="small" @click="goBack">返回广场</el-button>
        </el-empty>
      </div>

      <!-- 帖子详情 -->
      <template v-else>
        <div class="post-detail">
          <div class="post-header">
            <el-avatar :size="40" :src="post.avatar">
              {{ post.nickname?.[0] || '?' }}
            </el-avatar>
            <div class="post-user">
              <span class="user-name">{{ post.nickname }}</span>
              <span class="user-time">{{ formatTime(post.createdAt) }}</span>
            </div>
            <el-button
              v-if="post.userId === myUserId"
              text
              type="danger"
              size="small"
              @click="handleDelete"
            >
              删除
            </el-button>
          </div>

          <h1 class="post-title" v-if="post.title">{{ post.title }}</h1>
          <div class="post-content">{{ post.content }}</div>

          <div v-if="post.images" class="post-images">
            <img
              v-for="(img, i) in post.images.split(',')"
              :key="i"
              :src="img.trim()"
              class="post-image"
              @click="previewImage(img.trim())"
            />
          </div>

          <!-- 操作栏（点赞 + 评论数） -->
          <div class="post-actions">
            <button class="action-btn like-btn" :class="{ liked: post.liked }" @click="handleLike">
              <span class="like-icon">{{ post.liked ? '❤️' : '🤍' }}</span>
              <span>{{ post.likes || 0 }}</span>
            </button>
            <span class="action-count">💬 {{ post.comments || 0 }}</span>
          </div>
        </div>

        <!-- 评论区 -->
        <div class="comments-section">
          <div class="comments-title">
            评论 <span class="count">({{ post.comments || 0 }})</span>
          </div>

          <!-- 评论输入 -->
          <div class="comment-input-area">
            <el-input
              v-model="commentContent"
              type="textarea"
              :rows="2"
              placeholder="写下你的评论..."
              maxlength="200"
              resize="none"
            />
            <div class="comment-input-footer">
              <span class="char-count">{{ commentContent.length }}/200</span>
              <el-button
                type="primary"
                size="small"
                :loading="commenting"
                :disabled="!commentContent.trim()"
                @click="handleComment"
              >
                发表评论
              </el-button>
            </div>
          </div>

          <!-- 评论列表 -->
          <div v-if="comments.length === 0 && !loadingComments" class="no-comments">
            暂无评论，来说两句吧
          </div>

          <div v-for="comment in comments" :key="comment.id" class="comment-item">
            <el-avatar :size="32" :src="comment.avatar">
              {{ comment.nickname?.[0] || '?' }}
            </el-avatar>
            <div class="comment-body">
              <div class="comment-top">
                <span class="comment-nickname">{{ comment.nickname }}</span>
                <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
                <el-button
                  v-if="comment.userId === myUserId"
                  text
                  type="danger"
                  size="small"
                  class="comment-delete"
                  @click="handleDeleteComment(comment.id)"
                >
                  删除
                </el-button>
              </div>
              <div class="comment-content">{{ comment.content }}</div>
            </div>
          </div>

          <!-- 评论分页 -->
          <div v-if="commentTotalPages > 1" class="comment-pagination">
            <el-pagination
              v-model:current-page="commentPage"
              :page-size="commentPageSize"
              :total="post.comments || 0"
              layout="prev, pager, next"
              background
              small
              @current-change="loadComments"
            />
          </div>
        </div>
      </template>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import NavBar from '@/components/NavBar.vue'
import { getPostDetail, deletePost, toggleLike, getComments, addComment, deleteComment } from '@/api/community'
import type { PostResp, CommentResp } from '@/api/community'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()

const post = ref<PostResp | null>(null)
const comments = ref<CommentResp[]>([])
const loading = ref(false)
const loadingComments = ref(false)
const commentContent = ref('')
const commenting = ref(false)
const commentPage = ref(1)
const commentPageSize = ref(20)
const commentTotalPages = ref(0)

const myUserId = computed(() => Number(localStorage.getItem('userId') || '0'))

const goBack = () => {
  router.push('/community')
}

const formatTime = (timeStr: string) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(diff / 3600000)
  const days = Math.floor(diff / 86400000)

  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`

  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const min = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${min}`
}

const previewImage = (url: string) => {
  window.open(url, '_blank')
}

const loadPost = async () => {
  const id = Number(route.params.id)
  if (!id) return
  loading.value = true
  try {
    const res: any = await getPostDetail(id)
    if (res.code === 200) {
      post.value = res.data
    }
  } catch (e) {
    console.error('加载帖子失败', e)
    ElMessage.error('加载帖子失败')
  } finally {
    loading.value = false
  }
}

const loadComments = async (page = 1) => {
  const id = Number(route.params.id)
  if (!id) return
  loadingComments.value = true
  try {
    const res: any = await getComments(id, page - 1, commentPageSize.value)
    if (res.code === 200) {
      const data = res.data
      comments.value = data.content || []
      commentTotalPages.value = data.totalPages || 0
    }
  } catch (e) {
    console.error('加载评论失败', e)
  } finally {
    loadingComments.value = false
  }
}

const handleLike = async () => {
  if (!post.value) return
  try {
    const res: any = await toggleLike(post.value.id)
    if (res.code === 200) {
      post.value.liked = res.data.liked
      post.value.likes = res.data.likes
    }
  } catch (e) {
    console.error('点赞失败', e)
  }
}

const handleDelete = async () => {
  if (!post.value) return
  try {
    await ElMessageBox.confirm('确定删除这条动态吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deletePost(post.value.id)
    ElMessage.success('已删除')
    router.push('/community')
  } catch {
    // 取消删除
  }
}

const handleComment = async () => {
  if (!post.value || !commentContent.value.trim()) return
  commenting.value = true
  try {
    const res: any = await addComment(post.value.id, commentContent.value.trim())
    if (res.code === 200) {
      ElMessage.success('评论成功')
      commentContent.value = ''
      post.value.comments = (post.value.comments || 0) + 1
      await loadComments(1)
    }
  } catch (e) {
    console.error('评论失败', e)
    ElMessage.error('评论失败')
  } finally {
    commenting.value = false
  }
}

const handleDeleteComment = async (commentId: number) => {
  try {
    await ElMessageBox.confirm('确定删除这条评论？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteComment(commentId)
    ElMessage.success('已删除')
    if (post.value) {
      post.value.comments = Math.max(0, (post.value.comments || 0) - 1)
    }
    comments.value = comments.value.filter(c => c.id !== commentId)
  } catch {
    // 取消删除
  }
}

onMounted(async () => {
  await loadPost()
  if (route.params.id) {
    await loadComments()
  }
})
</script>

<style scoped lang="scss">
.detail-page {
  min-height: 100vh;
  background: #0d0d0f;
}

.main-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 80px 28px 40px;
}

.back-bar {
  margin-bottom: 20px;

  .back-btn {
    color: #888;
    font-size: 14px;

    &:hover {
      color: #b89b6b;
    }
  }
}

// 帖子详情
.post-detail {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  padding: 28px;
  margin-bottom: 24px;

  .post-header {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 20px;

    .post-user {
      flex: 1;
      display: flex;
      flex-direction: column;
      gap: 1px;

      .user-name {
        font-size: 15px;
        font-weight: 500;
        color: #eaeaea;
      }

      .user-time {
        font-size: 12px;
        color: #555;
      }
    }
  }

  .post-title {
    font-size: 22px;
    font-weight: 600;
    color: #f0f0f0;
    margin-bottom: 14px;
    line-height: 1.4;
  }

  .post-content {
    font-size: 15px;
    line-height: 1.8;
    color: #bbb;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .post-images {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
    margin-top: 20px;

    .post-image {
      max-width: 300px;
      max-height: 300px;
      object-fit: cover;
      border-radius: 10px;
      cursor: pointer;
      border: 1px solid rgba(255, 255, 255, 0.04);
      transition: opacity 0.2s;

      &:hover {
        opacity: 0.85;
      }
    }
  }

  .post-actions {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-top: 20px;
    padding-top: 16px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);

    .action-btn {
      display: flex;
      align-items: center;
      gap: 4px;
      padding: 6px 16px;
      border: none;
      background: rgba(255, 255, 255, 0.03);
      color: #666;
      font-size: 14px;
      cursor: pointer;
      border-radius: 8px;
      transition: all 0.2s;

      &:hover {
        background: rgba(255, 255, 255, 0.06);
      }

      .like-icon {
        font-size: 16px;
      }
    }

    .like-btn.liked {
      color: #e74c3c;
      background: rgba(231, 76, 60, 0.08);
    }

    .action-count {
      color: #666;
      font-size: 14px;
    }
  }
}

// 评论区
.comments-section {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  padding: 28px;

  .comments-title {
    font-size: 16px;
    font-weight: 500;
    color: #eaeaea;
    margin-bottom: 20px;

    .count {
      color: #666;
      font-weight: 400;
    }
  }

  .comment-input-area {
    margin-bottom: 24px;

    :deep(.el-textarea__inner) {
      background: rgba(255, 255, 255, 0.03);
      border: 1px solid rgba(255, 255, 255, 0.06);
      border-radius: 10px;
      color: #eaeaea;
      font-size: 14px;
      box-shadow: none;

      &:focus {
        border-color: #b89b6b;
      }
    }

    .comment-input-footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: 8px;

      .char-count {
        font-size: 12px;
        color: #555;
      }
    }
  }

  .no-comments {
    text-align: center;
    padding: 40px 0;
    color: #555;
    font-size: 14px;
  }

  .comment-item {
    display: flex;
    gap: 12px;
    padding: 16px 0;
    border-bottom: 1px solid rgba(255, 255, 255, 0.03);

    &:last-child {
      border-bottom: none;
    }

    .comment-body {
      flex: 1;
      min-width: 0;

      .comment-top {
        display: flex;
        align-items: center;
        gap: 8px;
        margin-bottom: 6px;

        .comment-nickname {
          font-size: 13px;
          font-weight: 500;
          color: #ccc;
        }

        .comment-time {
          font-size: 11px;
          color: #555;
        }

        .comment-delete {
          margin-left: auto;
          font-size: 11px;
          visibility: hidden;
        }

        &:hover .comment-delete {
          visibility: visible;
        }
      }

      .comment-content {
        font-size: 14px;
        line-height: 1.6;
        color: #aaa;
        white-space: pre-wrap;
        word-break: break-word;
      }
    }
  }

  .comment-pagination {
    display: flex;
    justify-content: center;
    padding-top: 16px;

    :deep(.el-pagination) {
      --el-pagination-bg-color: rgba(255, 255, 255, 0.02);
      --el-pagination-hover-bg-color: rgba(255, 255, 255, 0.04);
      --el-pagination-button-color: #888;
      --el-pagination-button-disabled-color: #444;
      --el-pagination-font-size: 13px;
      --el-pagination-border-radius: 8px;

      .btn-prev,
      .btn-next {
        background: rgba(255, 255, 255, 0.02);
        border: 1px solid rgba(255, 255, 255, 0.04);
        color: #888;
        min-width: 30px;
        height: 30px;
        border-radius: 8px;

        &:hover {
          background: rgba(255, 255, 255, 0.04);
          color: #eaeaea;
        }
      }

      .el-pager li {
        background: rgba(255, 255, 255, 0.02);
        border: 1px solid rgba(255, 255, 255, 0.04);
        color: #888;
        min-width: 30px;
        height: 30px;
        line-height: 30px;
        border-radius: 8px;
        margin: 0 2px;
        font-weight: 400;

        &:hover {
          background: rgba(255, 255, 255, 0.04);
          color: #eaeaea;
        }

        &.is-active {
          background: rgba(184, 155, 107, 0.12);
          border-color: #b89b6b;
          color: #b89b6b;
        }
      }
    }
  }
}

// 状态
.loading-state {
  padding: 60px 0;
}

.empty-state {
  padding: 80px 0;
}
</style>
