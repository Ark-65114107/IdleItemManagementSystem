<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ChatDotRound,
  Document,
  EditPen,
  Plus,
  Tickets,
  User,
} from '@element-plus/icons-vue'
import AppHeader from '@/components/AppHeader.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { fetchCurrentUser, type UserVO } from '@/api/auth'
import { fetchProfileSummary } from '@/api/profile'

const router = useRouter()
const loading = ref(false)
const user = ref<UserVO | null>(null)
const listingCount = ref(0)
const applicationCount = ref(0)

function roleLabel(role?: string) {
  if (role === 'ADMIN') return '管理员'
  return '普通用户'
}

function stateLabel(state?: string) {
  if (state === 'ACTIVE') return '正常'
  if (state === 'FROZEN') return '已冻结'
  if (state === 'CLOSED') return '已关闭'
  return state || '-'
}

async function load() {
  loading.value = true
  try {
    const [userRes, summaryRes] = await Promise.all([fetchCurrentUser(), fetchProfileSummary()])
    if (userRes.code === 200) {
      user.value = userRes.data
    }
    if (summaryRes.code === 200 && summaryRes.data) {
      listingCount.value = summaryRes.data.listingCount ?? 0
      applicationCount.value = summaryRes.data.applicationCount ?? 0
    }
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <AppHeader />
    <main v-loading="loading" class="main">
      <div v-if="user" class="layout">
        <section class="profile-card">
          <div class="profile-top">
            <UserAvatar :uri="user.displayAvatarUri" :size="80" />
            <div class="profile-meta">
              <h1 class="display-name">{{ user.displayName }}</h1>
              <p class="login-name">@{{ user.loginName }}</p>
              <el-tag size="small" type="info">{{ roleLabel(user.roleCode) }}</el-tag>
              <el-tag size="small" :type="user.accountState === 'ACTIVE' ? 'success' : 'warning'">
                {{ stateLabel(user.accountState) }}
              </el-tag>
            </div>
          </div>

          <el-descriptions :column="1" border class="info-desc">
            <el-descriptions-item label="手机号">{{ user.phone || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ user.email || '未填写' }}</el-descriptions-item>
          </el-descriptions>

          <div class="stats">
            <div class="stat-item" @click="router.push('/my/listings')">
              <div class="stat-value">{{ listingCount }}</div>
              <div class="stat-label">发布物品</div>
            </div>
            <div class="stat-divider" />
            <div class="stat-item" @click="router.push('/my/applications')">
              <div class="stat-value">{{ applicationCount }}</div>
              <div class="stat-label">申请记录</div>
            </div>
          </div>

          <el-button type="primary" plain class="edit-btn" @click="router.push('/profile/edit')">
            <el-icon><EditPen /></el-icon>
            修改个人资料
          </el-button>
        </section>

        <section class="menu-card">
          <h2 class="menu-title">快捷入口</h2>
          <div class="menu-grid">
            <button type="button" class="menu-item" @click="router.push('/my/listings')">
              <el-icon class="menu-icon"><Document /></el-icon>
              <span>我的发布</span>
            </button>
            <button type="button" class="menu-item" @click="router.push('/my/applications')">
              <el-icon class="menu-icon"><Tickets /></el-icon>
              <span>我的申请</span>
            </button>
            <button type="button" class="menu-item" @click="router.push('/publish')">
              <el-icon class="menu-icon"><Plus /></el-icon>
              <span>发布闲置</span>
            </button>
            <button type="button" class="menu-item" @click="router.push('/messages')">
              <el-icon class="menu-icon"><ChatDotRound /></el-icon>
              <span>我的消息</span>
            </button>
            <button type="button" class="menu-item" @click="router.push('/profile/edit')">
              <el-icon class="menu-icon"><User /></el-icon>
              <span>编辑资料</span>
            </button>
          </div>
        </section>
      </div>
    </main>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f3f5f9;
}

.main {
  max-width: 720px;
  margin: 0 auto;
  padding: 24px;
}

.layout {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.profile-card,
.menu-card {
  background: #fff;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
  padding: 24px;
}

.profile-top {
  display: flex;
  gap: 20px;
  align-items: center;
  margin-bottom: 20px;
}

.profile-meta {
  min-width: 0;
  flex: 1;
}

.display-name {
  margin: 0 0 6px;
  font-size: 22px;
  color: #1f2937;
}

.login-name {
  margin: 0 0 10px;
  font-size: 14px;
  color: #9ca3af;
}

.profile-meta .el-tag + .el-tag {
  margin-left: 8px;
}

.info-desc {
  margin-bottom: 20px;
}

.stats {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 0;
  margin-bottom: 20px;
  background: #f8fafc;
  border-radius: 10px;
}

.stat-item {
  flex: 1;
  text-align: center;
  cursor: pointer;
  transition: opacity 0.15s;
}

.stat-item:hover {
  opacity: 0.85;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #409eff;
  line-height: 1.2;
}

.stat-label {
  margin-top: 4px;
  font-size: 13px;
  color: #6b7280;
}

.stat-divider {
  width: 1px;
  height: 40px;
  background: #e5e7eb;
}

.edit-btn {
  width: 100%;
}

.menu-title {
  margin: 0 0 16px;
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
}

.menu-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  border: 1px solid #ebeef5;
  border-radius: 10px;
  background: #fafbfc;
  font-size: 14px;
  color: #374151;
  cursor: pointer;
  transition:
    border-color 0.15s,
    background 0.15s,
    color 0.15s;
}

.menu-item:hover {
  border-color: #b3d8ff;
  background: #f0f7ff;
  color: #409eff;
}

.menu-icon {
  font-size: 18px;
}

@media (max-width: 480px) {
  .menu-grid {
    grid-template-columns: 1fr;
  }
}
</style>
