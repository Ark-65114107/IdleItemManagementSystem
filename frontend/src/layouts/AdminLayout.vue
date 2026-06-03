<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { siteBranding, brandLogoUrl } from '@/stores/siteBranding'

const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => route.path)

function go(path: string) {
  router.push(path)
}
</script>

<template>
  <div class="admin-root">
    <aside class="aside">
      <div class="aside-brand">
        <img v-if="brandLogoUrl()" :src="brandLogoUrl()" alt="" class="aside-logo" />
        <span v-else class="aside-logo-placeholder">{{ siteBranding.brandTitle.charAt(0) }}</span>
        <span class="aside-title">后台管理</span>
      </div>
      <el-menu :default-active="activeMenu" router>
        <el-menu-item index="/admin/dashboard" @click="go('/admin/dashboard')">数据仪表盘</el-menu-item>
        <el-menu-item index="/admin/taxonomies" @click="go('/admin/taxonomies')">分类管理</el-menu-item>
        <el-menu-item index="/admin/users" @click="go('/admin/users')">用户管理</el-menu-item>
        <el-menu-item index="/admin/reviews" @click="go('/admin/reviews')">审核管理</el-menu-item>
        <el-menu-item index="/admin/listings" @click="go('/admin/listings')">发布监管</el-menu-item>
        <el-menu-item index="/admin/settings/site" @click="go('/admin/settings/site')">网站设置</el-menu-item>
      </el-menu>
      <el-button class="back-btn" @click="router.push('/')">返回首页</el-button>
    </aside>
    <main class="main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.admin-root {
  display: flex;
  min-height: 100vh;
  background: #f5f7fa;
}
.aside {
  width: 220px;
  background: #fff;
  border-right: 1px solid #ebeef5;
  display: flex;
  flex-direction: column;
}
.aside-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 16px;
  border-bottom: 1px solid #f0f2f5;
}

.aside-logo {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  object-fit: cover;
}

.aside-logo-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: #409eff;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
}

.aside-title {
  font-weight: 600;
  font-size: 16px;
  color: #303133;
}
.back-btn {
  margin: auto 16px 16px;
}
.main {
  flex: 1;
  padding: 24px;
  overflow: auto;
}
</style>
