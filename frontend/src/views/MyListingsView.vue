<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchMyListings, withdrawListing, type ListingSummaryVO } from '@/api/listing'
import { resolveAvatarUrl } from '@/utils/avatar'
import AppHeader from '@/components/AppHeader.vue'

const router = useRouter()
const loading = ref(false)
const list = ref<ListingSummaryVO[]>([])
const moderationFilter = ref('')
const tradeFilter = ref('')
const total = ref(0)
const page = ref(1)
const size = ref(10)

function modLabel(status: string) {
  if (status === 'PENDING') return '待审核'
  if (status === 'APPROVED') return '已通过'
  if (status === 'REJECTED') return '已驳回'
  return status
}

function modTagType(status: string) {
  if (status === 'PENDING') return 'warning'
  if (status === 'APPROVED') return 'success'
  if (status === 'REJECTED') return 'danger'
  return 'info'
}

function tradeLabel(status: string) {
  if (status === 'OPEN') return '可申请'
  if (status === 'IN_PROGRESS') return '处理中'
  if (status === 'COMPLETED') return '已完成'
  if (status === 'WITHDRAWN') return '已下架'
  return status
}

function canEdit(row: ListingSummaryVO) {
  return row.moderationStatus === 'PENDING' || row.moderationStatus === 'REJECTED'
}

function canRequestRevision(row: ListingSummaryVO) {
  return (
    row.moderationStatus === 'APPROVED' &&
    (row.tradeStatus === 'OPEN' || row.tradeStatus === 'IN_PROGRESS')
  )
}

function canWithdraw(row: ListingSummaryVO) {
  return (
    row.moderationStatus === 'APPROVED' &&
    (row.tradeStatus === 'OPEN' || row.tradeStatus === 'IN_PROGRESS')
  )
}

async function onWithdraw(row: ListingSummaryVO) {
  try {
    const { value } = await ElMessageBox.prompt('下架后前台不再展示，待处理申请将自动拒绝。可填写原因（选填）', '下架物品', {
      confirmButtonText: '确定下架',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：已送出 / 暂不分享',
    })
    const res = await withdrawListing(row.id, value?.trim())
    if (res.code === 200) {
      ElMessage.success('已下架')
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '下架失败')
  }
}

async function loadList() {
  loading.value = true
  try {
    const res = await fetchMyListings({
      moderationStatus: moderationFilter.value || undefined,
      tradeStatus: tradeFilter.value || undefined,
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

function onPageChange(p: number) {
  page.value = p
  loadList()
}

function onFilterChange() {
  page.value = 1
  loadList()
}

function showCompletedOnly() {
  tradeFilter.value = 'COMPLETED'
  moderationFilter.value = ''
  onFilterChange()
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
            <span>我的发布</span>
            <div class="actions">
              <el-select
                v-model="moderationFilter"
                placeholder="审核状态"
                clearable
                style="width: 130px"
                @change="onFilterChange"
              >
                <el-option label="待审核" value="PENDING" />
                <el-option label="已通过" value="APPROVED" />
                <el-option label="已驳回" value="REJECTED" />
              </el-select>
              <el-select
                v-model="tradeFilter"
                placeholder="业务状态"
                clearable
                style="width: 130px"
                @change="onFilterChange"
              >
                <el-option label="可申请" value="OPEN" />
                <el-option label="处理中" value="IN_PROGRESS" />
                <el-option label="已完成" value="COMPLETED" />
                <el-option label="已下架" value="WITHDRAWN" />
              </el-select>
              <el-button :type="tradeFilter === 'COMPLETED' ? 'success' : 'default'" @click="showCompletedOnly">
                只看已完成
              </el-button>
              <el-button type="primary" @click="router.push('/publish')">发布闲置</el-button>
            </div>
          </div>
        </template>
        <el-table v-loading="loading" :data="list" stripe>
          <el-table-column label="封面" width="80">
            <template #default="{ row }">
              <el-image
                v-if="row.coverUri"
                :src="resolveAvatarUrl(row.coverUri)"
                fit="cover"
                style="width: 48px; height: 48px; border-radius: 4px"
              />
              <span v-else class="no-cover">无图</span>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="标题" min-width="160" />
          <el-table-column prop="taxonomyName" label="分类" width="100" />
          <el-table-column label="审核" width="90">
            <template #default="{ row }">
              <el-tag :type="modTagType(row.moderationStatus)">{{ modLabel(row.moderationStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="业务" width="90">
            <template #default="{ row }">
              <el-tag v-if="row.tradeStatus === 'COMPLETED'" type="info">{{ tradeLabel(row.tradeStatus) }}</el-tag>
              <el-tag v-else-if="row.tradeStatus === 'IN_PROGRESS'" type="warning">{{ tradeLabel(row.tradeStatus) }}</el-tag>
              <el-tag v-else-if="row.tradeStatus === 'OPEN'" type="success">{{ tradeLabel(row.tradeStatus) }}</el-tag>
              <span v-else>{{ tradeLabel(row.tradeStatus) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="说明" min-width="140">
            <template #default="{ row }">
              <span v-if="row.tradeStatus === 'WITHDRAWN' && row.offShelfReason" class="muted">{{ row.offShelfReason }}</span>
              <span v-else-if="row.rejectReason" class="reject">{{ row.rejectReason }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="170" />
          <el-table-column label="操作" width="280" fixed="right">
            <template #default="{ row }">
              <el-button v-if="canWithdraw(row)" link type="danger" @click="onWithdraw(row)">下架</el-button>
              <el-button
                v-if="row.moderationStatus === 'APPROVED' && row.tradeStatus === 'IN_PROGRESS'"
                link
                type="warning"
                @click="router.push(`/my/listings/${row.id}/applications`)"
              >
                查看申请
              </el-button>
              <el-button v-if="canEdit(row)" link type="primary" @click="router.push(`/my/listings/${row.id}/edit`)">
                编辑
              </el-button>
              <el-button
                v-else-if="canRequestRevision(row)"
                link
                type="primary"
                @click="router.push(`/my/listings/${row.id}/edit`)"
              >
                修改
              </el-button>
              <el-button
                v-if="row.tradeStatus === 'COMPLETED'"
                link
                type="primary"
                @click="router.push(`/my/listings/${row.id}/applications`)"
              >
                申请记录
              </el-button>
              <el-button v-else-if="!canEdit(row) && !canRequestRevision(row)" link type="primary" @click="router.push(`/my/listings/${row.id}/edit`)">
                查看
              </el-button>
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
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f5f7fa;
}
.main {
  max-width: 1100px;
  margin: 24px auto;
  padding: 0 24px;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.actions {
  display: flex;
  gap: 12px;
  align-items: center;
}
.reject {
  color: #f56c6c;
  font-size: 13px;
}
.muted {
  color: #909399;
  font-size: 13px;
}
.no-cover {
  color: #909399;
  font-size: 12px;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
