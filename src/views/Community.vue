<template>
  <div class="community-page">
    <NavBar />

    <main class="main-content">
      <!-- 顶部标题 -->
      <div class="page-header">
        <h1>广场</h1>
        <p>分享你的剧本杀故事</p>
      </div>

      <!-- 顶部导航 Tabs -->
      <div class="tab-bar">
        <el-button
          :type="activeTab === 'feed' ? 'primary' : 'plain'"
          size="small"
          class="tab-btn"
          @click="activeTab = 'feed'"
        >
          <el-icon><ChatLineSquare /></el-icon>
          交流广场
        </el-button>
        <el-button
          :type="activeTab === 'post' ? 'primary' : 'plain'"
          size="small"
          class="tab-btn"
          @click="activeTab = 'post'"
        >
          <el-icon><EditPen /></el-icon>
          发布帖子
        </el-button>
      </div>

      <!-- ===== 交流广场 ===== -->
      <div v-if="activeTab === 'feed'">
        <!-- 加载中 -->
        <div v-if="loading" class="loading-state">
          <el-skeleton :rows="4" animated />
        </div>

        <!-- 空状态 -->
        <div v-else-if="posts.length === 0" class="empty-state">
          <el-empty description="还没有动态">
            <el-button type="primary" size="small" @click="activeTab = 'post'">去发布</el-button>
          </el-empty>
        </div>

        <!-- 帖子列表 -->
        <template v-else>
          <div v-for="post in posts" :key="post.id" class="post-card" @click="goToDetail(post.id)">
            <div class="card-body">
              <div class="card-top">
                <el-avatar :size="36" :src="post.avatar">
                  {{ post.nickname?.[0] || '?' }}
                </el-avatar>
                <div class="card-user">
                  <span class="user-name">{{ post.nickname }}</span>
                  <span class="user-time">{{ formatTime(post.createdAt) }}</span>
                </div>
                <el-button
                  v-if="post.userId === myUserId"
                  text
                  type="danger"
                  size="small"
                  class="delete-btn"
                  @click.stop="handleDelete(post.id)"
                >
                  删除
                </el-button>
              </div>
              <div class="post-title" v-if="post.title">{{ post.title }}</div>
              <div class="post-content">{{ truncate(post.content, 120) }}</div>
              <div v-if="post.images" class="post-images">
                <img
                  v-for="(img, i) in post.images.split(',')"
                  :key="i"
                  :src="img.trim()"
                  class="post-image"
                  @click.stop="previewImage(img.trim())"
                />
              </div>
              <div class="post-actions" @click.stop>
                <button class="action-btn like-btn" :class="{ liked: post.liked }" @click="handleLike(post)">
                  <span class="like-icon">{{ post.liked ? '❤️' : '🤍' }}</span>
                  <span>{{ post.likes || 0 }}</span>
                </button>
                <button class="action-btn comment-btn" @click="goToDetail(post.id)">
                  <span>💬</span>
                  <span>{{ post.comments || 0 }}</span>
                </button>
              </div>
            </div>
          </div>

          <!-- 分页 -->
          <div v-if="totalPages > 1" class="pagination-wrapper">
            <el-pagination
              v-model:current-page="currentPage"
              :page-size="pageSize"
              :total="totalElements"
              :pager-count="7"
              layout="prev, pager, next"
              background
              small
              @current-change="onPageChange"
            />
          </div>
        </template>
      </div>

      <!-- ===== 发布帖子 ===== -->
      <div v-if="activeTab === 'post'" class="post-form-wrapper">
        <div class="post-form">
          <div class="form-header">
            <el-avatar :size="40" :src="userAvatar">{{ userNickname[0] }}</el-avatar>
            <div>
              <div class="form-nickname">{{ userNickname }}</div>
              <div class="form-tip">分享你的游戏体验</div>
            </div>
          </div>

          <el-input
            v-model="postTitle"
            placeholder="标题（选填）"
            maxlength="100"
            show-word-limit
            class="title-input"
          />

          <div class="content-area">
            <el-input
              v-model="postContent"
              type="textarea"
              :rows="5"
              placeholder="分享你的游戏体验、剧本推荐..."
              maxlength="500"
              show-word-limit
              resize="none"
            />
            <AiExpandButton v-model="postContent" label="社区帖子" />
          </div>

          <div class="image-upload-area">
            <div class="upload-label">配图（可选）</div>
            <div class="upload-wrapper">
              <el-upload
                :auto-upload="false"
                :show-file-list="false"
                accept="image/*"
                :on-change="handleImageSelect"
              >
                <div class="upload-trigger">
                  <el-icon :size="22"><Plus /></el-icon>
                  <span>添加</span>
                </div>
              </el-upload>
              <div v-for="(url, i) in imageUrls" :key="i" class="image-preview-item">
                <img :src="url" class="preview-img" />
                <div class="image-remove" @click="removeImage(i)">
                  <el-icon><Close /></el-icon>
                </div>
              </div>
            </div>
          </div>

          <div class="form-footer">
            <span class="form-hint">写下你想说的</span>
            <el-button
              type="primary"
              :loading="posting"
              :disabled="!postContent.trim()"
              @click="handlePost"
            >
              发布
            </el-button>
          </div>
        </div>
      </div>
    </main>

    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import AiExpandButton from '@/components/AiExpandButton.vue'
import { ChatLineSquare, EditPen, Plus, Close } from '@element-plus/icons-vue'
import { getPosts, createPost, deletePost, toggleLike } from '@/api/community'
import request from '@/api/request'
import type { PostResp } from '@/api/community'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadProps } from 'element-plus'

const router = useRouter()

const activeTab = ref('feed')
const posts = ref<PostResp[]>([])
const postTitle = ref('')
const postContent = ref('')
const posting = ref(false)
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(20)
const totalPages = ref(0)
const totalElements = ref(0)
const imageUrls = ref<string[]>([])
const imageFiles = ref<File[]>([])

const myUserId = computed(() => Number(localStorage.getItem('userId') || '0'))
const userAvatar = computed(() => localStorage.getItem('userAvatar') || '')
const userNickname = computed(() => localStorage.getItem('userNickname') || '我')

const loadPosts = async (page = 1) => {
  loading.value = true
  try {
    const res: any = await getPosts(page - 1, pageSize.value)
    const data = res.data
    posts.value = data.content || []
    currentPage.value = (data.number || 0) + 1
    totalPages.value = data.totalPages || 0
    totalElements.value = data.totalElements || 0
  } catch (e) {
    console.error('加载帖子失败', e)
    ElMessage.error('加载帖子失败')
  } finally {
    loading.value = false
  }
}

const onPageChange = (page: number) => {
  loadPosts(page)
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const handleImageSelect: UploadProps['onChange'] = (uploadFile) => {
  if (uploadFile.raw) {
    imageFiles.value.push(uploadFile.raw)
    const url = URL.createObjectURL(uploadFile.raw)
    imageUrls.value.push(url)
  }
}

const removeImage = (index: number) => {
  URL.revokeObjectURL(imageUrls.value[index])
  imageUrls.value.splice(index, 1)
  imageFiles.value.splice(index, 1)
}

const uploadImages = async (): Promise<string> => {
  if (imageFiles.value.length === 0) return ''
  const urls: string[] = []
  for (const file of imageFiles.value) {
    try {
      const formData = new FormData()
      formData.append('file', file)
      formData.append('type', 'community')
      formData.append('bizId', '0')
      const res = await request.post('/file/image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      urls.push(res.data)
    } catch (e) {
      console.error('图片上传失败', e)
    }
  }
  return urls.join(',')
}

const handlePost = async () => {
  const content = postContent.value.trim()
  if (!content) return
  posting.value = true
  try {
    const images = await uploadImages()
    await createPost(postTitle.value.trim(), content, images || undefined)
    ElMessage.success('发布成功！')
    postTitle.value = ''
    postContent.value = ''
    imageUrls.value.forEach(u => URL.revokeObjectURL(u))
    imageUrls.value = []
    imageFiles.value = []
    activeTab.value = 'feed'
    await loadPosts(1)
  } catch (e) {
    console.error('发布失败', e)
  } finally {
    posting.value = false
  }
}

const handleLike = async (post: PostResp) => {
  try {
    const res: any = await toggleLike(post.id)
    if (res.code === 200) {
      post.liked = res.data.liked
      post.likes = res.data.likes
    }
  } catch (e) {
    console.error('点赞失败', e)
  }
}

const handleDelete = async (id: number) => {
  try {
    await ElMessageBox.confirm('确定删除这条动态吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deletePost(id)
    ElMessage.success('已删除')
    posts.value = posts.value.filter(p => p.id !== id)
    totalElements.value--
  } catch {
    // 取消删除
  }
}

const previewImage = (url: string) => {
  window.open(url, '_blank')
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

const goToDetail = (id: number) => {
  router.push(`/community/post/${id}`)
}

const truncate = (text: string, max: number) => {
  if (!text) return ''
  return text.length > max ? text.slice(0, max) + '...' : text
}

onMounted(async () => {
  await loadPosts(1)
})
</script>

<style scoped lang="scss">
.community-page {
  min-height: 100vh;
  background: #0d0d0f;
  padding-bottom: 80px;
}

.main-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 80px 28px 20px;
}

.page-header {
  margin-bottom: 24px;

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

/* ===== Tab 导航 ===== */
.tab-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 24px;

  .tab-btn {
    border-radius: 20px;
    font-size: 13px;
    padding: 6px 20px;
    height: 34px;
    border-color: rgba(255, 255, 255, 0.06);
    color: #888;
    background: transparent;
    gap: 6px;

    .el-icon {
      font-size: 16px;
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

/* ===== 帖子卡片 ===== */
.post-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  margin-bottom: 16px;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(184, 155, 107, 0.15);
    box-shadow: 0 12px 40px rgba(0, 0, 0, 0.3);
    transform: translateY(-2px);
  }

  .card-body {
    padding: 20px 24px 24px;
  }

  .card-top {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 14px;

    .card-user {
      flex: 1;
      display: flex;
      flex-direction: column;
      gap: 1px;

      .user-name {
        font-size: 14px;
        font-weight: 500;
        color: #eaeaea;
      }

      .user-time {
        font-size: 12px;
        color: #555;
      }
    }

    .delete-btn {
      visibility: hidden;
      font-size: 12px;
    }

    &:hover .delete-btn {
      visibility: visible;
    }
  }

  .post-title {
    font-size: 17px;
    font-weight: 600;
    color: #f0f0f0;
    margin-bottom: 8px;
    line-height: 1.4;
  }

  .post-content {
    font-size: 15px;
    line-height: 1.7;
    color: #bbb;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .post-images {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    margin-top: 14px;

    .post-image {
      width: 100px;
      height: 100px;
      object-fit: cover;
      border-radius: 8px;
      cursor: pointer;
      transition: opacity 0.2s;
      border: 1px solid rgba(255, 255, 255, 0.04);

      &:hover {
        opacity: 0.8;
      }
    }
  }
}

/* ===== 帖子操作栏 ===== */
.post-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.04);

  .action-btn {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 4px 12px;
    border: none;
    background: transparent;
    color: #666;
    font-size: 13px;
    cursor: pointer;
    border-radius: 6px;
    transition: all 0.2s;

    &:hover {
      background: rgba(255, 255, 255, 0.04);
      color: #999;
    }

    .like-icon {
      font-size: 15px;
    }
  }

  .like-btn.liked {
    color: #e74c3c;
  }

  .comment-btn:hover {
    color: #b89b6b;
  }
}

/* ===== 分页 ===== */
.pagination-wrapper {
  display: flex;
  justify-content: center;
  padding: 24px 0 12px;

  :deep(.el-pagination) {
    --el-pagination-bg-color: rgba(255, 255, 255, 0.02);
    --el-pagination-hover-bg-color: rgba(255, 255, 255, 0.04);
    --el-pagination-button-color: #888;
    --el-pagination-button-disabled-color: #444;
    --el-pagination-button-hover-color: #eaeaea;
    --el-pagination-font-size: 13px;
    --el-pagination-border-radius: 8px;

    .btn-prev,
    .btn-next {
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid rgba(255, 255, 255, 0.04);
      color: #888;
      min-width: 32px;
      height: 32px;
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
      min-width: 32px;
      height: 32px;
      line-height: 32px;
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
        font-weight: 500;
      }
    }
  }
}

/* ===== 发布帖子 ===== */
.post-form-wrapper {
  max-width: 700px;
}

.post-form {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 14px;
  padding: 28px;

  .form-header {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 20px;

    .form-nickname {
      font-size: 15px;
      font-weight: 500;
      color: #eaeaea;
    }

    .form-tip {
      font-size: 12px;
      color: #555;
      margin-top: 2px;
    }
  }

  .title-input {
    margin-bottom: 16px;

    :deep(.el-input__wrapper) {
      background: rgba(255, 255, 255, 0.03);
      border: 1px solid rgba(255, 255, 255, 0.06);
      border-radius: 10px;
      box-shadow: none;
      padding: 2px 12px;

      &:hover {
        border-color: rgba(255, 255, 255, 0.12);
      }

      &.is-focus {
        border-color: #b89b6b;
      }
    }

    :deep(.el-input__inner) {
      color: #eaeaea;
      font-size: 14px;

      &::placeholder {
        color: #555;
      }
    }

    :deep(.el-input__count) {
      color: #555;
    }
  }

  .content-area {
    position: relative;

    :deep(.el-textarea__inner) {
      background: rgba(255, 255, 255, 0.03);
      border: 1px solid rgba(255, 255, 255, 0.06);
      border-radius: 10px;
      color: #eaeaea;
      font-size: 14px;
      line-height: 1.6;
      padding: 12px 80px 12px 14px;
      box-shadow: none;

      &:focus {
        border-color: #b89b6b;
      }
    }

    :deep(.el-textarea .el-input__count) {
      background: transparent;
      color: #555;
      font-size: 12px;
    }

    .ai-expand-btn {
      position: absolute;
      right: 10px;
      top: 10px;
    }
  }

  .image-upload-area {
    margin-top: 18px;

    .upload-label {
      font-size: 13px;
      color: #888;
      margin-bottom: 8px;
    }

    .upload-wrapper {
      display: flex;
      gap: 10px;
      flex-wrap: wrap;
    }

    .upload-trigger {
      width: 80px;
      height: 80px;
      border: 2px dashed rgba(255, 255, 255, 0.06);
      border-radius: 10px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 4px;
      cursor: pointer;
      color: #555;
      font-size: 12px;
      transition: all 0.2s;

      &:hover {
        border-color: #b89b6b;
        color: #b89b6b;
      }
    }

    .image-preview-item {
      position: relative;
      width: 80px;
      height: 80px;

      .preview-img {
        width: 100%;
        height: 100%;
        object-fit: cover;
        border-radius: 10px;
        border: 1px solid rgba(255, 255, 255, 0.04);
      }

      .image-remove {
        position: absolute;
        top: -6px;
        right: -6px;
        width: 18px;
        height: 18px;
        background: #e74c3c;
        border-radius: 50%;
        display: flex;
        align-items: center;
        justify-content: center;
        cursor: pointer;
        color: #fff;
        font-size: 12px;

        .el-icon {
          font-size: 12px;
        }
      }
    }
  }

  .form-footer {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 20px;

    .form-hint {
      font-size: 13px;
      color: #555;
    }
  }
}

/* ===== 加载 & 空状态 ===== */
.loading-state {
  padding: 40px 0;
}

.empty-state {
  padding: 60px 0;
}
</style>
