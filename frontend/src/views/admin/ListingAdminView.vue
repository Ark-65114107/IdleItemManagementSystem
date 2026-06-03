<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchAdminListings, forceOffShelfListing, type AdminListingSummaryVO } from '@/api/adminListing'
import { resolveAvatarUrl } from '@/utils/avatar'

const loading = ref(false)
const list = ref<AdminListingSummaryVO[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const moderationFilter = ref('')
const tradeFilter = ref('')

function modLabel(s: string) {
  if (s === 'PENDING') return '待审核'
  if (s === 'APPROVED') return '已通过'
  if (s === 'REJECTED') return '已驳回'
  return s
}

function tradeLabel(s: string) {
  if (s === 'OPEN') return '可申请'
  if (s === 'IN_PROGRESS') return '处理中'
  if (s === 'COMPLETED') return '已完成'
  if (s === 'WITHDRAWN') return '已下架'
  return s
}

function canForceOff(row: AdminListingSummaryVO) {
  return (
    row.moderationStatus === 'APPROVED' &&
    (row.tradeStatus === 'OPEN' || row.tradeStatus === 'IN_PROGRESS')
  )
}

async function loadList() {
  loading.value = true
  try {
    const res = await fetchAdminListings({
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

function onFilterChange() {
  page.value = 1
  loadList()
}

async function onForceOff(row: AdminListingSummaryVO) {
  try {
    const { value } = await ElMessageBox.prompt('请填写强制下架原因', '强制下架', {
      confirmButtonText: '确定下架',
      cancelButtonText: '取消',
      inputPattern: /\S+/,
      inputErrorMessage: '原因不能为空',
    })
    const res = await forceOffShelfListing(row.id, value.trim())
    if (res.code === 200) {
      ElMessage.success('已强制下架')
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

onMounted(loadList)
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <span>发布监管</span>
        <div class="filters">
          <el-select
            v-model="moderationFilter"
            placeholder="审核状态"
            clearable
            style="width: 120px"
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
            style="width: 120px"
            @change="onFilterChange"
          >
            <el-option label="可申请" value="OPEN" />
            <el-option label="处理中" value="IN_PROGRESS" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已下架" value="WITHDRAWN" />
          </el-select>
        </div>
      </div>
    </template>
    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column label="封面" width="72">
        <template #default="{ row }">
          <el-image
            v-if="row.coverUri"
            :src="resolveAvatarUrl(row.coverUri)"
            fit="cover"
            style="width: 48px; height: 48px; border-radius: 4px"
          />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="140" />
      <el-table-column prop="ownerDisplayName" label="发布者" width="100" />
      <el-table-column label="审核" width="88">
        <template #default="{ row }">{{ modLabel(row.moderationStatus) }}</template>
      </el-table-column>
      <el-table-column label="业务" width="88">
        <template #default="{ row }">{{ tradeLabel(row.tradeStatus) }}</template>
      </el-table-column>
      <el-table-column prop="offShelfReason" label="下架说明" min-width="120" show-overflow-tooltip />
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button v-if="canForceOff(row)" link type="danger" @click="onForceOff(row)">强制下架</el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadList"
      />
    </div>
  </el-card>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.filters {
  display: flex;
  gap: 8px;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
