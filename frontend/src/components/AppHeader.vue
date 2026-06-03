<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowDown,
  ChatDotRound,
  Document,
  HomeFilled,
  Plus,
  Setting,
  SwitchButton,
  Tickets,
  User,
} from '@element-plus/icons-vue'
import { fetchCurrentUser, logout, type UserVO } from '@/api/auth'
import { fetchUnreadSummary } from '@/api/chat'
import UserAvatar from '@/components/UserAvatar.vue'
import { brandLogoUrl, siteBranding } from '@/stores/siteBranding'
import { connectChatSocket, disconnectChatSocket, onChatWs } from '@/utils/chatSocket'

const router = useRouter()
const route = useRoute()
const user = ref<UserVO | null>(null)
const unreadTotal = ref(0)
let offUnreadWs: (() => void) | null = null

async function loadUser() {
  try {
    const res = await fetchCurrentUser()
    if (res.code === 200) {
      user.value = res.data
    }
  } catch {
    user.value = null
  }
}

async function loadUnread() {
  if (!user.value) {
    unreadTotal.value = 0
    return
  }
  try {
    const res = await fetchUnreadSummary()
    if (res.code === 200 && res.data) {
      unreadTotal.value = res.data.totalUnread ?? 0
    }
  } catch {
    unreadTotal.value = 0
  }
}

function setupChatRealtime() {
  teardownChatRealtime()
  if (!user.value) return
  connectChatSocket()
  loadUnread()
  offUnreadWs = onChatWs('UNREAD', (data) => {
    const payload = data as { totalUnread?: number }
    unreadTotal.value = payload.totalUnread ?? 0
  })
}

function teardownChatRealtime() {
  if (offUnreadWs) {
    offUnreadWs()
    offUnreadWs = null
  }
  disconnectChatSocket()
  unreadTotal.value = 0
}

watch(user, (u) => {
  if (u) {
    setupChatRealtime()
  } else {
    teardownChatRealtime()
  }
})

watch(
  () => route.path,
  () => {
    if (user.value) {
      loadUnread()
    }
  },
)

async function onLogout() {
  try {
    teardownChatRealtime()
    await logout()
    user.value = null
    ElMessage.success('已退出')
    router.push('/login')
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '退出失败')
  }
}

function onUserMenu(command: string) {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'my-listings':
      router.push('/my/listings')
      break
    case 'my-applications':
      router.push('/my/applications')
      break
    case 'admin':
      router.push('/admin')
      break
    case 'logout':
      onLogout()
      break
  }
}

function isActive(path: string) {
  if (path === '/') {
    return route.path === '/'
  }
  return route.path === path || route.path.startsWith(path + '/')
}

onMounted(async () => {
  await loadUser()
})

onUnmounted(teardownChatRealtime)

defineExpose({ loadUser, user, loadUnread })
</script>

<template>
  <header class="header">
    <div class="header-inner">
      <div class="brand" @click="router.push('/')">
        <img v-if="brandLogoUrl()" :src="brandLogoUrl()" alt="" class="brand-logo" />
        <span v-else class="brand-mark">{{ siteBranding.brandTitle.charAt(0) }}</span>
        <span class="brand-text">{{ siteBranding.brandTitle }}</span>
      </div>

      <nav class="nav">
        <button
          type="button"
          class="nav-link"
          :class="{ active: isActive('/') }"
          @click="router.push('/')"
        >
          <el-icon><HomeFilled /></el-icon>
          <span>首页</span>
        </button>

        <template v-if="user">
          <button
            type="button"
            class="nav-link"
            :class="{ active: isActive('/publish') }"
            @click="router.push('/publish')"
          >
            <el-icon><Plus /></el-icon>
            <span>发布闲置</span>
          </button>

          <button
            type="button"
            class="nav-link nav-link--messages"
            :class="{ active: isActive('/messages') }"
            @click="router.push('/messages')"
          >
            <el-badge :value="unreadTotal" :hidden="!unreadTotal" :max="99">
              <span class="nav-link-badge-wrap">
                <el-icon><ChatDotRound /></el-icon>
                <span>消息</span>
              </span>
            </el-badge>
          </button>

          <el-dropdown
            class="user-dropdown"
            trigger="hover"
            placement="bottom-end"
            :show-timeout="80"
            :hide-timeout="150"
            @command="onUserMenu"
          >
            <div class="user-trigger" role="button" tabindex="0">
              <UserAvatar :uri="user.displayAvatarUri" :size="36" />
              <span class="user-name">{{ user.displayName }}</span>
              <el-icon class="user-caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <div class="dropdown-panel">
                <div class="dropdown-header">
                  <UserAvatar :uri="user.displayAvatarUri" :size="40" />
                  <div class="dropdown-header-text">
                    <div class="dropdown-name">{{ user.displayName }}</div>
                    <div class="dropdown-role">
                      {{ user.roleCode === 'ADMIN' ? '管理员' : '普通用户' }}
                    </div>
                  </div>
                </div>
                <el-dropdown-menu class="dropdown-menu">
                  <el-dropdown-item command="profile">
                    <el-icon><User /></el-icon>
                    个人中心
                  </el-dropdown-item>
                  <el-dropdown-item divided command="my-listings">
                    <el-icon><Document /></el-icon>
                    我的发布
                  </el-dropdown-item>
                  <el-dropdown-item command="my-applications">
                    <el-icon><Tickets /></el-icon>
                    我的申请
                  </el-dropdown-item>
                  <el-dropdown-item v-if="user.roleCode === 'ADMIN'" divided command="admin">
                    <el-icon><Setting /></el-icon>
                    后台管理
                  </el-dropdown-item>
                  <el-dropdown-item divided command="logout" class="dropdown-item--danger">
                    <el-icon><SwitchButton /></el-icon>
                    退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </div>
            </template>
          </el-dropdown>
        </template>

        <template v-else>
          <button type="button" class="nav-link" @click="router.push('/login')">登录</button>
          <button type="button" class="nav-link nav-link--primary" @click="router.push('/register')">
            注册
          </button>
        </template>
      </nav>
    </div>
  </header>
</template>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #e8ecf1;
  box-shadow: 0 1px 8px rgba(15, 23, 42, 0.04);
}

.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  height: 60px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  user-select: none;
}

.brand-logo {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  flex-shrink: 0;
}

.brand-text {
  font-size: 17px;
  font-weight: 600;
  color: #1f2937;
  letter-spacing: 0.02em;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
}

.nav-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #4b5563;
  font-size: 14px;
  cursor: pointer;
  transition:
    color 0.2s,
    background 0.2s;
}

.nav-link:hover {
  color: #409eff;
  background: #f0f7ff;
}

.nav-link.active {
  color: #409eff;
  background: #ecf5ff;
  font-weight: 500;
}

.nav-link--primary {
  color: #fff;
  background: #409eff;
}

.nav-link--primary:hover {
  color: #fff;
  background: #337ecc;
}

.nav-link-badge-wrap {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.nav-link--messages :deep(.el-badge__content) {
  transform: translateY(-2px) translateX(6px);
}

.user-dropdown {
  margin-left: 8px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 4px;
  border-radius: 999px;
  cursor: pointer;
  outline: none;
  transition:
    background 0.2s,
    box-shadow 0.2s;
}

.user-trigger:hover,
.user-dropdown:focus-within .user-trigger {
  background: #f3f6fb;
  box-shadow: 0 0 0 1px #e5eaf2;
}

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  color: #374151;
  font-weight: 500;
}

.user-caret {
  font-size: 12px;
  color: #9ca3af;
  transition: transform 0.2s;
}

.user-dropdown:hover .user-caret {
  transform: rotate(180deg);
  color: #409eff;
}

.dropdown-panel {
  min-width: 200px;
}

.dropdown-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px 10px;
}

.dropdown-header-text {
  min-width: 0;
  flex: 1;
}

.dropdown-name {
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dropdown-role {
  margin-top: 2px;
  font-size: 12px;
  color: #9ca3af;
}

.dropdown-menu {
  padding: 4px 0 6px;
  border: none;
  box-shadow: none;
}

.dropdown-menu :deep(.el-dropdown-menu__item) {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  font-size: 14px;
  line-height: 1.4;
}

.dropdown-menu :deep(.el-dropdown-menu__item .el-icon) {
  font-size: 16px;
  color: #6b7280;
}

.dropdown-menu :deep(.el-dropdown-menu__item:hover .el-icon) {
  color: #409eff;
}

.dropdown-item--danger {
  color: #f56c6c;
}

.dropdown-menu :deep(.dropdown-item--danger .el-icon) {
  color: #f56c6c;
}

.dropdown-menu :deep(.dropdown-item--danger:hover) {
  color: #f56c6c;
  background: #fef0f0;
}
</style>
