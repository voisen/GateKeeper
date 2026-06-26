<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Download, Plus, Refresh, Upload, ArrowUp, ArrowDown } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import DeleteConfirmDialog from '@/components/DeleteConfirmDialog.vue'
import {
  createRoute,
  deleteRoute,
  deleteRoutes,
  exportRoutes,
  importRoutes,
  listRoutes,
  refreshRoutes,
  reorderRoutes,
  updateRoute,
  updateRouteStatus,
  type RouteExportDocument,
} from '@/api/routes'
import type { Route, RouteCreatePayload } from '@/types'
import { tableHeaderStyle } from '@/utils/table'
import RouteFormDrawer from './RouteFormDrawer.vue'

const loading = ref(false)
const refreshing = ref(false)
const exporting = ref(false)
const importing = ref(false)
const reordering = ref(false)
const routes = ref<Route[]>([])
const selectedRoutes = ref<Route[]>([])
const tableRef = ref<{ clearSelection: () => void }>()
const drawerVisible = ref(false)
const editingRoute = ref<Route | null>(null)
const deleteDialogVisible = ref(false)
const deleteTarget = ref<Route | null>(null)
const batchDeleteMode = ref(false)
const deleteLoading = ref(false)
const importInputRef = ref<HTMLInputElement>()

const deleteMessage = computed(() => {
  if (batchDeleteMode.value) {
    const count = selectedRoutes.value.length
    const preview = selectedRoutes.value
      .slice(0, 5)
      .map((item) => item.routeId)
      .join('、')
    const suffix = count > 5 ? ` 等 ${count} 条路由` : ''
    return `确定删除「${preview}」${suffix}？此操作不可恢复。`
  }
  return deleteTarget.value ? `确定删除路由「${deleteTarget.value.routeId}」？此操作不可恢复。` : ''
})

function protocolLabel(protocol: string) {
  return protocol === 'RPC' ? 'RPC 转发' : 'HTTP 代理'
}

function protocolTagType(protocol: string): 'primary' | 'warning' {
  return protocol === 'RPC' ? 'warning' : 'primary'
}

function handleSelectionChange(rows: Route[]) {
  selectedRoutes.value = rows
}

function pathMatchLabel(type?: string) {
  switch (type) {
    case 'EXACT':
      return '精确 (=)'
    case 'PREFIX_PRIORITY':
      return '前缀 (^~)'
    case 'REGEX':
      return '正则 (~)'
    case 'REGEX_IGNORE_CASE':
      return '正则 (~*)'
    default:
      return '前缀'
  }
}

function isRootPath(pattern: string) {
  const normalized = pattern.trim()
  return normalized === '/' || normalized === '/**'
}

function canMoveUp(index: number) {
  if (index <= 0) return false
  if (isRootPath(routes.value[index].pathPattern)) return false
  return true
}

function canMoveDown(index: number) {
  if (index >= routes.value.length - 1) return false
  const current = routes.value[index]
  const next = routes.value[index + 1]
  if (isRootPath(current.pathPattern)) return false
  if (isRootPath(next.pathPattern)) return false
  return true
}

async function moveRoute(index: number, direction: -1 | 1) {
  const targetIndex = index + direction
  if (targetIndex < 0 || targetIndex >= routes.value.length) return
  const list = [...routes.value]
  const temp = list[index]
  list[index] = list[targetIndex]
  list[targetIndex] = temp
  routes.value = list
  reordering.value = true
  try {
    await reorderRoutes(list.map((item) => item.routeId))
    ElMessage.success('路由顺序已更新')
  } catch {
    await loadRoutes()
  } finally {
    reordering.value = false
  }
}

async function loadRoutes() {
  loading.value = true
  try {
    routes.value = await listRoutes()
    tableRef.value?.clearSelection()
    selectedRoutes.value = []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingRoute.value = null
  drawerVisible.value = true
}

function openEdit(route: Route) {
  editingRoute.value = route
  drawerVisible.value = true
}

async function handleSubmit(payload: RouteCreatePayload, isEdit: boolean) {
  if (isEdit && editingRoute.value) {
    await updateRoute(editingRoute.value.routeId, payload)
    ElMessage.success('路由已更新')
  } else {
    await createRoute(payload)
    ElMessage.success('路由已创建')
  }
  drawerVisible.value = false
  await loadRoutes()
}

async function handleToggleStatus(route: Route) {
  await updateRouteStatus(route.routeId, !route.enabled)
  ElMessage.success(route.enabled ? '已禁用' : '已启用')
  await loadRoutes()
}

function openDelete(route: Route) {
  batchDeleteMode.value = false
  deleteTarget.value = route
  deleteDialogVisible.value = true
}

function openBatchDelete() {
  if (selectedRoutes.value.length === 0) return
  batchDeleteMode.value = true
  deleteTarget.value = null
  deleteDialogVisible.value = true
}

async function confirmDelete() {
  deleteLoading.value = true
  try {
    if (batchDeleteMode.value) {
      const routeIds = selectedRoutes.value.map((item) => item.routeId)
      await deleteRoutes(routeIds)
      ElMessage.success(`已删除 ${routeIds.length} 条路由`)
    } else {
      if (!deleteTarget.value) return
      await deleteRoute(deleteTarget.value.routeId)
      ElMessage.success('已删除')
    }
    deleteDialogVisible.value = false
    await loadRoutes()
  } finally {
    deleteLoading.value = false
  }
}

async function handleRefresh() {
  refreshing.value = true
  try {
    await refreshRoutes()
    ElMessage.success('运行时路由已刷新')
  } finally {
    refreshing.value = false
  }
}

function downloadJson(filename: string, data: unknown) {
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}

async function handleExport() {
  if (selectedRoutes.value.length === 0) {
    try {
      await ElMessageBox.confirm('未选择路由，将导出全部路由配置，是否继续？', '导出配置', {
        confirmButtonText: '导出全部',
        cancelButtonText: '取消',
        type: 'info',
      })
    } catch {
      return
    }
  }

  exporting.value = true
  try {
    const routeIds = selectedRoutes.value.map((item) => item.routeId)
    const document = await exportRoutes(routeIds)
    const suffix = routeIds.length > 0 ? `${routeIds.length}-routes` : 'all-routes'
    downloadJson(`gateway-routes-${suffix}-${Date.now()}.json`, document)
    ElMessage.success(`已导出 ${document.routes.length} 条路由`)
  } finally {
    exporting.value = false
  }
}

function openImport() {
  importInputRef.value?.click()
}

async function handleImportFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  importing.value = true
  try {
    const text = await file.text()
    const parsed = JSON.parse(text) as RouteExportDocument | { routes?: RouteCreatePayload[] }
    const routesToImport = Array.isArray(parsed)
      ? (parsed as RouteCreatePayload[])
      : parsed.routes
    if (!routesToImport?.length) {
      ElMessage.warning('导入文件中没有路由配置')
      return
    }

    let overwrite = false
    try {
      await ElMessageBox.confirm(
        `将导入 ${routesToImport.length} 条路由。若 routeId 已存在，是否覆盖更新？`,
        '导入配置',
        {
          distinguishCancelAndClose: true,
          confirmButtonText: '覆盖已存在',
          cancelButtonText: '跳过已存在',
          type: 'warning',
        },
      )
      overwrite = true
    } catch (action) {
      if (action === 'close') return
    }

    const result = await importRoutes(routesToImport, overwrite)
    const summary = `新增 ${result.created}，更新 ${result.updated}，跳过 ${result.skipped}`
    if (result.errors.length > 0) {
      ElMessage.warning(`${summary}；${result.errors.length} 条失败`)
    } else {
      ElMessage.success(`导入完成：${summary}`)
    }
    await loadRoutes()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '导入失败，请检查 JSON 格式')
  } finally {
    importing.value = false
  }
}

onMounted(loadRoutes)
</script>

<template>
  <div>
    <PageHeader>
      <template #extra>
        <el-button :loading="refreshing" @click="handleRefresh">
          <el-icon><Refresh /></el-icon>
          刷新运行时
        </el-button>
        <el-button :loading="exporting" @click="handleExport">
          <el-icon><Download /></el-icon>
          导出配置
          <span v-if="selectedRoutes.length">({{ selectedRoutes.length }})</span>
        </el-button>
        <el-button
          v-if="selectedRoutes.length > 0"
          type="danger"
          plain
          @click="openBatchDelete"
        >
          <el-icon><Delete /></el-icon>
          批量删除 ({{ selectedRoutes.length }})
        </el-button>
        <el-button :loading="importing" @click="openImport">
          <el-icon><Upload /></el-icon>
          导入配置
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>
          新建路由
        </el-button>
      </template>
    </PageHeader>

    <input
      ref="importInputRef"
      type="file"
      accept="application/json,.json"
      hidden
      @change="handleImportFile"
    />

    <el-card shadow="never">
      <el-table
        ref="tableRef"
        v-loading="loading"
        :data="routes"
        :header-cell-style="tableHeaderStyle"
        row-key="routeId"
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" reserve-selection />
        <el-table-column label="排序" width="72" align="center" fixed="left">
          <template #default="{ $index }">
            <div class="sort-actions">
              <el-button
                link
                :disabled="reordering || !canMoveUp($index)"
                @click="moveRoute($index, -1)"
              >
                <el-icon><ArrowUp /></el-icon>
              </el-button>
              <el-button
                link
                :disabled="reordering || !canMoveDown($index)"
                @click="moveRoute($index, 1)"
              >
                <el-icon><ArrowDown /></el-icon>
              </el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="routeId" label="路由 ID" min-width="120" show-overflow-tooltip />
        <el-table-column prop="name" label="名称" min-width="100" show-overflow-tooltip />
        <el-table-column label="匹配方式" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" type="info">{{ pathMatchLabel(row.pathMatchType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="pathPattern" label="路径规则" min-width="160" show-overflow-tooltip />
        <el-table-column label="转发模式" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="protocolTagType(row.protocol)" size="small">
              {{ protocolLabel(row.protocol) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="后端" width="80" align="center">
          <template #default="{ row }">{{ row.backends?.length || 0 }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">
              {{ row.enabled ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="认证" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.authEnabled ? 'warning' : 'info'" size="small">
              {{ row.authEnabled ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button
              link
              :type="row.enabled ? 'warning' : 'success'"
              size="small"
              @click="handleToggleStatus(row)"
            >
              {{ row.enabled ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="danger" size="small" @click="openDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无路由">
            <el-button type="primary" @click="openCreate">新建路由</el-button>
          </el-empty>
        </template>
      </el-table>
    </el-card>

    <RouteFormDrawer
      v-model:visible="drawerVisible"
      :route="editingRoute"
      @submit="handleSubmit"
    />

    <DeleteConfirmDialog
      v-model="deleteDialogVisible"
      :title="batchDeleteMode ? '确认批量删除' : '确认删除'"
      :message="deleteMessage"
      :confirm-loading="deleteLoading"
      @confirm="confirmDelete"
    />
  </div>
</template>

<style scoped>
.sort-actions {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0;
}

.sort-actions .el-button {
  padding: 2px;
  margin: 0;
}
</style>
