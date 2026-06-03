<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import AppHeader from '@/components/AppHeader.vue'
import { fetchConversations } from '@/api/chat'
import {
  acceptParticipation,
  fetchListingContact,
  fetchListingParticipations,
  rejectParticipation,
  statusLabel,
  statusTagType,
  type ParticipationVO,
} from '@/api/participation'

const route = useRoute()
const router = useRouter()
const listingId = computed(() => Number(route.params.id))

const loading = ref(false)
const list = ref<ParticipationVO[]>([])
const contactVisible = ref(false)
const contactText = ref('')

async function loadList() {
  loading.value = true
  try {
    const res = await fetchListingParticipations(listingId.value)
    if (res.code === 200) {
      list.value = res.data ?? []
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
    router.push('/my/listings')
  } finally {
    loading.value = false
  }
}

async function onAccept(row: ParticipationVO) {
  try {
    await ElMessageBox.confirm(`确定接受「${row.applicantDisplayName}」的申请？接受后物品将标记为已完成。`, '确认接受', {
      type: 'warning',
    })
    const res = await acceptParticipation(row.id)
    if (res.code === 200) {
      ElMessage.success('已接受申请')
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function onReject(row: ParticipationVO) {
  try {
    await ElMessageBox.confirm(`确定拒绝「${row.applicantDisplayName}」的申请？`, '确认拒绝', { type: 'warning' })
    const res = await rejectParticipation(row.id)
    if (res.code === 200) {
      ElMessage.success('已拒绝')
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function openChat(row: ParticipationVO) {
  try {
    const res = await fetchConversations({
      listingId: listingId.value,
      peerAccountId: row.applicantId,
      page: 1,
      size: 1,
    })
    const conv = res.data?.records?.[0]
    if (res.code === 200 && conv) {
      router.push(`/messages/${conv.id}`)
      return
    }
    ElMessage.info('对方尚未发起私信，请等待咨询者联系')
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '打开私信失败')
  }
}

async function showMyContact() {
  try {
    const res = await fetchListingContact(listingId.value)
    if (res.code === 200 && res.data) {
      contactText.value = res.data.contactSnapshot
      contactVisible.value = true
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
  }
}

onMounted(loadList)
</script>

<template>
  <div class="page">
    <AppHeader />
    <main class="main">
      <el-button link type="primary" @click="router.push('/my/listings')">返回我的发布</el-button>
      <el-card shadow="never" class="card">
        <template #header>
          <div class="toolbar">
            <span>申请管理</span>
            <el-button link type="primary" @click="showMyContact">查看我的联系方式</el-button>
          </div>
        </template>
        <el-table v-loading="loading" :data="list" stripe>
          <el-table-column prop="applicantDisplayName" label="申请人" width="120" />
          <el-table-column prop="applyMessage" label="申请备注" min-width="200" show-overflow-tooltip />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.participationStatus)">{{ statusLabel(row.participationStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="appliedAt" label="申请时间" width="170" />
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openChat(row)">私信</el-button>
              <template v-if="row.participationStatus === 'PENDING'">
                <el-button link type="success" @click="onAccept(row)">接受</el-button>
                <el-button link type="danger" @click="onReject(row)">拒绝</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && list.length === 0" description="暂无申请记录" />
      </el-card>
    </main>
    <el-dialog v-model="contactVisible" title="联系方式（发布时填写）" width="400px">
      <p class="contact">{{ contactText }}</p>
    </el-dialog>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f5f7fa;
}
.main {
  max-width: 900px;
  margin: 24px auto;
  padding: 0 24px;
}
.card {
  margin-top: 12px;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.contact {
  font-size: 16px;
  word-break: break-all;
}
</style>
