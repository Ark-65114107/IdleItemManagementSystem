<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import AppHeader from '@/components/AppHeader.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { fetchCurrentUser, type UserVO } from '@/api/auth'
import { deleteMyAvatar, updateProfile, uploadMyAvatar } from '@/api/profile'
import { MAX_IMAGE_BYTES, MAX_IMAGE_MB } from '@/constants/upload'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const avatarUploading = ref(false)
const user = ref<UserVO | null>(null)

const form = reactive({
  displayName: '',
  phone: '',
  email: '',
})

async function loadUser() {
  loading.value = true
  try {
    const res = await fetchCurrentUser()
    if (res.code === 200 && res.data) {
      user.value = res.data
      form.displayName = res.data.displayName
      form.phone = res.data.phone || ''
      form.email = res.data.email || ''
    }
  } finally {
    loading.value = false
  }
}

function beforeAvatarUpload(file: File) {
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

async function onAvatarUpload(opt: { file: File }) {
  avatarUploading.value = true
  try {
    const res = await uploadMyAvatar(opt.file)
    if (res.code === 200 && res.data) {
      user.value = res.data
      ElMessage.success('头像已更新')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '上传失败')
  } finally {
    avatarUploading.value = false
  }
}

async function onRemoveAvatar() {
  try {
    await ElMessageBox.confirm('确定恢复为默认头像？', '提示', { type: 'warning' })
    const res = await deleteMyAvatar()
    if (res.code === 200 && res.data) {
      user.value = res.data
      ElMessage.success('已恢复默认头像')
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function onSave() {
  if (!form.displayName.trim()) {
    ElMessage.warning('请填写昵称')
    return
  }
  saving.value = true
  try {
    const res = await updateProfile({
      displayName: form.displayName.trim(),
      phone: form.phone.trim() || undefined,
      email: form.email.trim() || undefined,
    })
    if (res.code === 200 && res.data) {
      user.value = res.data
      ElMessage.success('资料已保存')
      router.push('/profile')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(loadUser)
</script>

<template>
  <div class="page">
    <AppHeader />
    <main v-loading="loading" class="main">
      <el-card shadow="never" class="card">
        <template #header>
          <div class="card-head">
            <span>修改个人资料</span>
            <el-button link type="primary" @click="router.push('/profile')">返回个人中心</el-button>
          </div>
        </template>

        <div v-if="user" class="avatar-row">
          <UserAvatar :uri="user.displayAvatarUri" :size="72" />
          <div class="avatar-actions">
            <el-upload
              :show-file-list="false"
              accept="image/jpeg,image/png,image/gif,image/webp"
              :before-upload="beforeAvatarUpload"
              :http-request="onAvatarUpload"
              :disabled="avatarUploading"
            >
              <el-button type="primary" :loading="avatarUploading">更换头像</el-button>
            </el-upload>
            <el-button :disabled="avatarUploading" @click="onRemoveAvatar">恢复默认</el-button>
          </div>
        </div>

        <el-form label-width="80px" class="form" @submit.prevent="onSave">
          <el-form-item label="登录名">
            <el-input :model-value="user?.loginName" disabled />
          </el-form-item>
          <el-form-item label="昵称" required>
            <el-input v-model="form.displayName" maxlength="64" placeholder="请输入昵称" />
          </el-form-item>
          <el-form-item label="手机">
            <el-input v-model="form.phone" maxlength="20" placeholder="选填" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" maxlength="128" placeholder="选填" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" native-type="submit">保存</el-button>
            <el-button @click="router.push('/profile')">取消</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </main>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f3f5f9;
}

.main {
  max-width: 560px;
  margin: 0 auto;
  padding: 24px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.avatar-row {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 24px;
  padding-bottom: 24px;
  border-bottom: 1px solid #f0f2f5;
}

.avatar-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.form {
  max-width: 480px;
}
</style>
