<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  clearAdminSiteLogo,
  fetchAdminSiteBranding,
  updateAdminSiteBranding,
  uploadAdminSiteLogo,
} from '@/api/settings'
import { resolveAvatarUrl } from '@/utils/avatar'
import { setSiteBranding } from '@/stores/siteBranding'
import { MAX_IMAGE_BYTES, MAX_IMAGE_MB } from '@/constants/upload'

const loading = ref(false)
const saving = ref(false)
const logoUploading = ref(false)

const form = reactive({
  pageTitle: '',
  brandTitle: '',
})

const brandLogoUri = ref<string | null>(null)

const logoPreview = computed(() => resolveAvatarUrl(brandLogoUri.value))

function applyForm(data: { pageTitle: string; brandTitle: string; brandLogoUri?: string | null }) {
  form.pageTitle = data.pageTitle
  form.brandTitle = data.brandTitle
  brandLogoUri.value = data.brandLogoUri ?? null
  setSiteBranding(data)
}

async function load() {
  loading.value = true
  try {
    const res = await fetchAdminSiteBranding()
    if (res.code === 200 && res.data) {
      applyForm(res.data)
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSave() {
  if (!form.pageTitle.trim() || !form.brandTitle.trim()) {
    ElMessage.warning('请填写网站标题和左上角标题')
    return
  }
  saving.value = true
  try {
    const res = await updateAdminSiteBranding({
      pageTitle: form.pageTitle.trim(),
      brandTitle: form.brandTitle.trim(),
    })
    if (res.code === 200 && res.data) {
      applyForm(res.data)
      ElMessage.success('已保存')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function beforeLogoUpload(file: File) {
  const ok = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)
  if (!ok) {
    ElMessage.warning('仅支持 jpg、png、gif、webp')
    return false
  }
  if (file.size > MAX_IMAGE_BYTES) {
    ElMessage.warning(`图片不能超过 ${MAX_IMAGE_MB}MB`)
    return false
  }
  return true
}

async function onLogoUpload(opt: { file: File }) {
  logoUploading.value = true
  try {
    const res = await uploadAdminSiteLogo(opt.file)
    if (res.code === 200 && res.data) {
      applyForm(res.data)
      ElMessage.success('站点图标已更新')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '上传失败')
  } finally {
    logoUploading.value = false
  }
}

async function onClearLogo() {
  try {
    await ElMessageBox.confirm('确定删除站点图标？删除后将显示文字图标。', '提示', { type: 'warning' })
    const res = await clearAdminSiteLogo()
    if (res.code === 200 && res.data) {
      applyForm(res.data)
      ElMessage.success('已删除站点图标')
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <h2 class="page-title">网站基本信息</h2>
    <p class="page-desc">配置浏览器标签页标题、前台左上角标题与图标。</p>

    <el-card shadow="never" class="card">
      <el-form label-width="120px" class="form" @submit.prevent="onSave">
        <el-form-item label="网站标题">
          <el-input
            v-model="form.pageTitle"
            maxlength="64"
            placeholder="显示在浏览器标签页"
            show-word-limit
          />
          <div class="hint">对应浏览器标签页标题（document.title）</div>
        </el-form-item>
        <el-form-item label="左上角标题">
          <el-input
            v-model="form.brandTitle"
            maxlength="64"
            placeholder="显示在顶栏左侧"
            show-word-limit
          />
          <div class="hint">前台导航栏左侧文字；未上传图标时取首字作为占位图标</div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" native-type="submit">保存标题</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="card">
      <template #header>左上角图标</template>
      <div class="logo-row">
        <div class="logo-preview-wrap">
          <img v-if="logoPreview" :src="logoPreview" alt="" class="logo-preview" />
          <span v-else class="logo-placeholder">{{ form.brandTitle?.charAt(0) || '闲' }}</span>
        </div>
        <div class="logo-actions">
          <el-upload
            :show-file-list="false"
            accept="image/jpeg,image/png,image/gif,image/webp"
            :before-upload="beforeLogoUpload"
            :http-request="onLogoUpload"
            :disabled="logoUploading"
          >
            <el-button type="primary" :loading="logoUploading">上传图标</el-button>
          </el-upload>
          <el-button :disabled="logoUploading || !brandLogoUri" @click="onClearLogo">删除图标</el-button>
          <p class="hint">建议正方形图片，将同步用作浏览器 favicon。</p>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.page-title {
  margin: 0 0 8px;
  font-size: 20px;
  color: #303133;
}

.page-desc {
  margin: 0 0 20px;
  color: #909399;
  font-size: 14px;
}

.card {
  margin-bottom: 16px;
}

.form {
  max-width: 560px;
}

.hint {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}

.logo-row {
  display: flex;
  align-items: flex-start;
  gap: 24px;
}

.logo-preview-wrap {
  flex-shrink: 0;
}

.logo-preview {
  width: 64px;
  height: 64px;
  border-radius: 12px;
  object-fit: cover;
  border: 1px solid #ebeef5;
}

.logo-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 12px;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
}

.logo-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
}
</style>
