<template>
    <div class="profile-page">
        <NavBar />

        <main class="main-content">
            <!-- 用户信息卡片 -->
            <div class="profile-card">
                <div class="profile-header">
                    <div class="avatar-wrapper">
                        <el-avatar :size="80" :src="userInfo.avatar || ''">
                            {{ userInfo.nickname?.charAt(0) || userInfo.username?.charAt(0) || 'U' }}
                        </el-avatar>
                        <el-upload class="avatar-upload" :show-file-list="false" :before-upload="beforeAvatarUpload"
                            :http-request="customUpload">
                            <el-button size="small" circle class="upload-btn">
                                <el-icon>
                                    <Camera />
                                </el-icon>
                            </el-button>
                        </el-upload>
                    </div>
                    <div class="user-info">
                        <div class="name-row">
                            <h2>{{ userInfo.nickname || userInfo.username }}</h2>
                            <el-tag size="small" type="warning" v-if="userInfo.user_type === 3">管理员</el-tag>
                            <el-tag size="small" type="info" v-else-if="userInfo.user_type === 2">主持人</el-tag>
                            <el-tag size="small" v-else>玩家</el-tag>
                        </div>
                        <p class="username">@{{ userInfo.username }}</p>
                        <div class="status-row">
                            <span class="status-dot" :class="{ active: userInfo.status === 1 }"></span>
                            <span class="status-text">{{ userInfo.status === 1 ? '正常' : '已禁用' }}</span>
                        </div>
                    </div>
                    <el-button class="edit-btn" plain @click="showEditDialog = true">
                        <el-icon>
                            <Edit />
                        </el-icon>
                        编辑资料
                    </el-button>
                </div>

                <!-- 统计数据 -->
                <div class="stats-row">
                    <div class="stat-item">
                        <span class="stat-number">{{ userInfo.play_count || 99 }}</span>
                        <span class="stat-label">游玩次数</span>
                    </div>
                    <div class="stat-divider"></div>
                    <div class="stat-item">
                        <span class="stat-number">{{ userInfo.balance || '0' }}</span>
                        <span class="stat-label">我的积分</span>
                    </div>
                    <div class="stat-divider"></div>
                    <div class="stat-item">
                        <span class="stat-number">{{ userInfo.role_names?.length || 0 }}</span>
                        <span class="stat-label">权限角色</span>
                    </div>
                </div>

                <!-- 基本信息 -->
                <div class="info-grid">
                    <div class="info-item">
                        <span class="info-label">用户ID</span>
                        <span class="info-value">{{ userInfo.user_id }}</span>
                    </div>
                    <div class="info-item">
                        <span class="info-label">用户名</span>
                        <span class="info-value">{{ userInfo.username }}</span>
                    </div>
                    <div class="info-item">
                        <span class="info-label">昵称</span>
                        <span class="info-value">{{ userInfo.nickname || '未设置' }}</span>
                    </div>
                    <div class="info-item">
                        <span class="info-label">手机号</span>
                        <span class="info-value">{{ userInfo.phone || '未绑定' }}</span>
                    </div>
                    <div class="info-item">
                        <span class="info-label">邮箱</span>
                        <span class="info-value">{{ userInfo.email || '未绑定' }}</span>
                    </div>
                    <div class="info-item">
                        <span class="info-label">性别</span>
                        <span class="info-value">{{ ['未知', '男', '女'][userInfo.gender] || '未知' }}</span>
                    </div>
                    <div class="info-item">
                        <span class="info-label">注册时间</span>
                        <span class="info-value">{{ formatDate(userInfo.create_time) }}</span>
                    </div>
                    <div class="info-item">
                        <span class="info-label">用户类型</span>
                        <span class="info-value">
                            <el-tag v-if="userInfo.user_type === 3" type="danger" size="small">
                                管理员
                            </el-tag>
                            <el-tag v-else-if="userInfo.user_type === 2" type="warning" size="small">
                                主持人
                            </el-tag>
                            <el-tag v-else type="info" size="small">
                                普通玩家
                            </el-tag>
                        </span>
                    </div>
                </div>
            </div>

            <!-- 功能菜单 -->
            <div class="menu-grid">
                <div class="menu-item" @click="goToMyScripts">
                    <div class="menu-icon" style="background: rgba(184,155,107,0.12);">
                        <el-icon color="#b89b6b">
                            <Document />
                        </el-icon>
                    </div>
                    <span>我的剧本</span>
                    <el-icon class="arrow">
                        <ArrowRight />
                    </el-icon>
                </div>
                <div class="menu-item" @click="$router.push('/rooms')">
                    <div class="menu-icon" style="background: rgba(74,158,255,0.12);">
                        <el-icon color="#4a9eff">
                            <House />
                        </el-icon>
                    </div>
                    <span>我的房间</span>
                    <el-icon class="arrow">
                        <ArrowRight />
                    </el-icon>
                </div>
                <div class="menu-item" @click="$router.push('/creator')">
                    <div class="menu-icon" style="background: rgba(168,85,247,0.12);">
                        <el-icon color="#a855f7">
                            <EditPen />
                        </el-icon>
                    </div>
                    <span>创作者工作台</span>
                    <el-icon class="arrow">
                        <ArrowRight />
                    </el-icon>
                </div>
                <div class="menu-item" @click="$router.push('/points')">
                    <div class="menu-icon" style="background: rgba(245,166,35,0.12);">
                        <el-icon color="#f5a623">
                            <Coin />
                        </el-icon>
                    </div>
                    <span>积分中心</span>
                    <el-icon class="arrow">
                        <ArrowRight />
                    </el-icon>
                </div>
                <div class="menu-item" @click="$router.push('/settings')">
                    <div class="menu-icon" style="background: rgba(255,255,255,0.04);">
                        <el-icon color="#888">
                            <Setting />
                        </el-icon>
                    </div>
                    <span>设置</span>
                    <el-icon class="arrow">
                        <ArrowRight />
                    </el-icon>
                </div>
                <div class="menu-item logout" @click="handleLogout">
                    <div class="menu-icon" style="background: rgba(229,9,20,0.1);">
                        <el-icon color="#e50914">
                            <SwitchButton />
                        </el-icon>
                    </div>
                    <span style="color: #e50914;">退出登录</span>
                    <el-icon class="arrow" color="#e50914">
                        <ArrowRight />
                    </el-icon>
                </div>
            </div>
        </main>

        <BottomNav />

        <!-- ============================================================ -->
        <!-- 编辑资料弹窗 -->
        <!-- ============================================================ -->
        <el-dialog v-model="showEditDialog" title="编辑资料" width="460px" :close-on-click-modal="false"
            class="edit-dialog">
            <el-form :model="editForm" label-position="top">
                <el-form-item label="昵称">
                    <el-input v-model="editForm.nickname" placeholder="请输入昵称" maxlength="50" />
                </el-form-item>
                <el-form-item label="手机号">
                    <el-input v-model="editForm.phone" placeholder="请输入手机号" maxlength="20" />
                </el-form-item>
                <el-form-item label="邮箱">
                    <el-input v-model="editForm.email" placeholder="请输入邮箱" maxlength="100" />
                </el-form-item>
                <el-form-item label="性别">
                    <el-radio-group v-model="editForm.gender">
                        <el-radio :label="0">保密</el-radio>
                        <el-radio :label="1">男</el-radio>
                        <el-radio :label="2">女</el-radio>
                    </el-radio-group>
                </el-form-item>
            </el-form>
            <template #footer>
                <el-button @click="showEditDialog = false">取消</el-button>
                <el-button type="primary" @click="handleSaveProfile" class="btn-save">
                    保存修改
                </el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
    Document, House, EditPen, Coin, Setting, SwitchButton,
    Edit, Camera, ArrowRight
} from '@element-plus/icons-vue'
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import { getUserProfile, updateUserProfile, uploadAvatar } from '@/api/user'


const router = useRouter()


// ================================================================
// 类型定义（对齐 sys_user + sys_user_role）
// ================================================================
interface UserInfo {
    user_id: number
    username: string
    nickname: string | null
    avatar: string | null
    phone: string | null
    email: string | null
    gender: 0 | 1 | 2
    user_type: 1 | 2 | 3
    status: 0 | 1
    balance: string | number
    play_count: number
    create_time: string
    role_names?: string[]  // 从 sys_user_role 关联查询
}

// ================================================================
// 状态
// ================================================================
const userInfo = ref<UserInfo>({
    user_id: 0,
    username: '',
    nickname: '',
    avatar: null,
    phone: null,
    email: null,
    gender: 0,
    user_type: 1,
    status: 1,
    balance: '0.00',
    play_count: 0,
    create_time: '',
    role_names: []
})

const showEditDialog = ref(false)
const editForm = reactive({
    nickname: '',
    phone: '',
    email: '',
    gender: 0
})

// ================================================================
// 获取用户信息（从 localStorage 或后端）
// ================================================================
const loadUserInfo = async () => {
    try {
        const res = await getUserProfile() as any
        const data = res.data || res

        // ✅ 后端返回的是驼峰命名：userId, username, userType 等
        userInfo.value = {
            user_id: data.userId || data.user_id,           // 兼容两种写法
            username: data.username || '',
            nickname: data.nickname || null,
            avatar: data.avatar || null,
            phone: data.phone || null,
            email: data.email || null,
            gender: data.gender ?? 0,
            user_type: data.userType ?? data.user_type ?? 1,  // ✅ 关键：后端是 userType
            status: data.status ?? 1,
            balance: data.balance ?? '0',
            play_count: data.playCount ?? data.play_count ?? 0,
            create_time: data.createTime || data.create_time || '',
            role_names: data.roleNames || data.role_names || []
        }

        // 同步编辑表单
        editForm.nickname = userInfo.value.nickname || ''
        editForm.phone = userInfo.value.phone || ''
        editForm.email = userInfo.value.email || ''
        editForm.gender = userInfo.value.gender

        // 更新 localStorage 缓存
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))

    } catch (error) {
        console.error('加载用户信息失败:', error)

        // 接口失败时，从 localStorage 读取缓存
        const stored = localStorage.getItem('userInfo')
        if (stored) {
            try {
                const parsed = JSON.parse(stored)
                userInfo.value = { ...userInfo.value, ...parsed }
                editForm.nickname = userInfo.value.nickname || ''
                editForm.phone = userInfo.value.phone || ''
                editForm.email = userInfo.value.email || ''
                editForm.gender = userInfo.value.gender
            } catch (e) {
                console.error('解析本地用户信息失败', e)
            }
        }
    }
}

// ================================================================
// 头像上传
// ================================================================
const beforeAvatarUpload = (file: File) => {
    const isImage = file.type.startsWith('image/')
    const isLt2M = file.size / 1024 / 1024 < 2
    if (!isImage) {
        ElMessage.warning('只能上传图片文件')
        return false
    }
    if (!isLt2M) {
        ElMessage.warning('图片大小不能超过 2MB')
        return false
    }
    return true
}

// const handleAvatarSuccess = (res: any) => {
//     if (res?.code === 200) {
//         // ✅ 后端返回的 data 就是头像 URL
//         userInfo.value.avatar = res.data || ''
//         updateLocalStorage('avatar', res.data || '')
//         ElMessage.success('头像更新成功')
//     } else {
//         ElMessage.error(res?.msg || '头像上传失败')
//     }
// }

// ================================================================
// 自定义上传
// ================================================================
const customUpload = async (options: any) => {
    const { file, onSuccess } = options
    try {
        const res: any = await uploadAvatar(file)
        console.log('完整响应:', res)

        onSuccess(res)

        if (res.code === 200) {
            const avatarUrl = res.data || ''
            await updateUserProfile({ avatar: avatarUrl })
            userInfo.value.avatar = avatarUrl
            updateLocalStorage('avatar', avatarUrl)
            ElMessage.success('头像更新成功')
        } else {
            ElMessage.error(res.msg || '上传失败')
        }
    } catch (error: any) {
        ElMessage.error(error.message || '上传失败')
    }
}
// ================================================================
// 保存资料
// ================================================================
const handleSaveProfile = async () => {
    try {
        await updateUserProfile({
            nickname: editForm.nickname,
            phone: editForm.phone,
            email: editForm.email,
            gender: editForm.gender
        })
        userInfo.value.nickname = editForm.nickname || null
        userInfo.value.phone = editForm.phone || null
        userInfo.value.email = editForm.email || null
        userInfo.value.gender = editForm.gender as 0 | 1 | 2
        const stored = JSON.parse(localStorage.getItem('userInfo') || '{}')
        Object.assign(stored, {
            nickname: userInfo.value.nickname,
            phone: userInfo.value.phone,
            email: userInfo.value.email,
            gender: userInfo.value.gender
        })
        localStorage.setItem('userInfo', JSON.stringify(stored))
        showEditDialog.value = false
        ElMessage.success('资料更新成功')
    } catch (error: any) {
        ElMessage.error(error?.msg || error?.message || '资料更新失败')
    }
}

// ================================================================
// 辅助函数
// ================================================================
const updateLocalStorage = (key: string, value: any) => {
    try {
        const stored = localStorage.getItem('userInfo')
        if (stored) {
            const parsed = JSON.parse(stored)
            parsed[key] = value
            localStorage.setItem('userInfo', JSON.stringify(parsed))
        }
    } catch (e) {
        console.error('更新本地存储失败', e)
    }
}

const formatDate = (dateStr: string) => {
    if (!dateStr) return '未知'
    const date = new Date(dateStr)
    return date.toLocaleDateString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit'
    })
}

// ================================================================
// 退出登录
// ================================================================
const handleLogout = () => {
    ElMessageBox.confirm(
        '确定要退出登录吗？',
        '提示',
        {
            confirmButtonText: '确定退出',
            cancelButtonText: '取消',
            type: 'warning'
        }
    ).then(() => {
        localStorage.removeItem('token')
        localStorage.removeItem('userId')
        localStorage.removeItem('userInfo')
        window.location.href = '/login'
    }).catch(() => { })
}

// 跳转到我的剧本页面
const goToMyScripts = () => {
    router.push({
        path: '/creator',
        query: { tab: 'my' }
    })
}

// ================================================================
// 生命周期
// ================================================================
onMounted(() => {
    loadUserInfo()
})
</script>

<style scoped lang="scss">
.profile-page {
    min-height: 100vh;
    background: #0d0d0f;
    padding-bottom: 80px;
}

.main-content {
    max-width: 800px;
    margin: 0 auto;
    padding: 80px 24px 20px;
}

// ================================================================
// 用户信息卡片
// ================================================================
.profile-card {
    background: rgba(255, 255, 255, 0.02);
    border: 1px solid rgba(255, 255, 255, 0.04);
    border-radius: 16px;
    padding: 32px 32px 28px;
    margin-bottom: 24px;
}

.profile-header {
    display: flex;
    align-items: center;
    gap: 20px;

    .avatar-wrapper {
        position: relative;
        flex-shrink: 0;

        .avatar-upload {
            position: absolute;
            bottom: -4px;
            right: -4px;

            .upload-btn {
                width: 28px;
                height: 28px;
                border-radius: 50%;
                background: rgba(255, 255, 255, 0.06);
                border: 1px solid rgba(255, 255, 255, 0.08);
                color: #888;
                padding: 0;
                display: flex;
                align-items: center;
                justify-content: center;

                &:hover {
                    background: rgba(255, 255, 255, 0.1);
                    color: #eaeaea;
                }
            }
        }
    }

    .user-info {
        flex: 1;

        .name-row {
            display: flex;
            align-items: center;
            gap: 10px;

            h2 {
                font-size: 22px;
                font-weight: 600;
                color: #eaeaea;
                margin: 0;
            }
        }

        .username {
            font-size: 14px;
            color: #666;
            margin: 2px 0 4px;
        }

        .status-row {
            display: flex;
            align-items: center;
            gap: 6px;

            .status-dot {
                width: 6px;
                height: 6px;
                border-radius: 50%;
                background: #666;

                &.active {
                    background: #4caf50;
                }
            }

            .status-text {
                font-size: 12px;
                color: #666;
            }
        }
    }

    .edit-btn {
        flex-shrink: 0;
        border-radius: 8px;
        border-color: rgba(255, 255, 255, 0.06);
        color: #888;

        &:hover {
            border-color: #b89b6b;
            color: #b89b6b;
        }
    }
}

// ================================================================
// 统计数据
// ================================================================
.stats-row {
    display: flex;
    align-items: center;
    justify-content: space-around;
    margin-top: 24px;
    padding-top: 20px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);

    .stat-item {
        display: flex;
        flex-direction: column;
        align-items: center;

        .stat-number {
            font-size: 24px;
            font-weight: 600;
            color: #b89b6b;
        }

        .stat-label {
            font-size: 13px;
            color: #666;
            margin-top: 2px;
        }
    }

    .stat-divider {
        width: 1px;
        height: 32px;
        background: rgba(255, 255, 255, 0.04);
    }
}

// ================================================================
// 基本信息网格
// ================================================================
.info-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 4px 32px;
    margin-top: 20px;
    padding-top: 18px;
    border-top: 1px solid rgba(255, 255, 255, 0.04);

    .info-item {
        display: flex;
        justify-content: space-between;
        padding: 8px 0;
        border-bottom: 1px solid rgba(255, 255, 255, 0.02);

        .info-label {
            font-size: 14px;
            color: #666;
        }

        .info-value {
            font-size: 14px;
            color: #eaeaea;
            text-align: right;
            max-width: 60%;
            word-break: break-all;
        }
    }
}

// ================================================================
// 功能菜单
// ================================================================
.menu-grid {
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.menu-item {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 14px 18px;
    background: rgba(255, 255, 255, 0.02);
    border: 1px solid rgba(255, 255, 255, 0.02);
    border-radius: 12px;
    cursor: pointer;
    transition: all 0.25s ease;

    &:hover {
        background: rgba(255, 255, 255, 0.04);
        border-color: rgba(255, 255, 255, 0.06);
    }

    .menu-icon {
        width: 38px;
        height: 38px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        .el-icon {
            font-size: 18px;
        }
    }

    span {
        flex: 1;
        font-size: 14px;
        color: #eaeaea;
    }

    .arrow {
        color: #444;
        font-size: 14px;
    }

    &.logout {
        &:hover {
            background: rgba(229, 9, 20, 0.04);
            border-color: rgba(229, 9, 20, 0.08);
        }
    }
}

// ================================================================
// 编辑弹窗
// ================================================================
.edit-dialog {
    :deep(.el-dialog) {
        background: #1a1a1c;
        border-radius: 16px;
        border: 1px solid rgba(255, 255, 255, 0.04);
    }

    :deep(.el-dialog__title) {
        color: #eaeaea;
        font-weight: 500;
    }

    :deep(.el-dialog__body) {
        padding: 20px 24px;
    }

    :deep(.el-dialog__footer) {
        padding: 12px 24px 20px;
        border-top: 1px solid rgba(255, 255, 255, 0.04);
    }

    :deep(.el-form-item__label) {
        color: #aaa;
        font-weight: 400;
    }

    :deep(.el-input__wrapper) {
        background: rgba(255, 255, 255, 0.04) !important;
        border: 1px solid rgba(255, 255, 255, 0.06) !important;
        box-shadow: none !important;

        .el-input__inner {
            color: #eaeaea !important;
        }
    }

    :deep(.el-radio) {
        .el-radio__label {
            color: #aaa;
        }
    }

    .btn-save {
        background: #b89b6b;
        border: none;
        color: #0d0d0f;
        font-weight: 500;

        &:hover {
            background: #c9ae7e;
        }
    }
}

// ================================================================
// 响应式
// ================================================================
@media (max-width: 640px) {
    .profile-header {
        flex-wrap: wrap;

        .edit-btn {
            width: 100%;
            justify-content: center;
        }
    }

    .info-grid {
        grid-template-columns: 1fr;
        gap: 0;
    }

    .stats-row {
        flex-wrap: wrap;
        gap: 12px;

        .stat-divider {
            display: none;
        }
    }
}
</style>