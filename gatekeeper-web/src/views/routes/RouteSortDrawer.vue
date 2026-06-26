<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Rank, QuestionFilled } from '@element-plus/icons-vue'
import { reorderRoutes } from '@/api/routes'
import type { Route } from '@/types'

const props = defineProps<{
  visible: boolean
  routes: Route[]
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
  saved: []
}>()

const sortList = ref<Route[]>([])
const saving = ref(false)
const dragIndex = ref<number | null>(null)

function isRootPath(pattern: string) {
  const normalized = pattern.trim()
  return normalized === '/' || normalized === '/**'
}

function pathMatchLabel(type?: string) {
  switch (type) {
    case 'EXACT':
      return '精确'
    case 'PREFIX_PRIORITY':
      return '^~'
    case 'REGEX':
      return '~'
    case 'REGEX_IGNORE_CASE':
      return '~*'
    default:
      return '前缀'
  }
}

function resetList() {
  sortList.value = [...props.routes]
}

watch(
  () => props.visible,
  (visible) => {
    if (visible) resetList()
  },
)

function close() {
  emit('update:visible', false)
}

function onDragStart(index: number) {
  if (isRootPath(sortList.value[index].pathPattern)) return
  dragIndex.value = index
}

function onDragOver(event: DragEvent, index: number) {
  event.preventDefault()
  if (dragIndex.value === null || dragIndex.value === index) return
  if (isRootPath(sortList.value[index].pathPattern)) return
  if (isRootPath(sortList.value[dragIndex.value].pathPattern)) return

  const list = [...sortList.value]
  const [moved] = list.splice(dragIndex.value, 1)
  list.splice(index, 0, moved)
  sortList.value = list
  dragIndex.value = index
}

function onDragEnd() {
  dragIndex.value = null
}

async function handleSave() {
  saving.value = true
  try {
    await reorderRoutes(sortList.value.map((item) => item.routeId))
    ElMessage.success('路由顺序已保存')
    emit('saved')
    close()
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-drawer
    :model-value="visible"
    direction="rtl"
    size="960px"
    destroy-on-close
    class="route-drawer"
    :with-header="true"
    @close="close"
  >
    <template #header>
      <div class="sort-drawer-header">
        <span class="sort-drawer-header__title">路由排序</span>
        <el-tooltip placement="bottom-start" :show-after="200">
          <template #content>
            <div class="sort-drawer-tooltip">
              从上到下依次匹配；「/」兜底路由始终排在最后，不可拖拽。
              <br />
              拖拽左侧手柄调整顺序，完成后点击保存。
            </div>
          </template>
          <el-icon class="sort-drawer-header__icon"><QuestionFilled /></el-icon>
        </el-tooltip>
      </div>
    </template>

    <div class="route-drawer-shell">
      <div class="sort-panel">
        <div class="sort-panel-scroll">
          <div v-if="sortList.length === 0" class="sort-empty">暂无路由</div>

          <ul v-else class="sort-list">
            <li
              v-for="(route, index) in sortList"
              :key="route.routeId"
              class="sort-item"
              :class="{
                'sort-item--root': isRootPath(route.pathPattern),
                'sort-item--dragging': dragIndex === index,
              }"
              :draggable="!isRootPath(route.pathPattern)"
              @dragstart="onDragStart(index)"
              @dragover="onDragOver($event, index)"
              @dragend="onDragEnd"
            >
              <span
                class="sort-handle"
                :class="{ 'sort-handle--disabled': isRootPath(route.pathPattern) }"
              >
                <el-icon><Rank /></el-icon>
              </span>
              <div class="sort-main">
                <div class="sort-title">
                  <span class="sort-id">{{ route.routeId }}</span>
                  <span v-if="route.name" class="sort-name">{{ route.name }}</span>
                  <el-tag v-if="isRootPath(route.pathPattern)" size="small" type="info">兜底</el-tag>
                  <el-tag v-if="!route.enabled" size="small" type="info">禁用</el-tag>
                </div>
                <div class="sort-path">
                  <el-tag size="small" type="info">{{ pathMatchLabel(route.pathMatchType) }}</el-tag>
                  <span>{{ route.pathPattern }}</span>
                </div>
              </div>
            </li>
          </ul>
        </div>
      </div>

      <footer class="route-drawer-footer">
        <div class="route-drawer-footer__actions">
          <el-button @click="close">取消</el-button>
          <el-button
            type="primary"
            :loading="saving"
            :disabled="sortList.length === 0"
            @click="handleSave"
          >
            保存
          </el-button>
        </div>
      </footer>
    </div>
  </el-drawer>
</template>

<style scoped>
.route-drawer-shell {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.sort-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: var(--el-border-radius-base);
  overflow: hidden;
  background: var(--el-bg-color);
}

.sort-panel-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 20px 12px;
}

.sort-empty {
  padding: 48px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
}

.sort-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.sort-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: var(--el-border-radius-base);
  margin-bottom: 8px;
  background: var(--el-bg-color);
  transition: box-shadow 0.15s, opacity 0.15s;
}

.sort-item--dragging {
  opacity: 0.65;
  box-shadow: var(--el-box-shadow-light);
}

.sort-item--root {
  background: var(--el-fill-color-lighter);
}

.sort-handle {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  color: var(--el-text-color-secondary);
  cursor: grab;
  flex-shrink: 0;
}

.sort-handle--disabled {
  cursor: not-allowed;
  opacity: 0.35;
}

.sort-main {
  min-width: 0;
  flex: 1;
}

.sort-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.sort-id {
  font-weight: 600;
  font-size: 14px;
}

.sort-name {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.sort-path {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--el-text-color-regular);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.route-drawer-footer {
  flex-shrink: 0;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.route-drawer-footer__actions {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
}

.route-drawer {
  --el-drawer-padding-primary: 16px;
}

.route-drawer :deep(.el-drawer__header) {
  margin-bottom: 0;
  padding: 14px 16px 12px;
}

.route-drawer :deep(.el-drawer__body) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0 16px 12px;
  overflow: hidden;
}

.sort-drawer-header {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.sort-drawer-header__title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.sort-drawer-header__icon {
  font-size: 15px;
  color: var(--el-text-color-placeholder);
  cursor: help;
}

.sort-drawer-tooltip {
  max-width: 280px;
  line-height: 1.6;
}
</style>
