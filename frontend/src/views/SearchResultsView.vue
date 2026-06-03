<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { searchListings, type PublicListingCardVO } from '@/api/browse'
import { fetchEnabledTaxonomies, type TaxonomyVO } from '@/api/taxonomy'
import { taxonomyToCascaderOptions } from '@/utils/taxonomy'
import { resolveAvatarUrl } from '@/utils/avatar'
import AppHeader from '@/components/AppHeader.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const list = ref<PublicListingCardVO[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(12)

const keyword = ref('')
const taxonomyId = ref<number | undefined>(undefined)
const taxonomies = ref<TaxonomyVO[]>([])

async function loadTaxonomies() {
  try {
    const res = await fetchEnabledTaxonomies()
    if (res.code === 200) {
      taxonomies.value = res.data ?? []
    }
  } catch {
    taxonomies.value = []
  }
}

async function loadList() {
  loading.value = true
  try {
    const res = await searchListings({
      keyword: keyword.value.trim() || undefined,
      taxonomyId: taxonomyId.value,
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

function syncFromRoute() {
  keyword.value = (route.query.keyword as string) || ''
  const tid = route.query.taxonomyId
  taxonomyId.value = tid ? Number(tid) : undefined
  page.value = 1
}

function applySearch() {
  router.replace({
    path: '/search',
    query: {
      ...(keyword.value.trim() ? { keyword: keyword.value.trim() } : {}),
      ...(taxonomyId.value != null ? { taxonomyId: String(taxonomyId.value) } : {}),
    },
  })
}

function onSearch() {
  page.value = 1
  applySearch()
}

function onPageChange(p: number) {
  page.value = p
  loadList()
}

function goDetail(id: number) {
  router.push(`/listings/${id}`)
}

watch(
  () => route.query,
  async () => {
    syncFromRoute()
    await loadList()
  },
)

onMounted(async () => {
  await loadTaxonomies()
  syncFromRoute()
  await loadList()
})
</script>

<template>
  <div class="page">
    <AppHeader />
    <main class="main">
      <el-card shadow="never">
        <template #header>
          <span>搜索结果</span>
        </template>
        <div class="filters">
          <el-input
            v-model="keyword"
            placeholder="搜索标题或分类，如：手机、教材"
            clearable
            class="keyword-input"
            @keyup.enter="onSearch"
          />
          <el-cascader
            v-model="taxonomyId"
            :options="taxonomyToCascaderOptions(taxonomies)"
            :props="{ emitPath: false, checkStrictly: true }"
            clearable
            filterable
            placeholder="全部分类"
            style="width: 240px"
          />
          <el-button type="primary" @click="onSearch">搜索</el-button>
          <el-button @click="router.push('/')">返回首页</el-button>
        </div>
        <p class="summary">共 {{ total }} 条可申请闲置</p>
        <div v-loading="loading" class="grid">
          <el-empty v-if="!loading && list.length === 0" description="暂无相关闲置物品" />
          <div v-for="item in list" :key="item.id" class="card" @click="goDetail(item.id)">
            <el-image
              v-if="item.coverUri"
              :src="resolveAvatarUrl(item.coverUri)"
              fit="cover"
              class="cover"
            />
            <div v-else class="cover placeholder">暂无图片</div>
            <div class="info">
              <div class="title">{{ item.title }}</div>
              <div class="meta">
                <el-tag size="small" effect="plain">{{ item.taxonomyName }}</el-tag>
                <span class="owner">{{ item.ownerDisplayName }}</span>
              </div>
            </div>
          </div>
        </div>
        <div v-if="total > size" class="pager">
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
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
}
.keyword-input {
  width: 280px;
}
.summary {
  color: #909399;
  font-size: 14px;
  margin: 0 0 16px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
  min-height: 120px;
}
.card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  transition: box-shadow 0.2s;
}
.card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}
.cover {
  width: 100%;
  height: 160px;
  display: block;
}
.cover.placeholder {
  height: 160px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f0f2f5;
  color: #909399;
  font-size: 13px;
}
.info {
  padding: 12px;
}
.title {
  font-weight: 600;
  font-size: 15px;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.owner {
  font-size: 12px;
  color: #909399;
}
.pager {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
