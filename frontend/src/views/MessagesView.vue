<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AppHeader from '@/components/AppHeader.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { fetchConversations, type ConversationVO } from '@/api/chat'
import { resolveAvatarUrl } from '@/utils/avatar'

const router = useRouter()
const loading = ref(false)
const list = ref<ConversationVO[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)

function formatTime(value?: string) {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  const now = new Date()
  const sameDay =
    d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth() && d.getDate() === now.getDate()
  if (sameDay) {
    return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  return d.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

async function loadList() {
  loading.value = true
  try {
    const res = await fetchConversations({ page: page.value, size: size.value })
    if (res.code === 200 && res.data) {
      list.value = res.data.records ?? []
      total.value = res.data.total
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function openChat(row: ConversationVO) {
  router.push(`/messages/${row.id}`)
}

onMounted(loadList)
</script>

<template>
  <div class="page">
    <AppHeader />
    <main class="main">
      <h2 class="title">我的消息</h2>
      <el-card v-loading="loading" shadow="never">
        <el-empty v-if="!loading && list.length === 0" description="暂无会话，可在物品详情页联系发布者" />
        <div v-else class="conv-list">
          <div v-for="row in list" :key="row.id" class="conv-item" @click="openChat(row)">
            <UserAvatar :uri="row.counterpartAvatarUri" :size="48" />
            <div class="conv-body">
              <div class="conv-top">
                <span class="name">{{ row.counterpartDisplayName || '用户' }}</span>
                <span class="time">{{ formatTime(row.lastMessageAt || row.createdAt) }}</span>
              </div>
              <div class="conv-sub">{{ row.listingTitle }}</div>
              <div class="conv-preview">
                <span class="preview-text">{{ row.lastMessagePreview || '暂无消息' }}</span>
                <el-badge v-if="row.myUnreadCount" :value="row.myUnreadCount" class="badge" />
              </div>
            </div>
            <el-image
              v-if="row.listingCoverUri"
              :src="resolveAvatarUrl(row.listingCoverUri)"
              fit="cover"
              class="listing-thumb"
            />
          </div>
        </div>
        <div v-if="total > size" class="pager">
          <el-pagination
            v-model:current-page="page"
            :page-size="size"
            :total="total"
            layout="prev, pager, next"
            @current-change="loadList"
          />
        </div>
      </el-card>
    </main>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f5f7fa;
}
.main {
  max-width: 720px;
  margin: 24px auto;
  padding: 0 24px;
}
.title {
  margin: 0 0 16px;
  font-size: 20px;
}
.conv-list {
  display: flex;
  flex-direction: column;
}
.conv-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 4px;
  border-bottom: 1px solid #ebeef5;
  cursor: pointer;
}
.conv-item:hover {
  background: #fafafa;
}
.conv-body {
  flex: 1;
  min-width: 0;
}
.conv-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.name {
  font-weight: 600;
  color: #303133;
}
.time {
  font-size: 12px;
  color: #909399;
}
.conv-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
.conv-preview {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 4px;
}
.preview-text {
  font-size: 13px;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}
.listing-thumb {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  flex-shrink: 0;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}
</style>
