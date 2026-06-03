<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import type { UploadFile, UploadUserFile } from 'element-plus'
import { fetchEnabledTaxonomies, type TaxonomyVO } from '@/api/taxonomy'
import { taxonomyToCascaderOptions } from '@/utils/taxonomy'
import { createListing } from '@/api/listing'
import { fetchCurrentUser } from '@/api/auth'
import AppHeader from '@/components/AppHeader.vue'
import { MAX_IMAGE_BYTES, MAX_IMAGE_MB, MAX_LISTING_IMAGES } from '@/constants/upload'

const router = useRouter()
const taxonomies = ref<TaxonomyVO[]>([])
const submitting = ref(false)
const fileList = ref<UploadUserFile[]>([])

const form = reactive({
  taxonomyId: undefined as number | undefined,
  title: '',
  description: '',
  contactSnapshot: '',
})

onMounted(async () => {
  try {
    const [taxRes, userRes] = await Promise.all([fetchEnabledTaxonomies(), fetchCurrentUser()])
    if (taxRes.code === 200) {
      taxonomies.value = taxRes.data ?? []
    }
    if (userRes.code === 200 && userRes.data?.phone) {
      form.contactSnapshot = userRes.data.phone
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
  }
})

function beforeUpload(file: File) {
  const ok = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)
  if (!ok) {
    ElMessage.warning('仅支持 jpg、png、gif、webp')
    return false
  }
  if (file.size > MAX_IMAGE_BYTES) {
    ElMessage.warning(`单张图片不能超过 ${MAX_IMAGE_MB}MB`)
    return false
  }
  if (fileList.value.length >= MAX_LISTING_IMAGES) {
    ElMessage.warning(`最多上传 ${MAX_LISTING_IMAGES} 张图片`)
    return false
  }
  return false
}

function onFileChange(_uploadFile: UploadFile, uploadFiles: UploadUserFile[]) {
  fileList.value = uploadFiles
}

async function submit() {
  if (!form.taxonomyId) {
    ElMessage.warning('请选择分类')
    return
  }
  if (!form.title.trim() || !form.description.trim() || !form.contactSnapshot.trim()) {
    ElMessage.warning('请填写完整信息')
    return
  }
  const files: File[] = []
  for (const item of fileList.value) {
    if (item.raw) {
      files.push(item.raw)
    }
  }
  if (files.length === 0) {
    ElMessage.warning('请至少上传一张图片')
    return
  }
  submitting.value = true
  try {
    const res = await createListing(
      {
        taxonomyId: form.taxonomyId,
        title: form.title.trim(),
        description: form.description.trim(),
        contactSnapshot: form.contactSnapshot.trim(),
        coverSortNo: 0,
      },
      files,
    )
    if (res.code === 200) {
      ElMessage.success('已提交审核')
      router.push('/my/listings')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '发布失败')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="page">
    <AppHeader />
    <main class="main">
      <el-card shadow="never" class="card">
        <template #header>
          <span>发布闲置物品</span>
        </template>
        <el-form label-width="90px" style="max-width: 640px">
          <el-form-item label="分类">
            <el-cascader
              v-model="form.taxonomyId"
              :options="taxonomyToCascaderOptions(taxonomies)"
              :props="{ emitPath: false, checkStrictly: true }"
              clearable
              filterable
              placeholder="请选择分类（最多三级，可选任意层级）"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="标题">
            <el-input v-model="form.title" maxlength="128" show-word-limit />
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="form.description" type="textarea" :rows="5" maxlength="5000" show-word-limit />
          </el-form-item>
          <el-form-item label="联系方式">
            <el-input v-model="form.contactSnapshot" maxlength="64" />
          </el-form-item>
          <el-form-item label="图片">
            <el-upload
              v-model:file-list="fileList"
              list-type="picture-card"
              accept="image/jpeg,image/png,image/gif,image/webp"
              :auto-upload="false"
              :before-upload="beforeUpload"
              :on-change="onFileChange"
              multiple
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
            <div class="hint">
              至少 1 张，最多 {{ MAX_LISTING_IMAGES }} 张，单张不超过 {{ MAX_IMAGE_MB }}MB；上传后服务端自动压缩（长边不超过 1920px）
            </div>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="submit">提交审核</el-button>
            <el-button @click="router.push('/my/listings')">取消</el-button>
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
.hint {
  color: #909399;
  font-size: 12px;
  margin-top: 8px;
}
</style>
