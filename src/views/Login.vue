<template>
  <div class="login-page">
    <div class="login-card">
      <!-- 品牌区 -->
      <div class="brand-area">
        <span class="logo">虚境书案</span>
        <p class="sub">AI-驱动-无限流-剧本杀</p>
        <div class="line"></div>
        <p class="desc">每一次选择，都是全新的故事。<br>开启永不重复的冒险。</p>
        <div class="features">
          <span class="tag">AI 动态生成</span>
          <span class="tag">永不重复</span>
          <span class="tag">单人成局</span>
        </div>
      </div>

      <!-- 表单区 -->
      <div class="form-area">
        <h2>欢迎回来</h2>
        <p class="hint">登录继续你的冒险</p>

        <el-form :model="form" @submit.prevent="handleLogin">
          <el-form-item>
            <el-input v-model="form.username" placeholder="请输入用户名" prefix-icon="User" size="large" clearable />
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" :type="showPassword ? 'text' : 'password'" placeholder="请输入密码"
              prefix-icon="Lock" size="large">
              <template #suffix>
                <span class="pwd-toggle" @click="showPassword = !showPassword">
                  <el-icon>
                    <View v-if="showPassword" />
                    <Hide v-else />
                  </el-icon>
                </span>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" native-type="submit" :loading="loading" size="large" class="btn-login">
              {{ loading ? '登录中...' : '开始冒险' }}
            </el-button>
          </el-form-item>
        </el-form>

        <div class="divider-line"><span>或</span></div>

        <el-button class="btn-guest" @click="handleGuestLogin" :loading="loading" size="large">
          游客体验
        </el-button>

        <p class="footer-link">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { View, Hide } from '@element-plus/icons-vue'
import { login, guestLogin } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import { getUserProfile } from '@/api/user'

const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  username: '',
  password: ''
})

const loading = ref(false)
const showPassword = ref(false)

const handleLogin = async () => {
  if (!form.username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!form.password || form.password.length < 6) {
    ElMessage.warning('密码不能少于6位')
    return
  }

  loading.value = true

    try {
    const res = await login({
      username: form.username,
      password: form.password
    })

    const data = res.data

    // 1. 存储 token
    if (data.refreshToken) {
      localStorage.setItem('token', data.refreshToken)
    }

    // ✅ 2. 从登录响应里先拿 userId 存起来（此时 localStorage 有 userId 了）
    const loginUserInfo = data
    if (loginUserInfo.userId) {
      localStorage.setItem('userId', String(loginUserInfo.userId))
    }

    // ✅ 3. 现在 request.ts 拦截器能拿到 userId 了，再调 getUserProfile
    const profileRes = await getUserProfile()
    const userInfo = (profileRes as any).data || profileRes

    // 4. 存储用户信息
    const userInfoObj = {
      userId: userInfo.userId,
      username: userInfo.username || '',
      nickname: userInfo.nickname || userInfo.username || '用户',
      avatar: userInfo.avatar || null,
      phone: userInfo.phone || null,
      email: userInfo.email || null,
      gender: userInfo.gender ?? 0,
      user_type: userInfo.userType ?? 1,
      status: userInfo.status ?? 1,
      balance: userInfo.balance ?? '0',
      play_count: userInfo.playCount ?? 0,
      create_time: userInfo.createTime || new Date().toISOString(),
      role_names: userInfo.roleNames || []
    }

    localStorage.setItem('userInfo', JSON.stringify(userInfoObj))
    if (userInfoObj.userId) {
      localStorage.setItem('userId', String(userInfoObj.userId))
    }

    userStore.setUserInfo(userInfoObj)

    ElMessage.success('登录成功')
    router.push('/')
  } catch (err: any) {
    ElMessage.error(err?.msg || err?.message || '登录失败')
  } finally {
    loading.value = false
  }
}

const handleGuestLogin = async () => {
  loading.value = true

  try {
    const res = await guestLogin()
    const data = res.data
    const userInfo = data

    localStorage.setItem('token', data.refreshToken || '')

    // ✅ 存 userId
    if (userInfo.userId) {
      localStorage.setItem('userId', String(userInfo.userId))
    }

    const userInfoObj = {
      userId: userInfo.userId || Date.now(),
      username: userInfo.username || '游客',
      nickname: userInfo.nickname || userInfo.username || '游客',
      avatar: userInfo.avatar || null,
      phone: userInfo.phone || null,
      email: userInfo.email || null,
      gender: userInfo.gender ?? 0,
      user_type: userInfo.userType ?? 1,
      status: userInfo.status ?? 1,
      balance: userInfo.balance ?? '50',
      play_count: userInfo.playCount ?? 0,
      create_time: userInfo.createTime || new Date().toISOString(),
      role_names: userInfo.role_names || []
    }

    localStorage.setItem('userInfo', JSON.stringify(userInfoObj))
    if (userInfoObj.userId) {
      localStorage.setItem('userId', String(userInfoObj.userId))
    }

    userStore.setUserInfo(userInfoObj)

    ElMessage.success('欢迎体验')
    router.push('/')
  } catch (err: any) {
    ElMessage.error(err.message || '游客登录失败')
  } finally {
    loading.value = false
  }
}

</script>

<style scoped lang="scss">
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #0a0a0f;
  padding: 20px;
}

.login-card {
  display: flex;
  width: 100%;
  max-width: 880px;
  min-height: 440px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
}

.brand-area {
  flex: 1;
  padding: 48px 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: linear-gradient(135deg, rgba(184, 155, 107, 0.04) 0%, transparent 60%);
  border-right: 1px solid rgba(255, 255, 255, 0.04);

  .logo {
    font-size: 36px;
    font-weight: 600;
    color: #b89b6b;
    letter-spacing: 6px;
    margin-bottom: 4px;
  }

  .sub {
    font-size: 14px;
    color: #888;
    letter-spacing: 2px;
  }

  .line {
    width: 36px;
    height: 2px;
    background: rgba(184, 155, 107, 0.3);
    margin: 18px 0 12px;
    border-radius: 2px;
  }

  .desc {
    font-size: 13px;
    color: #666;
    line-height: 1.7;
    max-width: 260px;
  }

  .features {
    display: flex;
    gap: 10px;
    margin-top: 16px;
    flex-wrap: wrap;

    .tag {
      font-size: 11px;
      color: #666;
      background: rgba(255, 255, 255, 0.04);
      padding: 3px 14px;
      border-radius: 20px;
      border: 1px solid rgba(255, 255, 255, 0.04);
      letter-spacing: 1px;
    }
  }
}

.form-area {
  flex: 1;
  padding: 48px 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;

  h2 {
    font-size: 24px;
    font-weight: 500;
    color: #eaeaea;
    margin-bottom: 2px;
  }

  .hint {
    font-size: 14px;
    color: #666;
    margin-bottom: 24px;
  }
}

.pwd-toggle {
  cursor: pointer;
  color: #555;
  display: flex;
  align-items: center;
  padding: 0 4px;
  transition: color 0.2s;

  &:hover {
    color: #aaa;
  }
}

.btn-login {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 500;
  background: #b89b6b;
  border: none;
  border-radius: 10px;
  color: #0a0a0f;
  letter-spacing: 2px;

  &:hover {
    background: #c9ae7e;
  }
}

.btn-guest {
  width: 100%;
  height: 44px;
  font-size: 14px;
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.06);
  color: #888;
  border-radius: 10px;

  &:hover {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.12);
  }
}

.divider-line {
  display: flex;
  align-items: center;
  margin: 18px 0;

  &::before,
  &::after {
    content: '';
    flex: 1;
    height: 1px;
    background: rgba(255, 255, 255, 0.05);
  }

  span {
    padding: 0 16px;
    color: #444;
    font-size: 12px;
    letter-spacing: 2px;
  }
}

.footer-link {
  text-align: center;
  margin-top: 18px;
  font-size: 14px;
  color: #666;

  a {
    color: #b89b6b;
    text-decoration: none;
    font-weight: 500;
    margin-left: 4px;

    &:hover {
      text-decoration: underline;
    }
  }
}

@media (max-width: 700px) {
  .login-card {
    flex-direction: column;
    min-height: auto;
  }

  .brand-area {
    border-right: none;
    border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    padding: 32px 28px;

    .desc {
      max-width: 100%;
    }
  }

  .form-area {
    padding: 32px 28px;
  }
}
</style>
