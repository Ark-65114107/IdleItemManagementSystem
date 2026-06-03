<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight } from '@element-plus/icons-vue'
import type { TaxonomyVO } from '@/api/taxonomy'

defineProps<{
  taxonomies: TaxonomyVO[]
  loading?: boolean
}>()

const router = useRouter()
const activeRoot = ref<TaxonomyVO | null>(null)
let closeTimer: ReturnType<typeof setTimeout> | null = null

function hasChildren(node: TaxonomyVO) {
  return (node.children?.length ?? 0) > 0
}

function openFlyout(root: TaxonomyVO) {
  if (closeTimer) {
    clearTimeout(closeTimer)
    closeTimer = null
  }
  activeRoot.value = hasChildren(root) ? root : null
}

function scheduleClose() {
  if (closeTimer) clearTimeout(closeTimer)
  closeTimer = setTimeout(() => {
    activeRoot.value = null
    closeTimer = null
  }, 120)
}

function cancelClose() {
  if (closeTimer) {
    clearTimeout(closeTimer)
    closeTimer = null
  }
}

function goCategory(id: number) {
  activeRoot.value = null
  router.push({ path: '/search', query: { taxonomyId: String(id) } })
}

function onRootClick(root: TaxonomyVO) {
  if (!hasChildren(root)) {
    goCategory(root.id)
  }
}
</script>

<template>
  <aside class="category-sidebar" @mouseleave="scheduleClose">
    <div class="sidebar-head">
      <span class="sidebar-title">物品分类</span>
    </div>

    <div class="sidebar-main">
      <div v-loading="loading" class="sidebar-body">
        <el-empty v-if="!loading && taxonomies.length === 0" description="暂无分类" :image-size="64" />

        <ul v-else class="root-list">
          <li
            v-for="root in taxonomies"
            :key="root.id"
            class="root-item-wrap"
            :class="{ active: activeRoot?.id === root.id }"
            @mouseenter="openFlyout(root)"
          >
            <button type="button" class="root-item" @click="onRootClick(root)">
              <span class="root-name">{{ root.name }}</span>
              <el-icon v-if="hasChildren(root)" class="root-arrow"><ArrowRight /></el-icon>
            </button>
          </li>
        </ul>
      </div>

      <Transition name="flyout-fade">
        <div
          v-if="activeRoot && hasChildren(activeRoot)"
          class="flyout-panel"
          @mouseenter="cancelClose"
          @mouseleave="scheduleClose"
        >
          <div class="flyout-panel-title">{{ activeRoot.name }}</div>
          <div class="flyout-panel-body">
            <div v-for="l2 in activeRoot.children" :key="l2.id" class="flyout-row">
              <button type="button" class="flyout-l2" @click="goCategory(l2.id)">
                {{ l2.name }}
              </button>
              <template v-if="l2.children?.length">
                <span class="flyout-sep" aria-hidden="true" />
                <button
                  v-for="l3 in l2.children"
                  :key="l3.id"
                  type="button"
                  class="flyout-l3"
                  @click="goCategory(l3.id)"
                >
                  {{ l3.name }}
                </button>
              </template>
            </div>
          </div>
        </div>
      </Transition>
    </div>
  </aside>
</template>

<style scoped>
.category-sidebar {
  position: relative;
  flex-shrink: 0;
  width: 220px;
  background: #fff;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
  overflow: visible;
  align-self: flex-start;
}

.sidebar-head {
  padding: 20px 20px 16px;
  border-bottom: 1px solid #f0f2f5;
}

.sidebar-title {
  display: block;
  font-size: 18px;
  font-weight: 600;
  color: #1f2937;
}

.sidebar-hint {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: #9ca3af;
}

.sidebar-main {
  position: relative;
  min-height: 200px;
}

.sidebar-body {
  padding: 6px 0;
}

.root-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.root-item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 11px 20px;
  border: none;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s;
}

.root-item-wrap:hover .root-item,
.root-item-wrap.active .root-item {
  background: #f0f7ff;
  color: #409eff;
}

.root-name {
  flex: 1;
  min-width: 0;
  font-size: 14px;
  color: #374151;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.root-item-wrap:hover .root-name,
.root-item-wrap.active .root-name {
  color: #409eff;
  font-weight: 500;
}

.root-arrow {
  flex-shrink: 0;
  font-size: 12px;
  color: #c0c4cc;
}

.root-item-wrap:hover .root-arrow,
.root-item-wrap.active .root-arrow {
  color: #409eff;
}

/* 固定于侧栏右侧，不随一级项上下移动 */
.flyout-panel {
  position: absolute;
  left: calc(100% + 6px);
  top: 0px;
  z-index: 50;
  width: 60vw;
  min-height: 200px;
  max-height: 420px;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  box-shadow: 0 8px 28px rgba(15, 23, 42, 0.12);
}

.flyout-panel-title {
  flex-shrink: 0;
  padding: 16px 20px 12px;
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
  border-bottom: 1px solid #f0f2f5;
}

.flyout-panel-body {
  flex: 1;
  padding: 8px 20px 16px;
  overflow-y: auto;
}

.flyout-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  padding: 10px 0;
  border-bottom: 1px solid #f5f7fa;
}

.flyout-row:last-child {
  border-bottom: none;
}

.flyout-l2 {
  flex-shrink: 0;
  padding: 0;
  border: none;
  background: none;
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
  cursor: pointer;
  white-space: nowrap;
  transition: color 0.15s;
}

.flyout-l2:hover {
  color: #409eff;
}

.flyout-sep {
  flex-shrink: 0;
  width: 1px;
  height: 14px;
  background: #e5e7eb;
}

.flyout-l3 {
  padding: 0;
  border: none;
  background: none;
  font-size: 13px;
  color: #6b7280;
  cursor: pointer;
  white-space: nowrap;
  transition: color 0.15s;
}

.flyout-l3:hover {
  color: #409eff;
}

.flyout-fade-enter-active,
.flyout-fade-leave-active {
  transition:
    opacity 0.15s ease,
    transform 0.15s ease;
}

.flyout-fade-enter-from,
.flyout-fade-leave-to {
  opacity: 0;
  transform: translateX(-6px);
}

@media (max-width: 900px) {
  .category-sidebar {
    width: 100%;
  }

  .sidebar-main {
    min-height: unset;
  }

  .flyout-panel {
    position: static;
    left: auto;
    top: auto;
    width: auto;
    min-height: unset;
    max-height: none;
    margin: 0 12px 12px;
    box-shadow: none;
    border: 1px solid #f0f2f5;
  }
}
</style>
