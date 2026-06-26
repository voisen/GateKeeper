<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Rank } from '@element-plus/icons-vue'
import { reorderRoutes } from '@/api/routes'
import type { Route } from '@/types'

const props = defineProps<{
  visible: boolean
  routes: Route[]
}>()

const emit = defineEmits<{
  (event: 'update:visible', value: boolean): void
  (event: 'saved'): void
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
  <el-dialog
    :model-value="visible"
    title="路由匹配顺序"
    width="640px"
    destroy-on-close
    @update:model-value="emit('update:visible', $event)"
  >
    <p class="sort-tip">
      按 nginx 规则从上到下依次匹配；「/」兜底路由始终排在最后。拖拽左侧手柄调整顺序，完成后点击保存。
    </p>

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

    <template #footer>
      <el-button @click="close">取消</el-button>
      <el-button type="primary" :loading="saving" :disabled="sortList.length === 0" @click="handleSave">
        保存
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.sort-tip {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.sort-empty {
  padding: 24px 0;
  text-align: center;
  color: var(--el-text-color-secondary);
}

.sort-list {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 420px;
  overflow-y: auto;
}

.sort-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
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
</style>
