<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createTaxonomy,
  fetchAllTaxonomies,
  updateTaxonomy,
  updateTaxonomyStatus,
  type TaxonomyVO,
} from '@/api/taxonomy'
import { flattenTaxonomyOptions } from '@/utils/taxonomy'

const loading = ref(false)
const tree = ref<TaxonomyVO[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增分类')
const editingId = ref<number | null>(null)
const parentIdForCreate = ref<number | null>(null)
const form = reactive({
  name: '',
  sortWeight: 0,
  enabled: true,
  parentId: null as number | null,
})

const tableData = computed(() => tree.value)

const parentOptions = computed(() => {
  const options = [{ id: null as number | null, label: '（一级分类）' }]
  return options.concat(flattenTaxonomyOptions(tree.value))
})

function levelLabel(level?: number) {
  if (level === 1) return '一级'
  if (level === 2) return '二级'
  if (level === 3) return '三级'
  return '-'
}

async function loadList() {
  loading.value = true
  try {
    const res = await fetchAllTaxonomies()
    if (res.code === 200) {
      tree.value = res.data ?? []
    }
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function openCreateRoot() {
  editingId.value = null
  parentIdForCreate.value = null
  dialogTitle.value = '新增一级分类'
  form.name = ''
  form.sortWeight = 0
  form.enabled = true
  form.parentId = null
  dialogVisible.value = true
}

function openCreateChild(row: TaxonomyVO) {
  if ((row.level ?? 1) >= 3) {
    ElMessage.warning('最多支持三级分类')
    return
  }
  editingId.value = null
  parentIdForCreate.value = row.id
  dialogTitle.value = `新增子分类（上级：${row.name}）`
  form.name = ''
  form.sortWeight = 0
  form.enabled = true
  form.parentId = row.id
  dialogVisible.value = true
}

function openEdit(row: TaxonomyVO) {
  editingId.value = row.id
  parentIdForCreate.value = null
  dialogTitle.value = '编辑分类'
  form.name = row.name
  form.sortWeight = row.sortWeight
  form.enabled = row.enabled
  form.parentId = row.parentId ?? null
  dialogVisible.value = true
}

async function submitForm() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }
  try {
    if (editingId.value == null) {
      const res = await createTaxonomy({
        name: form.name.trim(),
        sortWeight: form.sortWeight,
        parentId: form.parentId,
      })
      if (res.code === 200) {
        ElMessage.success('新增成功')
      }
    } else {
      const res = await updateTaxonomy(editingId.value, {
        name: form.name.trim(),
        sortWeight: form.sortWeight,
        enabled: form.enabled,
        parentId: form.parentId,
      })
      if (res.code === 200) {
        ElMessage.success('保存成功')
      }
    }
    dialogVisible.value = false
    await loadList()
  } catch (e: unknown) {
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

async function toggleStatus(row: TaxonomyVO) {
  const next = !row.enabled
  const action = next ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确定${action}分类「${row.fullPath || row.name}」？`, '提示', { type: 'warning' })
    const res = await updateTaxonomyStatus(row.id, next)
    if (res.code === 200) {
      ElMessage.success(`${action}成功`)
      await loadList()
    }
  } catch (e: unknown) {
    if (e === 'cancel') return
    const err = e as { message?: string }
    ElMessage.error(err?.message || '操作失败')
  }
}

onMounted(loadList)
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <span>分类管理（最多三级）</span>
        <el-button type="primary" @click="openCreateRoot">新增一级分类</el-button>
      </div>
    </template>
    <el-table
      v-loading="loading"
      :data="tableData"
      stripe
      row-key="id"
      default-expand-all
      :tree-props="{ children: 'children' }"
    >
      <el-table-column prop="name" label="名称" min-width="160" />
      <el-table-column label="层级" width="80" align="center">
        <template #default="{ row }">{{ levelLabel(row.level) }}</template>
      </el-table-column>
      <el-table-column prop="fullPath" label="完整路径" min-width="200" show-overflow-tooltip />
      <el-table-column prop="sortWeight" label="排序" width="80" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="{ row }">
          <el-button v-if="(row.level ?? 1) < 3" link type="primary" @click="openCreateChild(row)">
            添加子分类
          </el-button>
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link :type="row.enabled ? 'warning' : 'success'" @click="toggleStatus(row)">
            {{ row.enabled ? '停用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="460px">
    <el-form label-width="88px">
      <el-form-item v-if="editingId != null" label="上级分类">
        <el-select v-model="form.parentId" placeholder="一级分类" clearable style="width: 100%">
          <el-option
            v-for="opt in parentOptions.filter((o) => o.id !== editingId)"
            :key="String(opt.id)"
            :label="opt.label"
            :value="opt.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item v-else-if="parentIdForCreate != null" label="上级分类">
        <el-input :model-value="parentOptions.find((o) => o.id === parentIdForCreate)?.label" disabled />
      </el-form-item>
      <el-form-item label="名称">
        <el-input v-model="form.name" maxlength="64" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sortWeight" :min="-999" :max="9999" />
      </el-form-item>
      <el-form-item v-if="editingId != null" label="启用">
        <el-switch v-model="form.enabled" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitForm">确定</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
