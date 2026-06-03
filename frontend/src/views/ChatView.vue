<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AppHeader from '@/components/AppHeader.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { fetchCurrentUser, type UserVO } from '@/api/auth'
import {
  convStatusLabel,
  fetchMessages,
  markConversationRead,
  sendMessage,
  type ChatMessageVO,
  type ConversationVO,
} from '@/api/chat'
import {
  applyParticipation,
  fetchMyParticipationOnListing,
  statusLabel,
  type MyParticipationOnListingVO,
} from '@/api/participation'
import { isChatSocketOpen, onChatWs, sendChatWs } from '@/utils/chatSocket'
import { resolveAvatarUrl } from '@/utils/avatar'

const route = useRoute()
const router = useRouter()
const conversationId = computed(() => Number(route.params.id))

const loading = ref(false)
const sending = ref(false)
const conversation = ref<ConversationVO | null>(null)
const currentUser = ref<UserVO | null>(null)
const messages = ref<ChatMessageVO[]>([])
const hasMore = ref(false)
const inputText = ref('')
const applyState = ref<MyParticipationOnListingVO | null>(null)
const applyDialogVisible = ref(false)
const applyMessage = ref('')
const applying = ref(false)
const scrollRef = ref<HTMLElement | null>(null)
let offMessageWs: (() => void) | null = null
let offConvStatusWs: (() => void) | null = null

const readOnly = computed(
  () => conversation.value?.convStatus === 'READ_ONLY' || conversation.value?.listingTradeStatus === 'WITHDRAWN',
)

const isApplicant = computed(
  () =>
    !!currentUser.value &&
    !!conversation.value &&
    conversation.value.peerAccountId === currentUser.value.id,
)

const canQuickApply = computed(() => !!applyState.value?.canApply && isApplicant.value && !readOnly.value)

const listingCoverUrl = computed(() => resolveAvatarUrl(conversation.value?.listingCoverUri))

function tradeLabel(status?: string) {
  if (status === 'OPEN') return '可申请'
  if (status === 'IN_PROGRESS') return '处理中'
  if (status === 'COMPLETED') return '已完成'
  if (status === 'WITHDRAWN') return '已下架'
  return status ?? ''
}

function goListingDetail() {
  if (conversation.value?.listingId) {
    router.push(`/listings/${conversation.value.listingId}`)
  }
}

/** 与上一条消息间隔达到该毫秒数才显示时间 */
const TIMELINE_GAP_MS = 2 * 60 * 1000

type TimelineItem =
  | { type: 'time'; key: string; label: string }
  | { type: 'message'; key: string; message: ChatMessageVO }

const timelineItems = computed(() => {
  const items: TimelineItem[] = []
  let previous: ChatMessageVO | undefined
  for (const msg of messages.value) {
    if (shouldShowTimeline(msg, previous)) {
      items.push({
        type: 'time',
        key: `time-${msg.id}`,
        label: formatTimelineTime(msg.sentAt),
      })
    }
    items.push({ type: 'message', key: `msg-${msg.id}`, message: msg })
    previous = msg
  }
  return items
})

function avatarForMessage(msg: ChatMessageVO) {
  if (msg.mine) {
    return currentUser.value?.displayAvatarUri ?? currentUser.value?.avatarUri
  }
  return conversation.value?.counterpartAvatarUri
}

async function loadCurrentUser() {
  try {
    const res = await fetchCurrentUser()
    if (res.code === 200) {
      currentUser.value = res.data ?? null
    }
  } catch {
    currentUser.value = null
  }
}

function parseSentAt(value?: string): number | null {
  if (!value) return null
  const t = new Date(value).getTime()
  return Number.isNaN(t) ? null : t
}

function shouldShowTimeline(current: ChatMessageVO, previous?: ChatMessageVO): boolean {
  const cur = parseSentAt(current.sentAt)
  if (cur == null) return true
  if (!previous) return true
  const prev = parseSentAt(previous.sentAt)
  if (prev == null) return true
  return cur - prev >= TIMELINE_GAP_MS
}

function formatTimelineTime(value?: string): string {
  const d = value ? new Date(value) : null
  if (!d || Number.isNaN(d.getTime())) return value ?? ''

  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const hm = `${pad(d.getHours())}:${pad(d.getMinutes())}`

  const isSameDay = (a: Date, b: Date) =>
    a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate()

  const yesterday = new Date(now)
  yesterday.setDate(yesterday.getDate() - 1)

  if (isSameDay(d, now)) return hm
  if (isSameDay(d, yesterday)) return `昨天 ${hm}`
  if (d.getFullYear() === now.getFullYear()) {
    return `${d.getMonth() + 1}月${d.getDate()}日 ${hm}`
  }
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${hm}`
}

async function scrollToBottom() {
  await nextTick()
  const el = scrollRef.value
  if (el) {
    el.scrollTop = el.scrollHeight
  }
}

async function markReadNow() {
  try {
    if (isChatSocketOpen()) {
      sendChatWs('READ', { conversationId: conversationId.value })
    } else {
      await markConversationRead(conversationId.value)
    }
  } catch {
    await markConversationRead(conversationId.value).catch(() => {})
  }
}

async function loadApplyState() {
  const listingId = conversation.value?.listingId
  if (!listingId) {
    applyState.value = null
    return
  }
  try {
    const res = await fetchMyParticipationOnListing(listingId)
    if (res.code === 200) {
      applyState.value = res.data ?? null
    }
  } catch {
    applyState.value = null
  }
}

async function loadMessages(markRead = false) {
  try {
    const res = await fetchMessages(conversationId.value, { limit: 50 })
    if (res.code === 200 && res.data) {
      conversation.value = res.data.conversation ?? conversation.value
      messages.value = res.data.messages ?? []
      hasMore.value = res.data.hasMore
      await loadApplyState()
      if (markRead) {
        await markReadNow()
      }
      await scrollToBottom()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载消息失败')
  }
}

function openApplyDialog() {
  applyMessage.value = ''
  applyDialogVisible.value = true
}

async function onQuickApply() {
  const listingId = conversation.value?.listingId
  if (!listingId) return
  applying.value = true
  try {
    const res = await applyParticipation({
      listingId,
      applyMessage: applyMessage.value.trim() || undefined,
    })
    if (res.code === 200) {
      ElMessage.success('申请已提交，已通知发布者')
      applyDialogVisible.value = false
      if (conversation.value) {
        conversation.value = { ...conversation.value, listingTradeStatus: 'IN_PROGRESS' }
      }
      await loadApplyState()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '申请失败')
  } finally {
    applying.value = false
  }
}

function appendMessageIfNew(msg: ChatMessageVO) {
  if (messages.value.some((m) => m.id === msg.id)) return
  messages.value = [...messages.value, msg]
  void scrollToBottom()
}

function setupWsListeners() {
  teardownWsListeners()
  offMessageWs = onChatWs('MESSAGE', (data) => {
    const payload = data as { conversationId?: number; message?: ChatMessageVO }
    if (payload.conversationId !== conversationId.value || !payload.message) return
    appendMessageIfNew(payload.message)
  })
  offConvStatusWs = onChatWs('CONV_STATUS', (data) => {
    const payload = data as { conversationId?: number; convStatus?: string }
    if (payload.conversationId !== conversationId.value || !payload.convStatus) return
    if (conversation.value) {
      conversation.value = { ...conversation.value, convStatus: payload.convStatus }
    }
  })
}

function teardownWsListeners() {
  offMessageWs?.()
  offMessageWs = null
  offConvStatusWs?.()
  offConvStatusWs = null
}

async function loadOlder() {
  if (!hasMore.value || messages.value.length === 0) return
  const oldest = messages.value[0]?.sentAt
  if (!oldest) return
  try {
    const res = await fetchMessages(conversationId.value, { before: oldest, limit: 20 })
    if (res.code === 200 && res.data) {
      hasMore.value = res.data.hasMore
      const older = res.data.messages ?? []
      messages.value = [...older, ...messages.value]
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载历史失败')
  }
}

async function onSend() {
  const text = inputText.value.trim()
  if (!text || readOnly.value) return
  sending.value = true
  try {
    if (isChatSocketOpen()) {
      sendChatWs('SEND', { conversationId: conversationId.value, contentBody: text })
      inputText.value = ''
    } else {
      const res = await sendMessage(conversationId.value, text)
      if (res.code === 200 && res.data) {
        inputText.value = ''
        appendMessageIfNew(res.data)
      }
    }
  } catch (e: unknown) {
    try {
      const res = await sendMessage(conversationId.value, text)
      if (res.code === 200 && res.data) {
        inputText.value = ''
        appendMessageIfNew(res.data)
        return
      }
    } catch {
      // fall through
    }
    const err = e as { message?: string }
    ElMessage.error(err?.message || '发送失败')
  } finally {
    sending.value = false
  }
}

onMounted(async () => {
  loading.value = true
  setupWsListeners()
  await loadCurrentUser()
  await loadMessages(true)
  loading.value = false
})

onUnmounted(() => {
  teardownWsListeners()
})
</script>

<template>
  <div class="page">
    <AppHeader />
    <main v-loading="loading" class="main">
      <div class="top-bar">
        <el-button link type="primary" @click="router.push('/messages')">返回消息列表</el-button>
      </div>
      <el-card v-if="conversation" shadow="never" class="chat-card">
        <div class="chat-header">
          <UserAvatar :uri="conversation.counterpartAvatarUri" :size="44" />
          <div class="header-info">
            <div class="header-title">{{ conversation.counterpartDisplayName }}</div>
            <div class="header-sub">
              <span class="header-listing">{{ conversation.listingTitle }}</span>
              <el-tag size="small" :type="conversation.convStatus === 'ACTIVE' ? 'success' : 'info'" class="status-tag">
                {{ convStatusLabel(conversation.convStatus) }}
              </el-tag>
            </div>
          </div>
          <el-button
            v-if="conversation.listingId"
            round
            plain
            type="primary"
            size="small"
            @click="router.push(`/listings/${conversation.listingId}`)"
          >
            查看物品
          </el-button>
        </div>

        <el-alert
          v-if="readOnly"
          type="info"
          :closable="false"
          show-icon
          title="物品已下架，仅可查看聊天记录"
          class="readonly-tip"
        />

        <div v-if="conversation.listingId" class="listing-apply-card">
          <div class="listing-preview" role="button" tabindex="0" @click="goListingDetail" @keyup.enter="goListingDetail">
            <el-image v-if="listingCoverUrl" :src="listingCoverUrl" fit="cover" class="listing-cover" />
            <div v-else class="listing-cover listing-cover-placeholder">暂无封面</div>
            <div class="listing-info">
              <div class="listing-title-row">
                <span class="listing-title">{{ conversation.listingTitle || '分享物品' }}</span>
                <el-tag size="small" type="info">{{ tradeLabel(conversation.listingTradeStatus) }}</el-tag>
              </div>
              <p v-if="conversation.listingDescriptionExcerpt" class="listing-desc">
                {{ conversation.listingDescriptionExcerpt }}
              </p>
              <p v-else class="listing-desc muted">暂无简介</p>
            </div>
          </div>
          <div v-if="isApplicant && !readOnly" class="apply-actions" @click.stop>
            <el-button v-if="canQuickApply" type="warning" @click="openApplyDialog">申请物品</el-button>
            <el-tag v-else-if="applyState?.participationStatus === 'PENDING'" type="warning">已申请，等待发布者处理</el-tag>
            <el-tag v-else-if="applyState?.participationStatus === 'ACCEPTED'" type="success">申请已通过</el-tag>
            <el-tag v-else-if="applyState?.participationStatus" type="info">
              申请状态：{{ statusLabel(applyState.participationStatus) }}
            </el-tag>
          </div>
        </div>

        <div ref="scrollRef" class="message-area">
          <div v-if="hasMore" class="load-more">
            <el-button link type="primary" @click="loadOlder">加载更早消息</el-button>
          </div>
          <template v-for="item in timelineItems" :key="item.key">
            <div v-if="item.type === 'time'" class="time-divider">
              <span>{{ item.label }}</span>
            </div>
            <div v-else class="msg-row" :class="{ mine: item.message.mine }">
              <UserAvatar class="msg-avatar" :uri="avatarForMessage(item.message)" :size="36" />
              <div class="bubble">
                <p class="content">{{ item.message.contentBody }}</p>
              </div>
            </div>
          </template>
          <el-empty v-if="!loading && messages.length === 0" description="暂无消息，发一句打个招呼吧" />
        </div>

        <div class="input-area" :class="{ 'input-area--disabled': readOnly }">
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="2"
            maxlength="2000"
            show-word-limit
            :disabled="readOnly"
            placeholder="输入消息，Enter 发送（Shift+Enter 换行）"
            class="chat-textarea"
            @keydown.enter.exact.prevent="onSend"
          />
          <el-button
            class="send-btn"
            type="primary"
            round
            :loading="sending"
            :disabled="readOnly || !inputText.trim()"
            @click="onSend"
          >
            发送
          </el-button>
        </div>
      </el-card>
    </main>

    <el-dialog v-model="applyDialogVisible" title="申请分享物品" width="480px">
      <div
        v-if="conversation?.listingId"
        class="listing-preview dialog-preview"
        role="button"
        tabindex="0"
        @click="goListingDetail"
        @keyup.enter="goListingDetail"
      >
        <el-image v-if="listingCoverUrl" :src="listingCoverUrl" fit="cover" class="listing-cover" />
        <div v-else class="listing-cover listing-cover-placeholder">暂无封面</div>
        <div class="listing-info">
          <div class="listing-title-row">
            <span class="listing-title">{{ conversation.listingTitle }}</span>
          </div>
          <p v-if="conversation.listingDescriptionExcerpt" class="listing-desc">
            {{ conversation.listingDescriptionExcerpt }}
          </p>
        </div>
      </div>
      <p class="apply-tip">提交后将自动向发布者发送私信通知。</p>
      <el-input
        v-model="applyMessage"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="可填写取货时间、联系方式补充等（选填）"
      />
      <template #footer>
        <el-button @click="applyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="applying" @click="onQuickApply">确认申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f0f2f5;
}

.main {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px 24px 32px;
}

.top-bar {
  margin-bottom: 12px;
}

.top-bar :deep(.el-button) {
  font-size: 14px;
}

.chat-card {
  display: flex;
  flex-direction: column;
  border: 1px solid #e8ecf1;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(15, 23, 42, 0.06);
}

.chat-card :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  padding: 0;
}

.chat-header {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 20px;
  background: linear-gradient(180deg, #fff 0%, #fafbfc 100%);
  border-bottom: 1px solid #eef1f5;
}

.header-info {
  flex: 1;
  min-width: 0;
}

.header-title {
  font-weight: 600;
  font-size: 17px;
  color: #1f2937;
  line-height: 1.3;
}

.header-sub {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 4px;
  font-size: 13px;
  color: #6b7280;
}

.header-listing {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}

.status-tag {
  flex-shrink: 0;
}

.readonly-tip {
  margin: 12px 16px 0;
  border-radius: 10px;
}

.listing-apply-card {
  margin: 12px 16px ;
  padding: 14px;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  display: flex;
  align-items: stretch;
  gap: 14px;
}

.listing-preview {
  flex: 1;
  min-width: 0;
  display: flex;
  gap: 12px;
  cursor: pointer;
  transition:
    background 0.2s,
    box-shadow 0.2s;
  border-radius: 10px;
  padding: 6px;
  margin: -6px;
}

.listing-apply-card:hover {
  background: #fff;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.06);
}

.dialog-preview {
  margin-bottom: 12px;
  padding: 10px;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  background: #f8fafc;
}

.listing-cover {
  width: 80px;
  height: 80px;
  border-radius: 10px;
  flex-shrink: 0;
  background: #eef1f5;
  box-shadow: 0 1px 4px rgba(15, 23, 42, 0.06);
}

.listing-cover-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #9ca3af;
}

.listing-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.listing-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.listing-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.listing-desc {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.listing-desc.muted {
  color: #9ca3af;
}

.listing-link-hint {
  display: inline-block;
  margin-top: 6px;
  font-size: 12px;
  color: #409eff;
}

.apply-actions {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 8px;
  padding-left: 8px;
  border-left: 1px dashed #e5e7eb;
}

.apply-tip {
  margin: 0 0 12px;
  font-size: 13px;
  color: #6b7280;
}

.message-area {
  flex: 1;
  min-height: 380px;
  max-height: min(52vh, 520px);
  overflow-y: auto;
  padding: 20px 16px;
  margin: 0;
  background-color: #eceff3;
  background-image: radial-gradient(circle at 1px 1px, rgba(0, 0, 0, 0.04) 1px, transparent 0);
  background-size: 20px 20px;
  scroll-behavior: smooth;
}

.message-area::-webkit-scrollbar {
  width: 6px;
}

.message-area::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.12);
  border-radius: 3px;
}

.load-more {
  text-align: center;
  margin-bottom: 12px;
}

.time-divider {
  display: flex;
  justify-content: center;
  margin: 8px 0 16px;
}

.time-divider span {
  font-size: 12px;
  line-height: 1;
  color: #6b7280;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.85);
  box-shadow: 0 1px 4px rgba(15, 23, 42, 0.06);
}

.msg-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 14px;
}

.msg-row.mine {
  flex-direction: row-reverse;
}

.msg-avatar {
  flex-shrink: 0;
  margin-top: 2px;
}

.bubble {
  max-width: min(72%, 420px);
  padding: 10px 14px;
  border-radius: 4px 14px 14px 14px;
  background: #fff;
  border: none;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.06);
}

.msg-row.mine .bubble {
  border-radius: 14px 4px 14px 14px;
  background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.25);
}

.msg-row.mine .content {
  color: #fff;
}

.content {
  margin: 0;
  font-size: 14px;
  color: #1f2937;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.55;
}

.message-area :deep(.el-empty) {
  padding: 48px 0;
}

.input-area {
  display: flex;
  gap: 12px;
  align-items: flex-end;
  padding: 14px 16px 16px;
  background: #fff;
  border-top: 1px solid #eef1f5;
}

.input-area--disabled {
  opacity: 0.75;
}

.chat-textarea {
  flex: 1;
}

.chat-textarea :deep(.el-textarea__inner) {
  border-radius: 12px;
  padding: 10px 14px;
  background: #f5f7fa;
  border-color: #e8ecf1;
  box-shadow: none;
  transition:
    border-color 0.2s,
    background 0.2s;
}

.chat-textarea :deep(.el-textarea__inner:focus) {
  background: #fff;
  border-color: #b3d8ff;
}

.send-btn {
  flex-shrink: 0;
  min-width: 72px;
  height: 40px;
  font-weight: 500;
}
</style>
