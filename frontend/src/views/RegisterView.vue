<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/auth'

const router = useRouter()
const loading = ref(false)
const form = reactive({
  loginName: '',
  password: '',
  displayName: '',
  phone: '',
  email: '',
})

async function onSubmit() {
  if (!form.loginName || !form.password || !form.displayName) {
    ElMessage.warning('请填写必填项')
    return
  }
  loading.value = true
  try {
    const res = await register({
      loginName: form.loginName,
      password: form.password,
      displayName: form.displayName,
      phone: form.phone || undefined,
      email: form.email || undefined,
    })
    if (res.code === 200) {
      ElMessage.success('注册成功')
      router.push('/')
    } else {
      ElMessage.error(res.message || '注册失败')
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page">
    <el-card class="card">
      <template #header>用户注册</template>
      <el-form label-width="80px" @submit.prevent="onSubmit">
        <el-form-item label="登录名">
          <el-input v-model="form.loginName" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.displayName" />
        </el-form-item>
        <el-form-item label="手机">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" native-type="submit">注册</el-button>
          <el-button link type="primary" @click="router.push('/login')">已有账号</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}
.card {
  width: 100%;
  max-width: 480px;
}
</style>
