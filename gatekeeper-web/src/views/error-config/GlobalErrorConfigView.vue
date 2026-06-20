<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Link, Plus, RefreshLeft, View } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import DeleteConfirmDialog from '@/components/DeleteConfirmDialog.vue'
import ErrorPagePreview from '@/components/ErrorPagePreview.vue'
import {
  deleteError,
  listGlobalErrors,
  saveGlobalError,
  updateGlobalError,
} from '@/api/errorConfig'
import type { GatewayErrorConfig } from '@/types'
import { tableHeaderStyle } from '@/utils/table'
import {
  ERROR_CATEGORY_OPTIONS,
  buildPreviewUrl,
  getDefaultPageUrl,
  isCategoryErrorCode,
  isDefaultPageUrl,
  normalizeErrorCategory,
} from '@/utils/errorPage'

interface CategoryState {
  id?: number
  customUrl: string
  editing: boolean
  draftUrl?: string
}

const loading = ref(false)
const categorySaving = ref<Record<string, boolean>>({})
const customList = ref<GatewayErrorConfig[]>([])
const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const editing = ref<GatewayErrorConfig | null>(null)
const deleteDialogVisible = ref(false)
const deleteTarget = ref<GatewayErrorConfig | null>(null)
const deleteLoading = ref(false)

const categoryStates = reactive<Record<string, CategoryState>>({
  '4xx': { customUrl: '', editing: false },
  '5xx': { customUrl: '', editing: false },
})

const form = reactive({
  errorCode: '',
  pageUrl: '',
})

const rules: FormRules = {
  errorCode: [{ required: true, message: '请输入错误码', trigger: 'blur' }],
  pageUrl: [{ required: true, message: '请输入页面 URL', trigger: 'blur' }],
}

function errorCodeTagType(code: string): 'danger' | 'warning' | 'info' {
  const normalized = normalizeErrorCategory(code)
  if (normalized === '5xx') return 'danger'
  if (normalized === '4xx') return 'warning'
  const n = Number.parseInt(code, 10)
  if (Number.isNaN(n)) return 'info'
  if (n >= 500) return 'danger'
  if (n >= 400) return 'warning'
  return 'info'
}

function resetCategoryStates() {
  for (const option of ERROR_CATEGORY_OPTIONS) {
    categoryStates[option.code] = { customUrl: '', editing: false }
  }
}

function isCategoryCustomized(code: string): boolean {
  const state = categoryStates[code]
  return !!state?.id && !!state.customUrl.trim()
}

function effectivePageUrl(code: string): string {
  const custom = categoryStates[code]?.customUrl.trim()
  if (custom) return custom
  return getDefaultPageUrl(code) || ''
}

function previewUrl(code: string): string {
  return buildPreviewUrl(effectivePageUrl(code), code)
}

async function loadList() {
  loading.value = true
  try {
    const list = await listGlobalErrors()
    resetCategoryStates()
    customList.value = []

    for (const row of list) {
      const normalized = normalizeErrorCategory(row.errorCode)
      if (isCategoryErrorCode(row.errorCode)) {
        if (isDefaultPageUrl(normalized, row.pageUrl)) {
          categoryStates[normalized] = { id: row.id, customUrl: '', editing: false }
        } else {
          categoryStates[normalized] = { id: row.id, customUrl: row.pageUrl, editing: false }
        }
      } else {
        customList.value.push(row)
      }
    }
  } finally {
    loading.value = false
  }
}

function startCustomize(code: string) {
  const state = categoryStates[code]
  if (!state) return
  state.draftUrl = state.customUrl
  state.editing = true
  if (!state.customUrl.trim()) {
    state.customUrl = effectivePageUrl(code)
  }
}

function cancelCustomize(code: string) {
  const state = categoryStates[code]
  if (!state) return
  state.editing = false
  state.customUrl = state.draftUrl ?? ''
  state.draftUrl = undefined
}

async function saveCategory(code: string) {
  const state = categoryStates[code]
  if (!state) return

  const url = state.customUrl.trim()
  const defaultPage = getDefaultPageUrl(code)
  if (!url) {
    ElMessage.warning('请填写页面 URL')
    return
  }

  categorySaving.value[code] = true
  try {
    if (defaultPage && url === defaultPage) {
      if (state.id) {
        await deleteError(state.id)
      }
      state.id = undefined
      state.customUrl = ''
      state.editing = false
      ElMessage.success('已恢复为内置默认页面')
    } else if (state.id) {
      await updateGlobalError(code, { errorCode: code, pageUrl: url })
      state.customUrl = url
      state.editing = false
      ElMessage.success('已保存自定义页面')
    } else {
      const saved = await saveGlobalError({ errorCode: code, pageUrl: url })
      state.id = saved.id
      state.customUrl = url
      state.editing = false
      ElMessage.success('已保存自定义页面')
    }
    await loadList()
  } finally {
    categorySaving.value[code] = false
  }
}

async function resetCategory(code: string) {
  const state = categoryStates[code]
  if (!state?.id) {
    state.customUrl = ''
    state.editing = false
    return
  }

  categorySaving.value[code] = true
  try {
    await deleteError(state.id)
    ElMessage.success('已恢复为内置默认页面')
    await loadList()
  } finally {
    categorySaving.value[code] = false
  }
}

function openPreview(code: string) {
  window.open(previewUrl(code), '_blank', 'noopener,noreferrer')
}

function openCustomPreview(row: GatewayErrorConfig) {
  window.open(buildPreviewUrl(row.pageUrl, row.errorCode), '_blank', 'noopener,noreferrer')
}

function openCreateCustom() {
  editing.value = null
  form.errorCode = ''
  form.pageUrl = ''
  dialogVisible.value = true
}

function openEditCustom(row: GatewayErrorConfig) {
  editing.value = row
  form.errorCode = row.errorCode
  form.pageUrl = row.pageUrl
  dialogVisible.value = true
}

async function handleSubmitCustom() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  const normalized = normalizeErrorCategory(form.errorCode)
  if (isCategoryErrorCode(form.errorCode)) {
    ElMessage.warning('4xx / 5xx 请在上方分类卡片中配置')
    return
  }

  if (editing.value) {
    await updateGlobalError(editing.value.errorCode, {
      errorCode: normalized,
      pageUrl: form.pageUrl,
    })
    ElMessage.success('已更新')
  } else {
    await saveGlobalError({ errorCode: normalized, pageUrl: form.pageUrl })
    ElMessage.success('已创建')
  }
  dialogVisible.value = false
  await loadList()
}

function openDelete(row: GatewayErrorConfig) {
  deleteTarget.value = row
  deleteDialogVisible.value = true
}

async function confirmDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deleteError(deleteTarget.value.id)
    ElMessage.success('已删除')
    deleteDialogVisible.value = false
    await loadList()
  } finally {
    deleteLoading.value = false
  }
}

const hasCustomOverrides = computed(() => customList.value.length > 0)

onMounted(loadList)
</script>

<template>
  <div class="error-config-page">
    <PageHeader />

    <div v-loading="loading" class="category-grid">
      <article
        v-for="option in ERROR_CATEGORY_OPTIONS"
        :key="option.code"
        class="category-panel"
        :class="`category-panel--${option.accent}`"
      >
        <div class="panel-top">
          <div class="panel-code">{{ option.code }}</div>
          <div class="panel-meta">
            <h3 class="panel-title">{{ option.label }}</h3>
            <p class="panel-desc">{{ option.description }}</p>
          </div>
          <el-tag
            :type="isCategoryCustomized(option.code) ? 'primary' : 'success'"
            effect="plain"
            round
            size="small"
          >
            {{ isCategoryCustomized(option.code) ? '已自定义' : '内置默认' }}
          </el-tag>
        </div>

        <ErrorPagePreview
          :page-url="effectivePageUrl(option.code)"
          :error-code="option.code"
        />

        <div class="panel-url">
          <template v-if="categoryStates[option.code].editing">
            <el-input
              v-model="categoryStates[option.code].customUrl"
              placeholder="输入自定义页面 URL"
              clearable
            />
          </template>
          <template v-else>
            <code class="url-display">{{ effectivePageUrl(option.code) }}</code>
          </template>
        </div>

        <div class="panel-actions">
          <template v-if="categoryStates[option.code].editing">
            <el-button
              type="primary"
              :loading="categorySaving[option.code]"
              @click="saveCategory(option.code)"
            >
              保存
            </el-button>
            <el-button @click="cancelCustomize(option.code)">取消</el-button>
          </template>
          <template v-else>
            <el-button :icon="View" @click="openPreview(option.code)">预览</el-button>
            <el-button type="primary" plain @click="startCustomize(option.code)">自定义</el-button>
            <el-button
              v-if="isCategoryCustomized(option.code)"
              :icon="RefreshLeft"
              @click="resetCategory(option.code)"
            >
              恢复默认
            </el-button>
          </template>
        </div>
      </article>
    </div>

    <el-card shadow="never" class="custom-card">
      <template #header>
        <div class="custom-header">
          <div>
            <div class="section-title">特定错误码覆盖</div>
            <div class="section-sub">为单个状态码指定页面，优先级高于上方分类配置</div>
          </div>
          <el-button type="primary" @click="openCreateCustom">
            <el-icon><Plus /></el-icon>
            添加
          </el-button>
        </div>
      </template>

      <el-table
        v-if="hasCustomOverrides"
        :data="customList"
        :header-cell-style="tableHeaderStyle"
        row-key="id"
        style="width: 100%"
      >
        <el-table-column prop="errorCode" label="错误码" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="errorCodeTagType(row.errorCode)" size="small">
              {{ row.errorCode }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="pageUrl" label="页面 URL" min-width="240" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" :icon="Link" @click="openCustomPreview(row)">
              预览
            </el-button>
            <el-button link type="primary" size="small" @click="openEditCustom(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="openDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无特定错误码配置，4xx / 5xx 将使用上方内置默认页面" :image-size="72" />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editing ? '编辑特定错误页' : '添加特定错误页'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="错误码" prop="errorCode">
          <el-input
            v-model="form.errorCode"
            :disabled="!!editing"
            placeholder="如 404、502"
            clearable
          />
        </el-form-item>
        <el-form-item label="页面 URL" prop="pageUrl">
          <el-input v-model="form.pageUrl" placeholder="/error/404.html" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitCustom">保存</el-button>
      </template>
    </el-dialog>

    <DeleteConfirmDialog
      v-model="deleteDialogVisible"
      :message="deleteTarget ? `确定删除错误码「${deleteTarget.errorCode}」？此操作不可恢复。` : ''"
      :confirm-loading="deleteLoading"
      @confirm="confirmDelete"
    />
  </div>
</template>

<style scoped>
.error-config-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(360px, 1fr));
  gap: 16px;
}

.category-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 20px;
  border-radius: 12px;
  border: 1px solid var(--el-border-color-lighter);
  background: var(--el-bg-color);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.category-panel--client {
  background: linear-gradient(180deg, #fffaf5 0%, #ffffff 120px);
}

.category-panel--server {
  background: linear-gradient(180deg, #fff5f5 0%, #ffffff 120px);
}

.panel-top {
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 12px;
  align-items: start;
}

.panel-code {
  font-size: 28px;
  font-weight: 700;
  line-height: 1;
  letter-spacing: -0.04em;
}

.category-panel--client .panel-code {
  color: #ea580c;
}

.category-panel--server .panel-code {
  color: #dc2626;
}

.panel-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  line-height: 22px;
}

.panel-desc {
  margin: 4px 0 0;
  font-size: 13px;
  line-height: 20px;
  color: var(--el-text-color-secondary);
}


.panel-url {
  min-height: 32px;
}

.url-display {
  display: block;
  padding: 8px 12px;
  border-radius: 8px;
  background: var(--el-fill-color-light);
  font-size: 13px;
  color: var(--el-text-color-regular);
  word-break: break-all;
}

.panel-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.custom-card {
  border-radius: 12px;
}

.custom-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  line-height: 22px;
}

.section-sub {
  margin-top: 2px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
</style>
