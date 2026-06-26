<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { listLoginLogs } from '@/api/logs'
import type { AdminLoginLog } from '@/types'
import { tableHeaderStyle } from '@/utils/table'

const loading = ref(false)
const logs = ref<AdminLoginLog[]>([])
const page = ref(1)
const pageSize = ref(50)
const successFilter = ref<'all' | 'success' | 'failure'>('all')

async function loadLogs() {
  loading.value = true
  try {
    const success =
      successFilter.value === 'all'
        ? undefined
        : successFilter.value === 'success'
    logs.value = await listLoginLogs(page.value, pageSize.value, success)
  } finally {
    loading.value = false
  }
}

function onFilterChange() {
  page.value = 1
  loadLogs().catch(() => ElMessage.error('加载登录日志失败'))
}

onMounted(loadLogs)
</script>

<template>
  <div>
    <PageHeader>
      <template #extra>
        <el-radio-group v-model="successFilter" @change="onFilterChange">
          <el-radio-button value="all">全部</el-radio-button>
          <el-radio-button value="success">成功</el-radio-button>
          <el-radio-button value="failure">失败</el-radio-button>
        </el-radio-group>
        <el-button :loading="loading" @click="loadLogs">刷新</el-button>
      </template>
    </PageHeader>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="logs" :header-cell-style="tableHeaderStyle" style="width: 100%">
        <el-table-column prop="createdAt" label="时间" width="180" />
        <el-table-column prop="username" label="用户名" min-width="120" show-overflow-tooltip />
        <el-table-column label="结果" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.success ? 'success' : 'danger'" size="small">
              {{ row.success ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="clientIp" label="来源 IP" width="140" show-overflow-tooltip />
        <el-table-column prop="reason" label="失败原因" min-width="200" show-overflow-tooltip />
        <template #empty>
          <el-empty description="暂无登录日志" />
        </template>
      </el-table>
    </el-card>
  </div>
</template>
