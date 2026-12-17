<template>
  <div class="register-page">
    <div class="register-card">
      <div class="brand-area">
        <span class="logo">虚境书案</span>
        <p class="sub">加入无限流冒险</p>
        <div class="line"></div>
        <p class="desc">注册即送 100 积分，解锁你的第一个剧本。</p>
        <div class="features">
          <span class="tag">AI 动态生成</span>
          <span class="tag">永不重复</span>
          <span class="tag">单人成局</span>
        </div>
      </div>

      <div class="form-area">
        <h2>加入虚境书案</h2>
        <p class="hint">开启你的无限流冒险</p>

        <el-form :model="form" @submit.prevent="handleRegister" label-position="top">
          <el-form-item label="用户名" required>
            <el-input
              v-model="form.username"
              placeholder="请设置用户名（登录用）"
              prefix-icon="User"
              size="large"
              clearable
              maxlength="50"
            />
            <span class="field-hint">4-20位字母或数字</span>
          </el-form-item>

          <el-form-item label="昵称">
            <el-input
              v-model="form.nickname"
              placeholder="请设置昵称（不填则使用用户名）"
              prefix-icon="UserFilled"
              size="large"
              clearable
              maxlength="50"
            />
            <span class="field-hint">不填默认使用用户名</span>
          </el-form-item>

          <el-form-item label="密码" required>
            <el-input
              v-model="form.password"
              :type="showPassword ? 'text' : 'password'"
              placeholder="请设置密码（不少于6位）"
              prefix-icon="Lock"
              size="large"
              maxlength="100"
            >
              <template #suffix>
                <span class="pwd-toggle" @click="showPassword = !showPassword">
                  <el-icon><View v-if="showPassword" /><Hide v-else /></el-icon>
                </span>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="确认密码" required>
            <el-input
              v-model="form.confirmPassword"
              :type="showConfirmPwd ? 'text' : 'password'"
              placeholder="请再次输入密码"
              prefix-icon="Lock"
              size="large"
            >
              <template #suffix>
                <span class="pwd-toggle" @click="showConfirmPwd = !showConfirmPwd">
                  <el-icon><View v-if="showConfirmPwd" /><Hide v-else /></el-icon>
                </span>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="邮箱" required>
            <el-input
              v-model="form.email"
              placeholder="请输入邮箱（用于接收验证码）"
              prefix-icon="Message"
              size="large"
              maxlength="100"
              clearable
            />
            <span class="field-hint">用于接收注册验证码</span>
          </el-form-item>

          <el-form-item label="验证码" required>
            <div class="code-input-group">
              <el-input
                v-model="form.code"
                placeholder="请输入邮箱验证码"
                prefix-icon="Key"
                size="large"
                maxlength="4"
                clearable
              />
              <el-button
                :disabled="codeCountdown > 0"
                size="large"
                class="code-btn"
                @click="sendCodeHandler"
              >
                {{ codeCountdown > 0 ? `${codeCountdown}s` : '获取验证码' }}
              </el-button>
            </div>
            <span class="field-hint">4位验证码，5分钟内有效</span>
          </el-form-item>

          <el-form-item label="手机号">
            <el-input
              v-model="form.phone"
              placeholder="请输入手机号（选填）"
              prefix-icon="Phone"
              size="large"
              maxlength="20"
              clearable
            />
          </el-form-item>

          <el-form-item label="性别">
            <el-radio-group v-model="form.gender" size="large">
              <el-radio :value="0">保密</el-radio>
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item>
            <el-checkbox v-model="form.agreed" size="large">
              我已阅读并同意 <a href="#" style="color: #b89b6b; text-decoration: none;">《用户协议》</a>
            </el-checkbox>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              native-type="submit"
              :loading="loading"
              size="large"
              class="btn-register"
            >
              {{ loading ? '注册中...' : '注 册' }}
            </el-button>
          </el-form-item>
        </el-form>

        <p class="footer-link">
          已有账号？<router-link to="/login">去登录</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { View, Hide } from '@element-plus/icons-vue'
import { register, sendCode } from '@/api/auth'

const router = useRouter()

const form = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  phone: '',
  email: '',
  gender: 0,
  agreed: false,
  code: ''
})

const loading = ref(false)
const showPassword = ref(false)
const showConfirmPwd = ref(false)
const codeCountdown = ref(0)
let countdownTimer: number | null = null

// 发送验证码
const sendCodeHandler = async () => {
  if (!form.email || !/^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/.test(form.email)) {
    ElMessage.warning('请先填写正确的邮箱地址')
    return
  }

  try {
    await sendCode({ username: form.email })
    ElMessage.success('验证码已发送到您的邮箱，请查收')
    
    codeCountdown.value = 60
    if (countdownTimer) {
      clearInterval(countdownTimer)
    }
    countdownTimer = window.setInterval(() => {
      codeCountdown.value--
      if (codeCountdown.value <= 0) {
        clearInterval(countdownTimer!)
        countdownTimer = null
      }
    }, 1000)
    
  } catch (err: any) {
    const msg = err?.msg || err?.message || '发送验证码失败，请稍后重试'
    ElMessage.error(msg)
  }
}

// 注册
const handleRegister = async () => {
  if (!form.username.trim() || form.username.length < 4) {
    ElMessage.warning('用户名至少4位')
    return
  }
  if (!/^[a-zA-Z0-9_]{4,20}$/.test(form.username)) {
    ElMessage.warning('用户名仅支持字母、数字、下划线，4-20位')
    return
  }

  if (!form.password || form.password.length < 6) {
    ElMessage.warning('密码不少于6位')
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.warning('两次密码输入不一致')
    return
  }

  if (!form.email || !/^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/.test(form.email)) {
    ElMessage.warning('请输入正确的邮箱地址')
    return
  }

  if (form.phone && !/^1[3-9]\d{9}$/.test(form.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }

  if (!form.code || form.code.length !== 4) {
    ElMessage.warning('请输入4位验证码')
    return
  }

  if (!form.agreed) {
    ElMessage.warning('请先阅读并同意用户协议')
    return
  }

  loading.value = true

  try {
    const result:any = await register({
      username: form.username,
      password: form.password,
      nickname: form.nickname || form.username,
      phone: form.phone || null,
      email: form.email,
      gender: form.gender,
      code: form.code
    }) 

    if (result.code === 200) {
      ElMessage.success(result.msg || '注册成功！请登录')
      router.push('/login')
    } else {
      ElMessage.error(result.msg || '注册失败')
    }

  } catch (err: any) {
    ElMessage.error(err?.msg || err?.message || '注册失败')
  } finally {
    loading.value = false
  }
}

// 组件卸载时清理定时器
onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
})
</script>

<style scoped lang="scss">
/* ... 样式保持不变 ... */
.register-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #0a0a0f;
  padding: 20px;
}

.register-card {
  display: flex;
  width: 100%;
  max-width: 920px;
  min-height: 440px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
}

.brand-area {
  flex: 1.1;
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
  flex: 2;
  padding: 28px 40px;
  overflow-y: auto;
  max-height: 660px;

  h2 {
    font-size: 24px;
    font-weight: 500;
    color: #eaeaea;
    margin-bottom: 2px;
  }

  .hint {
    font-size: 14px;
    color: #666;
    margin-bottom: 18px;
  }

  .field-hint {
    font-size: 12px;
    color: #444;
    display: block;
    margin-top: 4px;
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

.code-input-group {
  display: flex;
  gap: 12px;

  .el-input {
    flex: 1;
  }

  .code-btn {
    flex-shrink: 0;
    background: rgba(184, 155, 107, 0.12);
    border: 1px solid rgba(184, 155, 107, 0.15);
    color: #b89b6b;
    border-radius: 10px;
    padding: 0 20px;

    &:hover:not(:disabled) {
      background: rgba(184, 155, 107, 0.2);
    }

    &:disabled {
      color: #555;
      border-color: rgba(255, 255, 255, 0.06);
      cursor: not-allowed;
    }
  }
}

.btn-register {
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

.footer-link {
  text-align: center;
  margin-top: 14px;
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

:deep(.el-form-item__label) {
  color: #aaa !important;
  font-weight: 400 !important;
}

:deep(.el-radio) {
  .el-radio__label {
    color: #aaa !important;
  }
}

:deep(.el-checkbox) {
  .el-checkbox__label {
    color: #888 !important;
  }
}

@media (max-width: 768px) {
  .register-card {
    flex-direction: column;
    min-height: auto;
  }

  .brand-area {
    border-right: none;
    border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    padding: 28px 24px;

    .desc {
      max-width: 100%;
    }
  }

  .form-area {
    padding: 20px 18px;
    max-height: none;
  }

  .code-input-group {
    flex-direction: column;

    .code-btn {
      width: 100%;
      padding: 12px;
    }
  }
}
</style>