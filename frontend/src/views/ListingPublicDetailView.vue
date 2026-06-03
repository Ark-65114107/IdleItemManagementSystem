<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound, ShoppingBag } from '@element-plus/icons-vue'
import { fetchPublicListingDetail, type PublicListingDetailVO } from '@/api/browse'
import { fetchCurrentUser, type UserVO } from '@/api/auth'
import {
  applyParticipation,
  cancelParticipation,
  fetchListingContact,
  fetchMyParticipationOnListing,
  statusLabel,
  type MyParticipationOnListingVO,
} from '@/api/participation'
import { createOrGetConversation } from '@/api/chat'
import { resolveAvatarUrl } from '@/utils/avatar'
import AppHeader from '@/components/AppHeader.vue'

const route = useRoute()
const router = useRouter()
const listingId = computed(() => Number(route.params.id))

const loading = ref(false)
const detail = ref<PublicListingDetailVO | null>(null)
const user = ref<UserVO | null>(null)
const applyState = ref<MyParticipationOnListingVO | null>(null)
const applyDialogVisible = ref(false)
const applyMessage = ref('')
const applying = ref(false)
const contactVisible = ref(false)
const contactText = ref('')
const contacting = ref(false)

const canContact = computed(() => {
  if (!user.value || applyState.value?.isOwner) return false
  const trade = detail.value?.tradeStatus
  return trade === 'OPEN' || trade === 'IN_PROGRESS'
})

const showMobileBar = computed(() => !!detail.value)

const imageList = computed(() => {
  if (!detail.value?.attachments?.length) {
    return detail.value?.coverUri ? [resolveAvatarUrl(detail.value.coverUri)!] : []
  }
  return detail.value.attachments.map((a) => resolveAvatarUrl(a.uri)!).filter(Boolean)
})

function tradeLabel(status?: string) {
  if (status === 'OPEN') return '可申请'
  if (status === 'IN_PROGRESS') return '处理中'
  if (status === 'COMPLETED') return '已完成'
  if (status === 'WITHDRAWN') return '已下架'
  return status ?? ''
}

function tradeTagType(status?: string) {
  if (status === 'OPEN') return 'success'
  if (status === 'IN_PROGRESS') return 'warning'
  if (status === 'COMPLETED') return 'info'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    const res = await fetchPublicListingDetail(listingId.value)
    if (res.code === 200) {
      detail.value = res.data ?? null
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
    router.push('/search')
  } finally {
    loading.value = false
  }
}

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

async function loadApplyState() {
  if (!user.value) {
    applyState.value = null
    return
  }
  try {
    const res = await fetchMyParticipationOnListing(listingId.value)
    if (res.code === 200) {
      applyState.value = res.data ?? null
    }
  } catch {
    applyState.value = null
  }
}

async function reloadAll() {
  await load()
  await loadApplyState()
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function openApplyDialog() {
  applyMessage.value = ''
  applyDialogVisible.value = true
}

async function submitApply() {
  applying.value = true
  try {
    const res = await applyParticipation({
      listingId: listingId.value,
      applyMessage: applyMessage.value.trim() || undefined,
    })
    if (res.code === 200) {
      ElMessage.success('申请已提交')
      applyDialogVisible.value = false
      await reloadAll()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '申请失败')
  } finally {
    applying.value = false
  }
}

async function onCancelApply() {
  if (!applyState.value?.participationId) return
  try {
    await ElMessageBox.confirm('确定取消本次申请？', '提示', { type: 'warning' })
    const res = await cancelParticipation(applyState.value.participationId)
    if (res.code === 200) {
      ElMessage.success('已取消')
      await reloadAll()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function showContact() {
  try {
    const res = await fetchListingContact(listingId.value)
    if (res.code === 200 && res.data) {
      contactText.value = res.data.contactSnapshot
      contactVisible.value = true
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '无法查看联系方式')
  }
}

function goManageApplications() {
  router.push(`/my/listings/${listingId.value}/applications`)
}

async function onContactOwner() {
  contacting.value = true
  try {
    const res = await createOrGetConversation(listingId.value)
    if (res.code === 200 && res.data) {
      router.push(`/messages/${res.data.id}`)
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '无法发起私信')
  } finally {
    contacting.value = false
  }
}

onMounted(async () => {
  await loadUser()
  await load()
  await loadApplyState()
})
</script>

<template>
  <div class="page" :class="{ 'page--with-bar': showMobileBar }">
    <AppHeader />
    <main v-loading="loading" class="main">
      <button type="button" class="back-link" @click="router.back()">← 返回</button>

      <div v-if="detail" class="detail-wrap">
        <div class="detail-layout">
          <section class="detail-main">
            <div class="gallery-wrap">
              <el-carousel v-if="imageList.length" height="400px" class="carousel" indicator-position="outside">
                <el-carousel-item v-for="(url, idx) in imageList" :key="idx">
                  <el-image
                    :src="url"
                    fit="contain"
                    class="carousel-img"
                    :preview-src-list="imageList"
                    :initial-index="idx"
                    preview-teleported
                  />
                </el-carousel-item>
              </el-carousel>
              <div v-else class="gallery-empty">暂无图片</div>
            </div>

            <div class="title-block">
              <h1 class="title">{{ detail.title }}</h1>
              <div class="tags">
                <el-tag effect="plain" round>{{ detail.taxonomyName }}</el-tag>
                <el-tag :type="tradeTagType(detail.tradeStatus)" round>{{ tradeLabel(detail.tradeStatus) }}</el-tag>
              </div>
              <div class="meta-row">
                <span class="meta-item">发布者：{{ detail.ownerDisplayName }}</span>
                <span v-if="detail.viewCount != null" class="meta-item">浏览 {{ detail.viewCount }}</span>
              </div>
            </div>

            <aside class="action-panel action-panel--inline">
              <div class="action-panel-inner">
                <h3 class="action-panel-title">物品操作</h3>
                <p v-if="applyState?.canApply && !applyState?.isOwner" class="action-panel-hint">
                  可先私信咨询，确认后再申请分享
                </p>

                <div class="action-body">
                  <template v-if="!user">
                    <el-alert type="info" :closable="false" show-icon title="登录后可申请或联系发布者" class="action-alert" />
                    <el-button type="primary" size="large" class="action-btn-block" @click="goLogin">
                      登录后申请分享
                    </el-button>
                  </template>

                  <template v-else-if="applyState?.isOwner">
                    <div class="action-btn-row action-btn-row--primary-first">
                      <el-button type="primary" size="large" class="action-btn-main" @click="goManageApplications">
                        管理申请
                      </el-button>
                    </div>
                  </template>

                  <template v-else-if="applyState?.participationStatus === 'PENDING'">
                    <el-alert type="warning" :closable="false" show-icon title="已申请，等待发布者处理" class="action-alert" />
                    <div class="action-btn-row">
                      <el-button
                        v-if="canContact"
                        size="large"
                        class="action-btn-sub"
                        :loading="contacting"
                        :icon="ChatDotRound"
                        @click="onContactOwner"
                      >
                        私信
                      </el-button>
                      <el-button type="warning" plain size="large" class="action-btn-main" @click="onCancelApply">
                        取消申请
                      </el-button>
                    </div>
                  </template>

                  <template v-else-if="applyState?.participationStatus === 'ACCEPTED'">
                    <el-alert type="success" :closable="false" show-icon title="申请已通过" class="action-alert" />
                    <el-button type="primary" size="large" class="action-btn-block" @click="showContact">
                      查看联系方式
                    </el-button>
                    <el-button
                      v-if="canContact"
                      size="large"
                      class="action-btn-block"
                      plain
                      :loading="contacting"
                      :icon="ChatDotRound"
                      @click="onContactOwner"
                    >
                      继续私信
                    </el-button>
                  </template>

                  <template v-else-if="applyState?.canApply">
                    <div class="action-btn-row action-btn-row--primary-first">
                      <el-button
                        size="large"
                        class="action-btn-sub"
                        :loading="contacting"
                        :icon="ChatDotRound"
                        @click="onContactOwner"
                      >
                        私信咨询
                      </el-button>
                      <el-button type="primary" size="large" class="action-btn-main" :icon="ShoppingBag" @click="openApplyDialog">
                        申请分享
                      </el-button>
                    </div>
                  </template>

                  <template v-else-if="canContact">
                    <el-alert type="info" :closable="false" show-icon title="暂不可申请，仍可联系发布者咨询" class="action-alert" />
                    <el-button
                      type="primary"
                      size="large"
                      class="action-btn-block"
                      :loading="contacting"
                      :icon="ChatDotRound"
                      @click="onContactOwner"
                    >
                      私信联系发布者
                    </el-button>
                  </template>

                  <template v-else-if="applyState?.participationStatus">
                    <el-alert
                      type="info"
                      :closable="false"
                      show-icon
                      :title="`申请状态：${statusLabel(applyState.participationStatus)}`"
                      class="action-alert"
                    />
                  </template>

                  <template v-else>
                    <el-alert type="info" :closable="false" show-icon title="该物品当前不可申请" class="action-alert" />
                  </template>
                </div>
              </div>
            </aside>

            <div class="desc-card">
              <h3 class="section-title">物品描述</h3>
              <p class="desc-text">{{ detail.description }}</p>
            </div>
          </section>
        </div>
      </div>
    </main>

    <footer v-if="showMobileBar" class="mobile-action-bar">
      <template v-if="!user">
        <el-button type="primary" size="large" class="bar-btn-main" @click="goLogin">登录后申请</el-button>
      </template>
      <template v-else-if="applyState?.isOwner">
        <el-button type="primary" size="large" class="bar-btn-main" @click="goManageApplications">管理申请</el-button>
      </template>
      <template v-else-if="applyState?.canApply">
        <el-button size="large" class="bar-btn-sub" :loading="contacting" :icon="ChatDotRound" @click="onContactOwner">
          私信
        </el-button>
        <el-button type="primary" size="large" class="bar-btn-main" :icon="ShoppingBag" @click="openApplyDialog">
          申请分享
        </el-button>
      </template>
      <template v-else-if="applyState?.participationStatus === 'PENDING'">
        <el-button v-if="canContact" size="large" class="bar-btn-sub" :loading="contacting" :icon="ChatDotRound" @click="onContactOwner">
          私信
        </el-button>
        <el-button type="warning" plain size="large" class="bar-btn-main" @click="onCancelApply">取消申请</el-button>
      </template>
      <template v-else-if="applyState?.participationStatus === 'ACCEPTED'">
        <el-button v-if="canContact" size="large" class="bar-btn-sub" :loading="contacting" :icon="ChatDotRound" @click="onContactOwner">
          私信
        </el-button>
        <el-button type="primary" size="large" class="bar-btn-main" @click="showContact">查看联系方式</el-button>
      </template>
      <template v-else-if="canContact">
        <el-button type="primary" size="large" class="bar-btn-main" :loading="contacting" :icon="ChatDotRound" @click="onContactOwner">
          联系发布者
        </el-button>
      </template>
    </footer>

    <el-dialog v-model="applyDialogVisible" title="申请分享" width="480px" destroy-on-close>
      <p class="dialog-tip">提交后发布者将收到通知，可在消息中与对方沟通。</p>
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
        <el-button type="primary" :loading="applying" @click="submitApply">提交申请</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="contactVisible" title="发布者联系方式" width="400px">
      <p class="contact">{{ contactText }}</p>
    </el-dialog>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f0f2f5;
}

.page--with-bar .main {
  padding-bottom: 88px;
}

.main {
  max-width: 920px;
  margin: 0 auto;
  padding: 20px 24px 32px;
}

.back-link {
  padding: 0;
  border: none;
  background: none;
  font-size: 14px;
  color: #409eff;
  cursor: pointer;
}

.back-link:hover {
  color: #337ecc;
}

.detail-wrap {
  margin-top: 12px;
}

.detail-layout {
  display: block;
}

.gallery-wrap {
  border-radius: 14px;
  overflow: hidden;
  background: #fff;
  border: 1px solid #e8ecf1;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
}

.carousel-img {
  width: 100%;
  height: 400px;
  background: #f8fafc;
}

.gallery-empty {
  height: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 14px;
}

.title-block {
  margin-top: 20px;
  padding: 0 4px;
}

.title {
  margin: 0 0 12px;
  font-size: 24px;
  font-weight: 600;
  color: #1f2937;
  line-height: 1.35;
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.meta-item {
  font-size: 14px;
  color: #6b7280;
}

.action-panel--inline {
  margin-top: 20px;
}

.action-panel-inner {
  padding: 20px;
  background: #fff;
  border: 1px solid #e8ecf1;
  border-radius: 14px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
}

.action-panel-title {
  margin: 0 0 6px;
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
}

.action-panel-hint {
  margin: 0 0 16px;
  font-size: 13px;
  color: #9ca3af;
  line-height: 1.5;
}

.action-alert {
  margin-bottom: 14px;
}

.action-btn-row {
  display: flex;
  gap: 12px;
  align-items: stretch;
}

.action-btn-row--primary-first .action-btn-sub {
  flex: 0 0 auto;
  min-width: 120px;
}

.action-btn-row--primary-first .action-btn-main {
  flex: 1;
}

.action-btn-sub {
  flex: 1;
}

.action-btn-main {
  flex: 1.2;
}

.action-btn-block {
  width: 100%;
  margin-top: 0;
}

.action-btn-block + .action-btn-block {
  margin-top: 10px;
}

.desc-card {
  margin-top: 20px;
  padding: 20px;
  background: #fff;
  border: 1px solid #e8ecf1;
  border-radius: 14px;
}

.section-title {
  margin: 0 0 12px;
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
}

.desc-text {
  margin: 0;
  white-space: pre-wrap;
  color: #4b5563;
  line-height: 1.7;
  font-size: 15px;
}

.dialog-tip {
  margin: 0 0 12px;
  font-size: 13px;
  color: #6b7280;
}

.contact {
  font-size: 16px;
  word-break: break-all;
  color: #1f2937;
}

/* 底部固定操作栏（窄屏 / 滚动时更符合直觉） */
.mobile-action-bar {
  display: none;
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 90;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom, 0px));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #e8ecf1;
  box-shadow: 0 -4px 20px rgba(15, 23, 42, 0.08);
  backdrop-filter: blur(8px);
  gap: 12px;
  align-items: center;
}

@media (max-width: 768px) {
  .page--with-bar .main {
    padding-bottom: 88px;
  }

  .mobile-action-bar {
    display: flex;
  }

  /* 有底栏时隐藏内联按钮，避免重复；物主等无底栏场景仍显示内联按钮 */
  .page--with-bar .action-btn-row,
  .page--with-bar .action-btn-block {
    display: none;
  }

  .action-panel-hint {
    margin-bottom: 8px;
  }
}

.bar-btn-sub {
  flex: 0 0 auto;
  min-width: 100px;
}

.bar-btn-main {
  flex: 1;
}

@media (min-width: 769px) {
  .detail-layout {
    display: grid;
    grid-template-columns: 1fr 300px;
    gap: 24px;
    align-items: start;
  }

  .action-panel--inline {
    grid-column: 2;
    grid-row: 1 / span 3;
    margin-top: 0;
    position: sticky;
    top: 80px;
  }

  .gallery-wrap {
    grid-column: 1;
  }

  .title-block {
    grid-column: 1;
    margin-top: 0;
  }

  .desc-card {
    grid-column: 1;
  }

  .detail-main {
    display: contents;
  }
}
</style>
