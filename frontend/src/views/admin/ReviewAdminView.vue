<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  approveReview,
  fetchPendingReviews,
  fetchReviewDetail,
  rejectReview,
  type ReviewCaseDetailVO,
  type ReviewPendingVO,
} from '@/api/adminReview'
import { resolveAvatarUrl } from '@/utils/avatar'

const loading = ref(false)
const list = ref<ReviewPendingVO[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const caseStatusFilter = ref('PENDING')

const drawerVisible = ref(false)
const detailLoading = ref(false)
const caseDetail = ref<ReviewCaseDetailVO | null>(null)

const rejectVisible = ref(false)
const rejectReason = ref('')
const rejectingCaseId = ref<number | null>(null)

const isPendingView = computed(() => caseStatusFilter.value === 'PENDING')

function caseTypeLabel(type: string) {
  if (type === 'INITIAL_PUBLISH') return '首次发布'
  if (type === 'CONTENT_REVISION') return '内容修订'
  return type
}

function caseStatusLabel(status: string) {
  if (status === 'PENDING') return '待审核'
  if (status === 'APPROVED') return '已通过'
  if (status === 'REJECTED') return '已驳回'
  return status
}

function caseStatusTagType(status: string) {
  if (status === 'PENDING') return 'warning'
  if (status === 'APPROVED') return 'success'
  if (status === 'REJECTED') return 'danger'
  return 'info'
}

async function loadList() {
  loading.value = true
  try {
    const res = await fetchPendingReviews({
      caseStatus: caseStatusFilter.value,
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
  drawerVisible.value = false
  loadList()
}

async function openDetail(row: ReviewPendingVO) {
  drawerVisible.value = true
  detailLoading.value = true
  caseDetail.value = null
  try {
    const res = await fetchReviewDetail(row.caseId)
    if (res.code === 200) {
      caseDetail.value = res.data ?? null
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载详情失败')
  } finally {
    detailLoading.value = false
  }
}

async function approve(row: ReviewPendingVO) {
  try {
    await ElMessageBox.confirm(`确定通过「${row.titleSnapshot}」？`, '审核通过', { type: 'success' })
    const res = await approveReview(row.caseId)
    if (res.code === 200) {
      ElMessage.success('已通过')
      drawerVisible.value = false
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

function openReject(row: ReviewPendingVO) {
  rejectingCaseId.value = row.caseId
  rejectReason.value = ''
  rejectVisible.value = true
}

async function submitReject() {
  if (rejectingCaseId.value == null) return
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  try {
    const res = await rejectReview(rejectingCaseId.value, rejectReason.value.trim())
    if (res.code === 200) {
      ElMessage.success('已驳回')
      rejectVisible.value = false
      drawerVisible.value = false
      await loadList()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

function onPageChange(p: number) {
  page.value = p
  loadList()
}

onMounted(loadList)
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <span>审核管理</span>
        <el-radio-group v-model="caseStatusFilter" @change="onFilterChange">
          <el-radio-button value="PENDING">待审核</el-radio-button>
          <el-radio-button value="APPROVED">已通过</el-radio-button>
        </el-radio-group>
      </div>
    </template>
    <el-table v-loading="loading" :data="list" stripe @row-click="openDetail">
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
      <el-table-column prop="titleSnapshot" label="标题" min-width="140" />
      <el-table-column prop="taxonomyName" label="分类" width="96" />
      <el-table-column prop="ownerDisplayName" label="发布者" width="96" />
      <el-table-column label="类型" width="96">
        <template #default="{ row }">{{ caseTypeLabel(row.caseType) }}</template>
      </el-table-column>
      <el-table-column label="工单状态" width="96">
        <template #default="{ row }">
          <el-tag :type="caseStatusTagType(row.caseStatus || caseStatusFilter)">
            {{ caseStatusLabel(row.caseStatus || caseStatusFilter) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        :prop="isPendingView ? 'submittedAt' : 'reviewedAt'"
        :label="isPendingView ? '提交时间' : '审核时间'"
        width="170"
      />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click.stop="openDetail(row)">详情</el-button>
          <template v-if="isPendingView">
            <el-button link type="success" @click.stop="approve(row)">通过</el-button>
            <el-button link type="danger" @click.stop="openReject(row)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && list.length === 0" :description="isPendingView ? '暂无待审核工单' : '暂无已通过工单'" />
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

  <el-drawer v-model="drawerVisible" title="审核详情" size="480px">
    <div v-loading="detailLoading">
      <template v-if="caseDetail">
        <p>
          <strong>工单状态：</strong>
          <el-tag :type="caseStatusTagType(caseDetail.caseStatus)">{{ caseStatusLabel(caseDetail.caseStatus) }}</el-tag>
        </p>
        <p v-if="caseDetail.rejectReason"><strong>驳回原因：</strong>{{ caseDetail.rejectReason }}</p>
        <p><strong>标题：</strong>{{ caseDetail.listing.title }}</p>
        <p><strong>分类：</strong>{{ caseDetail.listing.taxonomyName }}</p>
        <p><strong>发布者：</strong>{{ caseDetail.listing.ownerDisplayName }}</p>
        <p><strong>联系方式：</strong>{{ caseDetail.listing.contactSnapshot }}</p>
        <p><strong>描述：</strong></p>
        <p class="desc">{{ caseDetail.listing.description }}</p>
        <div class="images">
          <el-image
            v-for="att in caseDetail.listing.attachments"
            :key="att.id"
            :src="resolveAvatarUrl(att.uri)"
            fit="cover"
            class="thumb"
          />
        </div>
        <div v-if="caseDetail.caseStatus === 'PENDING'" class="drawer-actions">
          <el-button
            type="success"
            @click="
              approve({
                caseId: caseDetail.caseId,
                listingId: caseDetail.listingId,
                titleSnapshot: caseDetail.titleSnapshot,
                caseSeq: caseDetail.caseSeq,
                caseType: caseDetail.caseType,
              })
            "
          >
            通过
          </el-button>
          <el-button
            type="danger"
            @click="
              openReject({
                caseId: caseDetail.caseId,
                listingId: caseDetail.listingId,
                titleSnapshot: caseDetail.titleSnapshot,
                caseSeq: caseDetail.caseSeq,
                caseType: caseDetail.caseType,
              })
            "
          >
            驳回
          </el-button>
        </div>
      </template>
    </div>
  </el-drawer>

  <el-dialog v-model="rejectVisible" title="驳回原因" width="420px">
    <el-input v-model="rejectReason" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请填写驳回原因" />
    <template #footer>
      <el-button @click="rejectVisible = false">取消</el-button>
      <el-button type="danger" @click="submitReject">确定驳回</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
.desc {
  white-space: pre-wrap;
  color: #606266;
  font-size: 14px;
}
.images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.thumb {
  width: 72px;
  height: 72px;
  border-radius: 4px;
}
.drawer-actions {
  margin-top: 24px;
  display: flex;
  gap: 12px;
}
</style>
