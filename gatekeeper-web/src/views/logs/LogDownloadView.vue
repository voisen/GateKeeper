<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import { downloadLogFile, listLogFiles } from '@/api/logs'
import type { LogFileInfo } from '@/types'
import { tableHeaderStyle } from '@/utils/table'

const loading = ref(false)
const downloading = ref<string | null>(null)
const files = ref<LogFileInfo[]>([])

function formatSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

async function loadFiles() {
  loading.value = true
  try {
    files.value = await listLogFiles()
  } finally {
    loading.value = false
  }
}

async function handleDownload(file: LogFileInfo) {
  downloading.value = file.name
  try {
    await downloadLogFile(file.name)
    ElMessage.success(`已开始下载 ${file.name}`)
  } catch {
    ElMessage.error('下载失败')
  } finally {
    downloading.value = null
  }
}

onMounted(loadFiles)
</script>

<template>
  <div>
    <PageHeader>
      <template #extra>
        <el-button :loading="loading" @click="loadFiles">刷新列表</el-button>
      </template>
    </PageHeader>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="files" :header-cell-style="tableHeaderStyle" style="width: 100%">
        <el-table-column prop="name" label="文件名" min-width="220" show-overflow-tooltip />
        <el-table-column label="大小" width="120">
          <template #default="{ row }">{{ formatSize(row.sizeBytes) }}</template>
        </el-table-column>
        <el-table-column prop="lastModified" label="创建时间" width="180" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :loading="downloading === row.name"
              @click="handleDownload(row)"
            >
              <el-icon><Download /></el-icon>
              下载
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无可下载的日志文件" />
        </template>
      </el-table>
    </el-card>
  </div>
</template>
