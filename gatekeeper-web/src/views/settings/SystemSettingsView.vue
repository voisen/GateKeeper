<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { getSystemSettings, updateSystemSettings } from '@/api/settings'
import type { ClientIpSourceMode, SystemSettingsPayload } from '@/types'

interface SettingsForm {
  clientIpSourceMode: ClientIpSourceMode
  clientIpHeaderNames: string[]
}

const loading = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

const form = reactive<SettingsForm>({
  clientIpSourceMode: 'REMOTE',
  clientIpHeaderNames: [],
})

const rules: FormRules = {
  clientIpSourceMode: [{ required: true, message: '请选择客户端 IP 来源', trigger: 'change' }],
  clientIpHeaderNames: [
    {
      validator: (_rule, value: string[], callback) => {
        if (form.clientIpSourceMode === 'HEADER' && (!value || value.length === 0)) {
          callback(new Error('请至少配置一个请求头名称'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
}

const headerPresets = ['X-Forwarded-For', 'X-Real-IP', 'Proxy-Client-IP', 'WL-Proxy-Client-IP']

async function loadSettings() {
  loading.value = true
  try {
    const data = await getSystemSettings()
    form.clientIpSourceMode = data.clientIpSourceMode
    form.clientIpHeaderNames = [...(data.clientIpHeaderNames ?? [])]
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload: SystemSettingsPayload = {
      clientIpSourceMode: form.clientIpSourceMode,
      clientIpHeaderNames:
        form.clientIpSourceMode === 'HEADER' ? [...form.clientIpHeaderNames] : [],
    }
    const data = await updateSystemSettings(payload)
    form.clientIpSourceMode = data.clientIpSourceMode
    form.clientIpHeaderNames = [...(data.clientIpHeaderNames ?? [])]
    ElMessage.success('系统设置已保存')
  } finally {
    saving.value = false
  }
}

function addHeaderPreset(name: string) {
  if (!form.clientIpHeaderNames.includes(name)) {
    form.clientIpHeaderNames.push(name)
  }
}

onMounted(loadSettings)
</script>

<template>
  <div class="settings-page">
    <PageHeader />

    <el-card v-loading="loading" shadow="never" class="settings-card">
      <template #header>
        <div class="card-header">
          <span class="section-title">客户端 IP 来源</span>
          <el-text type="info" size="small">全局生效，影响认证白名单、审计日志、会话绑定与转发变量</el-text>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="140px" class="settings-form">
        <el-form-item label="IP 来源策略" prop="clientIpSourceMode">
          <el-radio-group v-model="form.clientIpSourceMode">
            <el-radio value="REMOTE">实际客户端 IP（TCP 连接地址）</el-radio>
            <el-radio value="HEADER">指定请求头</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item
          v-if="form.clientIpSourceMode === 'HEADER'"
          label="请求头名称"
          prop="clientIpHeaderNames"
        >
          <div class="header-field">
            <el-select
              v-model="form.clientIpHeaderNames"
              multiple
              filterable
              allow-create
              default-first-option
              placeholder="输入 Header 名称后回车，按顺序优先匹配"
              class="full-width"
            />
            <div class="header-presets">
              <span class="preset-label">常用：</span>
              <el-button
                v-for="name in headerPresets"
                :key="name"
                size="small"
                plain
                @click="addHeaderPreset(name)"
              >
                {{ name }}
              </el-button>
            </div>
            <el-text type="info" size="small">
              按配置顺序读取请求头；若均未取到有效 IP，则回退到 TCP 连接地址。
            </el-text>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="saving" @click="handleSave">保存设置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.settings-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.settings-card {
  border: 1px solid var(--el-border-color-lighter);
}

.settings-card :deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.card-header {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.section-title {
  font-weight: 500;
}

.settings-form {
  max-width: 760px;
  padding: 8px 4px 0;
}

.header-field {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}

.full-width {
  width: 100%;
}

.header-presets {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.preset-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
</style>
