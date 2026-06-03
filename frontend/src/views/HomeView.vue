<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AppHeader from '@/components/AppHeader.vue'
import HomeCategorySidebar from '@/components/HomeCategorySidebar.vue'
import { searchListings, type PublicListingCardVO } from '@/api/browse'
import { fetchEnabledTaxonomies, type TaxonomyVO } from '@/api/taxonomy'
import { fetchCurrentUser, type UserVO } from '@/api/auth'
import { resolveAvatarUrl } from '@/utils/avatar'

const PAGE_SIZE = 10

const router = useRouter()
const user = ref<UserVO | null>(null)
const taxonomies = ref<TaxonomyVO[]>([])
const hotList = ref<PublicListingCardVO[]>([])
const hotTotal = ref(0)
const hotPage = ref(1)
const loadingTaxonomies = ref(false)
const loadingHot = ref(false)
const loadingMore = ref(false)
const searchKeyword = ref('')
const loadMoreRef = ref<HTMLElement | null>(null)

const hasMore = computed(() => hotList.value.length < hotTotal.value)

let loadObserver: IntersectionObserver | null = null

async function loadUser() {
  try {
    const res = await fetchCurrentUser()
    if (res.code === 200) {
      user.value = res.data
    }
  } catch {
    user.value = null
  }
}

async function loadTaxonomies() {
  loadingTaxonomies.value = true
  try {
    const res = await fetchEnabledTaxonomies()
    if (res.code === 200) {
      taxonomies.value = res.data ?? []
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载分类失败')
  } finally {
    loadingTaxonomies.value = false
  }
}

async function loadHot(reset: boolean) {
  if (reset) {
    hotPage.value = 1
    hotList.value = []
    hotTotal.value = 0
  }

  const isFirstPage = hotPage.value === 1
  if (isFirstPage) {
    loadingHot.value = true
  } else {
    loadingMore.value = true
  }

  try {
    const res = await searchListings({
      page: hotPage.value,
      size: PAGE_SIZE,
      sort: 'hot',
    })
    if (res.code === 200 && res.data) {
      hotTotal.value = res.data.total ?? 0
      const records = res.data.records ?? []
      if (reset) {
        hotList.value = records
      } else {
        hotList.value = [...hotList.value, ...records]
      }
    }
  } catch {
    if (reset) {
      hotList.value = []
      hotTotal.value = 0
    }
  } finally {
    loadingHot.value = false
    loadingMore.value = false
  }
}

function loadNextPage() {
  if (loadingHot.value || loadingMore.value || !hasMore.value) {
    return
  }
  hotPage.value += 1
  loadHot(false)
}

function setupInfiniteScroll() {
  teardownInfiniteScroll()
  if (!loadMoreRef.value) {
    return
  }
  loadObserver = new IntersectionObserver(
    (entries) => {
      if (entries[0]?.isIntersecting) {
        loadNextPage()
      }
    },
    { root: null, rootMargin: '120px', threshold: 0 },
  )
  loadObserver.observe(loadMoreRef.value)
}

function teardownInfiniteScroll() {
  if (loadObserver) {
    loadObserver.disconnect()
    loadObserver = null
  }
}

function onSearch() {
  const q: Record<string, string> = {}
  if (searchKeyword.value.trim()) {
    q.keyword = searchKeyword.value.trim()
  }
  router.push({ path: '/search', query: q })
}

function goDetail(id: number) {
  router.push(`/listings/${id}`)
}

onMounted(async () => {
  await loadUser()
  await Promise.all([loadTaxonomies(), loadHot(true)])
  await nextTick()
  setupInfiniteScroll()
})

onUnmounted(teardownInfiniteScroll)
</script>

<template>
  <div class="page">
    <AppHeader />
    <div class="page-body">
      <section class="hero">
        <h1>校园闲置物品分享</h1>
        <div class="search-bar">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索闲置物品，如：鼠标、教材..."
            size="large"
            clearable
            @keyup.enter="onSearch"
          />
          <el-button type="primary" size="large" @click="onSearch">搜索</el-button>
        </div>
        <div v-if="!user" class="actions">
          <el-button type="primary" plain @click="router.push('/login')">登录</el-button>
          <el-button @click="router.push('/register')">注册</el-button>
        </div>
      </section>

      <div class="content-row">
        <HomeCategorySidebar :taxonomies="taxonomies" :loading="loadingTaxonomies" />

        <section class="section hot-section">
          <div class="section-head">
            <div>
              <h2>热门物品</h2>
            </div>
            <el-button link type="primary" @click="router.push('/search')">高级搜索</el-button>
          </div>

          <div v-loading="loadingHot" class="preview-grid">
            <el-empty v-if="!loadingHot && hotList.length === 0" description="暂无物品" />
            <div v-for="item in hotList" :key="item.id" class="preview-card" @click="goDetail(item.id)">
              <el-image
                v-if="item.coverUri"
                :src="resolveAvatarUrl(item.coverUri)"
                fit="cover"
                class="preview-cover"
              />
              <div v-else class="preview-cover placeholder">无图</div>
              <div class="preview-body">
                <div class="preview-title">{{ item.title }}</div>
                <div v-if="item.taxonomyName" class="preview-taxonomy">{{ item.taxonomyName }}</div>
              </div>
            </div>
          </div>

          <div ref="loadMoreRef" class="load-more">
            <template v-if="hotList.length > 0">
              <span v-if="loadingMore" class="load-more-text">加载中...</span>
              <span v-else-if="!hasMore" class="load-more-text muted">没有更多了</span>
              <span v-else class="load-more-text muted">继续下拉加载</span>
            </template>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f3f5f9;
}

.page-body {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
}

.content-row {
  display: flex;
  align-items: flex-start;
  gap: 20px;
}

.hot-section {
  flex: 1;
  min-width: 0;
}

.hero {
  text-align: center;
  margin-bottom: 20px;
  padding: 32px 24px;
  background: #fff;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
}

.hero h1 {
  margin: 0 0 12px;
  font-size: 26px;
  color: #1f2937;
}

.hero p {
  margin: 0 0 24px;
  color: #6b7280;
}

.search-bar {
  display: flex;
  gap: 12px;
  max-width: 560px;
  margin: 0 auto 16px;
}

.search-bar .el-input {
  flex: 1;
}

.actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.section {
  padding: 20px 24px 24px;
  background: #fff;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.section-head h2 {
  margin: 0;
  font-size: 18px;
  color: #1f2937;
}

.section-hint {
  margin: 6px 0 0;
  font-size: 12px;
  color: #9ca3af;
}

.preview-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 14px;
  min-height: 80px;
}

.preview-card {
  background: #fafbfc;
  border: 1px solid #ebeef5;
  border-radius: 10px;
  overflow: hidden;
  cursor: pointer;
  transition:
    box-shadow 0.2s,
    transform 0.2s;
}

.preview-card:hover {
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.08);
  transform: translateY(-2px);
}

.preview-cover {
  width: 100%;
  height: 120px;
  display: block;
}

.preview-cover.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f0f2f5;
  color: #909399;
  font-size: 12px;
}

.preview-body {
  padding: 10px 12px;
}

.preview-title {
  font-size: 13px;
  font-weight: 500;
  color: #374151;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.preview-taxonomy {
  margin-top: 4px;
  font-size: 12px;
  color: #9ca3af;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.load-more {
  padding: 20px 0 4px;
  text-align: center;
}

.load-more-text {
  font-size: 13px;
  color: #606266;
}

.load-more-text.muted {
  color: #9ca3af;
}

@media (max-width: 900px) {
  .content-row {
    flex-direction: column;
  }
}
</style>
