<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createUser,
  deleteUser,
  deleteUserAvatar,
  fetchAllUsers,
  resetUserPassword,
  updateUser,
  updateUserStatus,
  uploadUserAvatar,
  type AdminUserVO,
} from '@/api/adminUser'
import { fetchCurrentUser } from '@/api/auth'
import { MAX_IMAGE_BYTES, MAX_IMAGE_MB } from '@/constants/upload'
import {
  clearAdminDefaultAvatar,
  fetchAdminDefaultAvatar,
  uploadAdminDefaultAvatar,
} from '@/api/settings'
import UserAvatar from '@/components/UserAvatar.vue'
import { invalidateDefaultAvatarCache, setDefaultAvatarUri } from '@/utils/defaultAvatarCache'

const loading = ref(false)
const list = ref<AdminUserVO[]>([])
const includeDeleted = ref(false)
const currentUserId = ref<number | null>(null)

const createVisible = ref(false)
const editVisible = ref(false)
const pwdVisible = ref(false)
const editingId = ref<number | null>(null)
const pwdUserId = ref<number | null>(null)

const createForm = reactive({
  loginName: '',
  password: '',
  displayName: '',
  phone: '',
  email: '',
  roleCode: 'MEMBER',
  accountState: 'ACTIVE',
})

const editForm = reactive({
  displayName: '',
  phone: '',
  email: '',
  roleCode: 'MEMBER',
  accountState: 'ACTIVE',
})

const pwdForm = reactive({
  newPassword: '',
  confirmPassword: '',
})

const defaultAvatarUri = ref<string | null>(null)
const defaultAvatarLoading = ref(false)
const editAvatarUri = ref<string | null>(null)

const adminCount = computed(() => list.value.filter((u) => !u.deleted && u.roleCode === 'ADMIN').length)

const isEditingSelf = computed(
  () => editingId.value != null && currentUserId.value != null && editingId.value === currentUserId.value,
)

function stateLabel(state: string) {
  if (state === 'ACTIVE') return '正常'
  if (state === 'FROZEN') return '冻结'
  if (state === 'CLOSED') return '关闭'
  return state
}

function stateTagType(state: string) {
  if (state === 'ACTIVE') return 'success'
  if (state === 'FROZEN') return 'danger'
  return 'info'
}

function isSelf(row: AdminUserVO) {
  return currentUserId.value != null && row.id === currentUserId.value
}

function canDelete(row: AdminUserVO) {
  if (row.deleted) return false
  if (isSelf(row)) return false
  if (row.roleCode === 'ADMIN' && adminCount.value <= 1) return false
  return true
}

async function loadCurrentUser() {
  try {
    const res = await fetchCurrentUser()
    if (res.code === 200 && res.data) {
      currentUserId.value = res.data.id
    }
  } catch {
    currentUserId.value = null
  }
}

async function loadDefaultAvatar() {
  defaultAvatarLoading.value = true
  try {
    const res = await fetchAdminDefaultAvatar()
    if (res.code === 200) {
      defaultAvatarUri.value = res.data?.uri ?? null
      setDefaultAvatarUri(defaultAvatarUri.value)
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载默认头像失败')
  } finally {
    defaultAvatarLoading.value = false
  }
}

function handleDefaultAvatarUpload(opt: { file: File }) {
  onDefaultAvatarChange(opt.file)
}

function handleEditAvatarUpload(opt: { file: File }) {
  onEditAvatarChange(opt.file)
}

async function onDefaultAvatarChange(file: File) {
  try {
    const res = await uploadAdminDefaultAvatar(file)
    if (res.code === 200) {
      defaultAvatarUri.value = res.data?.uri ?? null
      setDefaultAvatarUri(defaultAvatarUri.value)
      ElMessage.success('默认头像已更新')
      await loadList()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '上传失败')
  }
}

function beforeAvatarUpload(raw: File) {
  const ok = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(raw.type)
  if (!ok) {
    ElMessage.warning('仅支持 jpg、png、gif、webp')
    return false
  }
  if (raw.size > MAX_IMAGE_BYTES) {
    ElMessage.warning(`图片不能超过 ${MAX_IMAGE_MB}MB`)
    return false
  }
  return true
}

async function clearDefaultAvatar() {
  try {
    await ElMessageBox.confirm('恢复为系统占位头像？未设置个人头像的用户将显示占位图。', '提示', {
      type: 'warning',
    })
    const res = await clearAdminDefaultAvatar()
    if (res.code === 200) {
      defaultAvatarUri.value = null
      setDefaultAvatarUri(null)
      invalidateDefaultAvatarCache()
      ElMessage.success('已恢复占位')
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function onEditAvatarChange(file: File) {
  if (editingId.value == null) return
  try {
    const res = await uploadUserAvatar(editingId.value, file)
    if (res.code === 200 && res.data) {
      editAvatarUri.value = res.data.displayAvatarUri ?? null
      ElMessage.success('头像已更新')
      await loadList()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '上传失败')
  }
}

async function removeEditAvatar() {
  if (editingId.value == null) return
  try {
    const res = await deleteUserAvatar(editingId.value)
    if (res.code === 200 && res.data) {
      editAvatarUri.value =
        res.data.displayAvatarUri ?? res.data.avatarUri ?? defaultAvatarUri.value ?? null
      ElMessage.success('已恢复为默认头像')
      await loadList()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function loadList() {
  loading.value = true
  try {
    const res = await fetchAllUsers(includeDeleted.value)
    if (res.code === 200) {
      list.value = res.data ?? []
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  createForm.loginName = ''
  createForm.password = ''
  createForm.displayName = ''
  createForm.phone = ''
  createForm.email = ''
  createForm.roleCode = 'MEMBER'
  createForm.accountState = 'ACTIVE'
  createVisible.value = true
}

async function submitCreate() {
  if (!createForm.loginName || !createForm.password || !createForm.displayName) {
    ElMessage.warning('请填写必填项')
    return
  }
  try {
    const res = await createUser({
      loginName: createForm.loginName,
      password: createForm.password,
      displayName: createForm.displayName,
      phone: createForm.phone || undefined,
      email: createForm.email || undefined,
      roleCode: createForm.roleCode,
      accountState: createForm.accountState,
    })
    if (res.code === 200) {
      ElMessage.success('创建成功')
      createVisible.value = false
      await loadList()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '创建失败')
  }
}

function openEdit(row: AdminUserVO) {
  editingId.value = row.id
  editAvatarUri.value = row.displayAvatarUri ?? null
  editForm.displayName = row.displayName
  editForm.phone = row.phone ?? ''
  editForm.email = row.email ?? ''
  editForm.roleCode = row.roleCode
  editForm.accountState = row.accountState
  editVisible.value = true
}

async function submitEdit() {
  if (editingId.value == null) return
  try {
    const res = await updateUser(editingId.value, {
      displayName: editForm.displayName,
      phone: editForm.phone || undefined,
      email: editForm.email || undefined,
      roleCode: editForm.roleCode,
      accountState: editForm.accountState,
    })
    if (res.code === 200) {
      ElMessage.success('保存成功')
      editVisible.value = false
      await loadList()
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '保存失败')
  }
}

function openResetPwd(row: AdminUserVO) {
  pwdUserId.value = row.id
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdVisible.value = true
}

async function submitResetPwd() {
  if (pwdUserId.value == null) return
  if (!pwdForm.newPassword || pwdForm.newPassword.length < 6) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirmPassword) {
    ElMessage.warning('两次密码不一致')
    return
  }
  try {
    const res = await resetUserPassword(pwdUserId.value, pwdForm.newPassword)
    if (res.code === 200) {
      ElMessage.success('密码已重置')
      pwdVisible.value = false
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '重置失败')
  }
}

async function setState(row: AdminUserVO, accountState: string) {
  const label = accountState === 'ACTIVE' ? '解冻' : '冻结'
  try {
    await ElMessageBox.confirm(`确定对用户「${row.displayName}」执行${label}？`, '提示', { type: 'warning' })
    const res = await updateUserStatus(row.id, accountState)
    if (res.code === 200) {
      ElMessage.success('操作成功')
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function removeUser(row: AdminUserVO) {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.displayName}」？删除后无法登录。`, '警告', { type: 'warning' })
    const res = await deleteUser(row.id)
    if (res.code === 200) {
      ElMessage.success('已删除')
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '删除失败')
  }
}

onMounted(async () => {
  await loadCurrentUser()
  await loadDefaultAvatar()
  await loadList()
})
</script>

<template>
  <el-card v-loading="defaultAvatarLoading" shadow="never" class="default-avatar-card">
    <template #header>
      <span>平台默认头像</span>
    </template>
    <div class="default-avatar-row">
      <UserAvatar :uri="defaultAvatarUri" :size="72" />
      <div class="default-avatar-actions">
        <p class="hint">未上传个人头像的用户将显示此默认图；清除后显示占位图标。</p>
        <el-upload
          :show-file-list="false"
          accept="image/jpeg,image/png,image/gif,image/webp"
          :before-upload="beforeAvatarUpload"
          :http-request="handleDefaultAvatarUpload"
        >
          <el-button type="primary">上传默认头像</el-button>
        </el-upload>
        <el-button :disabled="!defaultAvatarUri" @click="clearDefaultAvatar">恢复占位</el-button>
      </div>
    </div>
  </el-card>

  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <span>用户管理</span>
        <div class="actions">
          <el-checkbox v-model="includeDeleted" @change="loadList">显示已删除</el-checkbox>
          <el-button type="primary" @click="openCreate">新增用户</el-button>
        </div>
      </div>
    </template>
    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column label="头像" width="70">
        <template #default="{ row }">
          <UserAvatar :uri="row.displayAvatarUri" :size="36" />
        </template>
      </el-table-column>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="loginName" label="登录名" width="120" />
      <el-table-column prop="displayName" label="昵称" width="120" />
      <el-table-column prop="phone" label="手机" width="120" />
      <el-table-column prop="roleCode" label="角色" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="stateTagType(row.accountState)">{{ stateLabel(row.accountState) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="标记" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.deleted" type="info">已删</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="170" />
      <el-table-column label="操作" min-width="260" fixed="right">
        <template #default="{ row }">
          <template v-if="!row.deleted">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" :disabled="isSelf(row)" @click="openResetPwd(row)">重置密码</el-button>
            <el-button
              v-if="row.accountState === 'ACTIVE'"
              link
              type="warning"
              :disabled="isSelf(row)"
              @click="setState(row, 'FROZEN')"
            >
              冻结
            </el-button>
            <el-button
              v-else-if="row.accountState === 'FROZEN'"
              link
              type="success"
              @click="setState(row, 'ACTIVE')"
            >
              解冻
            </el-button>
            <el-button link type="danger" :disabled="!canDelete(row)" @click="removeUser(row)">删除</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="createVisible" title="新增用户" width="480px">
    <el-form label-width="90px">
      <el-form-item label="登录名">
        <el-input v-model="createForm.loginName" />
      </el-form-item>
      <el-form-item label="密码">
        <el-input v-model="createForm.password" type="password" show-password />
      </el-form-item>
      <el-form-item label="昵称">
        <el-input v-model="createForm.displayName" />
      </el-form-item>
      <el-form-item label="手机">
        <el-input v-model="createForm.phone" />
      </el-form-item>
      <el-form-item label="邮箱">
        <el-input v-model="createForm.email" />
      </el-form-item>
      <el-form-item label="角色">
        <el-select v-model="createForm.roleCode">
          <el-option label="普通用户" value="MEMBER" />
          <el-option label="管理员" value="ADMIN" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="createForm.accountState">
          <el-option label="正常" value="ACTIVE" />
          <el-option label="冻结" value="FROZEN" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="createVisible = false">取消</el-button>
      <el-button type="primary" @click="submitCreate">确定</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="editVisible" title="编辑用户" width="480px">
    <el-form label-width="90px">
      <el-form-item label="头像">
        <div class="edit-avatar-row">
          <UserAvatar :uri="editAvatarUri" :size="64" />
          <div class="edit-avatar-actions">
            <el-upload
              :show-file-list="false"
              accept="image/jpeg,image/png,image/gif,image/webp"
              :before-upload="beforeAvatarUpload"
              :http-request="handleEditAvatarUpload"
            >
              <el-button type="primary" link>上传头像</el-button>
            </el-upload>
            <el-button type="danger" link @click="removeEditAvatar">恢复默认头像</el-button>
          </div>
        </div>
      </el-form-item>
      <el-form-item label="昵称">
        <el-input v-model="editForm.displayName" />
      </el-form-item>
      <el-form-item label="手机">
        <el-input v-model="editForm.phone" />
      </el-form-item>
      <el-form-item label="邮箱">
        <el-input v-model="editForm.email" />
      </el-form-item>
      <el-form-item label="角色">
        <el-select v-model="editForm.roleCode" :disabled="isEditingSelf">
          <el-option label="普通用户" value="MEMBER" />
          <el-option label="管理员" value="ADMIN" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="editForm.accountState" :disabled="isEditingSelf">
          <el-option label="正常" value="ACTIVE" />
          <el-option label="冻结" value="FROZEN" />
          <el-option label="关闭" value="CLOSED" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="editVisible = false">取消</el-button>
      <el-button type="primary" @click="submitEdit">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="pwdVisible" title="重置密码" width="420px">
    <el-form label-width="100px">
      <el-form-item label="新密码">
        <el-input v-model="pwdForm.newPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="确认密码">
        <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="pwdVisible = false">取消</el-button>
      <el-button type="primary" @click="submitResetPwd">确定</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.default-avatar-card {
  margin-bottom: 16px;
}
.default-avatar-row {
  display: flex;
  align-items: center;
  gap: 24px;
}
.default-avatar-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
}
.hint {
  margin: 0;
  color: #909399;
  font-size: 13px;
}
.edit-avatar-row {
  display: flex;
  align-items: center;
  gap: 16px;
}
.edit-avatar-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
