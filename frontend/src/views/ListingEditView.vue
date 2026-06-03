<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchEnabledTaxonomies, type TaxonomyVO } from '@/api/taxonomy'
import { taxonomyToCascaderOptions } from '@/utils/taxonomy'
import {
  addListingAttachment,
  deleteListingAttachment,
  fetchListingDetail,
  resubmitListing,
  updateListing,
  withdrawListing,
  type ListingDetailVO,
} from '@/api/listing'
import { resolveAvatarUrl } from '@/utils/avatar'
import AppHeader from '@/components/AppHeader.vue'
import { MAX_IMAGE_BYTES, MAX_IMAGE_MB } from '@/constants/upload'

const route = useRoute()
const router = useRouter()
const listingId = computed(() => Number(route.params.id))
const loading = ref(false)
const saving = ref(false)
const detail = ref<ListingDetailVO | null>(null)
const taxonomies = ref<TaxonomyVO[]>([])

const form = reactive({
  taxonomyId: undefined as number | undefined,
  title: '',
  description: '',
  contactSnapshot: '',
})

const editable = computed(() => {
  if (!detail.value) return false
  return detail.value.moderationStatus === 'PENDING' || detail.value.moderationStatus === 'REJECTED'
})

const canResubmit = computed(() => detail.value?.moderationStatus === 'REJECTED')

const canRequestRevision = computed(() => {
  if (!detail.value) return false
  return (
    detail.value.moderationStatus === 'APPROVED' &&
    (detail.value.tradeStatus === 'OPEN' || detail.value.tradeStatus === 'IN_PROGRESS')
  )
})

const isRevisionPending = computed(
  () =>
    detail.value?.moderationStatus === 'PENDING' &&
    detail.value?.currentReview?.caseType === 'CONTENT_REVISION',
)

const canWithdraw = computed(() => {
  if (!detail.value) return false
  return (
    detail.value.moderationStatus === 'APPROVED' &&
    (detail.value.tradeStatus === 'OPEN' || detail.value.tradeStatus === 'IN_PROGRESS')
  )
})

const readOnly = computed(() => !editable.value)

async function loadDetail() {
  loading.value = true
  try {
    const res = await fetchListingDetail(listingId.value)
    if (res.code === 200 && res.data) {
      detail.value = res.data
      form.taxonomyId = res.data.taxonomyId
      form.title = res.data.title
      form.description = res.data.description
      form.contactSnapshot = res.data.contactSnapshot
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
    router.push('/my/listings')
  } finally {
    loading.value = false
  }
}

async function saveText() {
  if (!form.taxonomyId) {
    ElMessage.warning('请选择分类')
    return
  }
  saving.value = true
  try {
    const res = await updateListing(listingId.value, {
      taxonomyId: form.taxonomyId,
      title: form.title.trim(),
      description: form.description.trim(),
      contactSnapshot: form.contactSnapshot.trim(),
    })
    if (res.code === 200 && res.data) {
      detail.value = res.data
      ElMessage.success('已保存')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function beforeUpload(file: File) {
  const ok = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)
  if (!ok) {
    ElMessage.warning('仅支持 jpg、png、gif、webp')
    return false
  }
  if (file.size > MAX_IMAGE_BYTES) {
    ElMessage.warning(`单张不能超过 ${MAX_IMAGE_MB}MB`)
    return false
  }
  return true
}

function handleAddImage(opt: { file: File }) {
  onAddImage(opt.file)
}

async function onAddImage(file: File) {
  try {
    const res = await addListingAttachment(listingId.value, file)
    if (res.code === 200 && res.data) {
      detail.value = res.data
      ElMessage.success('图片已添加')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '上传失败')
  }
}

async function removeImage(attachmentId: number) {
  try {
    const res = await deleteListingAttachment(listingId.value, attachmentId)
    if (res.code === 200 && res.data) {
      detail.value = res.data
      ElMessage.success('已删除')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '删除失败')
  }
}

async function withdraw() {
  try {
    const { value } = await ElMessageBox.prompt('下架后前台不再展示。可填写原因（选填）', '下架物品', {
      confirmButtonText: '确定下架',
      cancelButtonText: '取消',
    })
    const res = await withdrawListing(listingId.value, value?.trim())
    if (res.code === 200 && res.data) {
      detail.value = res.data
      ElMessage.success('已下架')
      router.push('/my/listings')
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '下架失败')
  }
}

async function resubmit() {
  try {
    const res = await resubmitListing(listingId.value)
    if (res.code === 200 && res.data) {
      detail.value = res.data
      ElMessage.success('已再次提交审核')
      router.push('/my/listings')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '提交失败')
  }
}

async function startRevision() {
  try {
    await ElMessageBox.confirm(
      '提交后物品将从前台隐藏，直至管理员审核通过。您可继续修改标题、描述、图片等内容。',
      '申请修改审核',
      { confirmButtonText: '开始修改', cancelButtonText: '取消', type: 'warning' },
    )
    const res = await resubmitListing(listingId.value)
    if (res.code === 200 && res.data) {
      detail.value = res.data
      form.taxonomyId = res.data.taxonomyId
      form.title = res.data.title
      form.description = res.data.description
      form.contactSnapshot = res.data.contactSnapshot
      ElMessage.success('已进入修改审核，请保存您的修改')
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '提交失败')
  }
}

onMounted(async () => {
  const taxRes = await fetchEnabledTaxonomies()
  if (taxRes.code === 200) {
    taxonomies.value = taxRes.data ?? []
  }
  await loadDetail()
})
</script>

<template>
  <div class="page">
    <AppHeader />
    <main v-loading="loading" class="main">
      <el-card v-if="detail" shadow="never">
        <template #header>
          <div class="toolbar">
            <span>{{ readOnly ? '查看发布' : '编辑发布' }}</span>
            <el-button @click="router.push('/my/listings')">返回列表</el-button>
          </div>
        </template>
        <el-alert
          v-if="detail.moderationStatus === 'REJECTED' && detail.currentReview?.rejectReason"
          type="error"
          :title="'驳回原因：' + detail.currentReview.rejectReason"
          show-icon
          class="alert"
        />
        <el-alert
          v-if="isRevisionPending"
          type="warning"
          title="内容修改审核中：前台暂不展示，请保存修改后等待管理员审核。"
          show-icon
          class="alert"
        />
        <el-alert
          v-if="canRequestRevision"
          type="info"
          title="物品已通过审核。如需修改内容，请先「申请修改审核」，审核通过前前台将隐藏该物品。"
          show-icon
          class="alert"
        />
        <el-alert
          v-if="detail.tradeStatus === 'WITHDRAWN'"
          type="info"
          :title="
            '已下架' +
            (detail.offShelfReason ? '：' + detail.offShelfReason : '') +
            (detail.offShelfAt ? '（' + detail.offShelfAt + '）' : '')
          "
          show-icon
          class="alert"
        />
        <el-form label-width="90px" style="max-width: 640px">
          <el-form-item label="分类">
            <el-cascader
              v-model="form.taxonomyId"
              :options="taxonomyToCascaderOptions(taxonomies)"
              :props="{ emitPath: false, checkStrictly: true }"
              :disabled="readOnly"
              clearable
              filterable
              placeholder="请选择分类"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="标题">
            <el-input v-model="form.title" :disabled="readOnly" maxlength="128" />
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="form.description" :disabled="readOnly" type="textarea" :rows="5" />
          </el-form-item>
          <el-form-item label="联系方式">
            <el-input v-model="form.contactSnapshot" :disabled="readOnly" />
          </el-form-item>
          <el-form-item v-if="editable" label="图片">
            <div class="images">
              <div v-for="att in detail.attachments" :key="att.id" class="img-item">
                <el-image :src="resolveAvatarUrl(att.uri)" fit="cover" class="thumb" />
                <el-tag v-if="att.cover" size="small" type="success">封面</el-tag>
                <el-button
                  v-if="(detail.attachments?.length ?? 0) > 1"
                  type="danger"
                  link
                  @click="removeImage(att.id)"
                >
                  删除
                </el-button>
              </div>
              <el-upload
                v-if="(detail.attachments?.length ?? 0) < 9"
                :show-file-list="false"
                accept="image/jpeg,image/png,image/gif,image/webp"
                :before-upload="beforeUpload"
                :http-request="handleAddImage"
              >
                <el-button type="primary" link>添加图片</el-button>
              </el-upload>
            </div>
          </el-form-item>
          <el-form-item v-else label="图片">
            <div class="images">
              <el-image
                v-for="att in detail.attachments"
                :key="att.id"
                :src="resolveAvatarUrl(att.uri)"
                fit="cover"
                class="thumb"
              />
            </div>
          </el-form-item>
          <el-form-item v-if="editable">
            <el-button type="primary" :loading="saving" @click="saveText">保存文字信息</el-button>
            <el-button v-if="canResubmit" type="warning" @click="resubmit">再次提交审核</el-button>
          </el-form-item>
          <el-form-item v-if="canRequestRevision">
            <el-button type="warning" @click="startRevision">申请修改审核</el-button>
          </el-form-item>
          <el-form-item v-if="canWithdraw">
            <el-button type="danger" plain @click="withdraw">下架物品</el-button>
          </el-form-item>
        </el-form>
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
  max-width: 900px;
  margin: 24px auto;
  padding: 0 24px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.alert {
  margin-bottom: 16px;
}
.images {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: flex-start;
}
.img-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}
.thumb {
  width: 80px;
  height: 80px;
  border-radius: 4px;
}
</style>
