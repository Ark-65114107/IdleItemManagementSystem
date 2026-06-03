<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AppHeader from '@/components/AppHeader.vue'
import {
  cancelParticipation,
  fetchListingContact,
  fetchMyParticipations,
  statusLabel,
  statusTagType,
  type ParticipationVO,
} from '@/api/participation'
import { resolveAvatarUrl } from '@/utils/avatar'

const router = useRouter()
const loading = ref(false)
const list = ref<ParticipationVO[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const statusFilter = ref('')
const contactVisible = ref(false)
const contactText = ref('')

async function loadList() {
  loading.value = true
  try {
    const res = await fetchMyParticipations({
      status: statusFilter.value || undefined,
      page: page.value,
      size: size.value,
    })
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

async function onCancel(row: ParticipationVO) {
  try {
    const res = await cancelParticipation(row.id)
    if (res.code === 200) {
      ElMessage.success('已取消申请')
      await loadList()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function showContact(row: ParticipationVO) {
  try {
    const res = await fetchListingContact(row.listingId)
    if (res.code === 200 && res.data) {
      contactText.value = res.data.contactSnapshot
      contactVisible.value = true
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '无法查看联系方式')
  }
}

function onPageChange(p: number) {
  page.value = p
  loadList()
}

onMounted(loadList)
</script>

<template>
  <div class="page">
    <AppHeader />
    <main class="main">
      <el-card shadow="never">
        <template #header>
          <div class="toolbar">
            <span>我的申请</span>
            <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width: 140px" @change="loadList">
              <el-option label="待处理" value="PENDING" />
              <el-option label="已接受" value="ACCEPTED" />
              <el-option label="已拒绝" value="REJECTED" />
              <el-option label="已取消" value="CANCELLED" />
            </el-select>
          </div>
        </template>
        <el-table v-loading="loading" :data="list" stripe>
          <el-table-column label="物品" min-width="200">
            <template #default="{ row }">
              <div class="item-cell">
                <el-image
                  v-if="row.listingCoverUri"
                  :src="resolveAvatarUrl(row.listingCoverUri)"
                  fit="cover"
                  class="thumb"
                />
                <span class="link" @click="router.push(`/listings/${row.listingId}`)">{{ row.listingTitle }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.participationStatus)">{{ statusLabel(row.participationStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="applyMessage" label="备注" min-width="160" show-overflow-tooltip />
          <el-table-column prop="appliedAt" label="申请时间" width="170" />
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.participationStatus === 'PENDING'" link type="warning" @click="onCancel(row)">
                取消
              </el-button>
              <el-button v-if="row.participationStatus === 'ACCEPTED'" link type="primary" @click="showContact(row)">
                查看联系方式
              </el-button>
              <el-button link type="primary" @click="router.push(`/listings/${row.listingId}`)">查看物品</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="pager">
          <el-pagination
            v-model:current-page="page"
            :page-size="size"
            :total="total"
            layout="total, prev, pager, next"
            @current-change="onPageChange"
          />
        </div>
      </el-card>
    </main>
    <el-dialog v-model="contactVisible" title="发布者联系方式" width="400px">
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
  max-width: 1000px;
  margin: 24px auto;
  padding: 0 24px;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.item-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.thumb {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  flex-shrink: 0;
}
.link {
  cursor: pointer;
  color: var(--el-color-primary);
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
.contact {
  font-size: 16px;
  word-break: break-all;
}
</style>
