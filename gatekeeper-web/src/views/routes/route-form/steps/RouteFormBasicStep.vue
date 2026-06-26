<script setup lang="ts">
import FormTip from '@/components/FormTip.vue'
import { useRouteFormContext } from '../routeFormContext'
import type { PathMatchType } from '@/types'

const { form, isEdit } = useRouteFormContext()

const pathMatchOptions: { value: PathMatchType; label: string; tip: string; placeholder: string }[] = [
  {
    value: 'PREFIX',
    label: '前缀匹配',
    tip: '对应 nginx location /prefix/，匹配以该路径开头的请求',
    placeholder: '/api/',
  },
  {
    value: 'PREFIX_PRIORITY',
    label: '前缀优先 (^~)',
    tip: '对应 nginx location ^~ /prefix/，前缀命中后不再尝试正则',
    placeholder: '/static/',
  },
  {
    value: 'EXACT',
    label: '精确匹配 (=)',
    tip: '对应 nginx location = /path，仅匹配完全相同的路径',
    placeholder: '/health',
  },
  {
    value: 'REGEX',
    label: '正则匹配 (~)',
    tip: '对应 nginx location ~ pattern，区分大小写',
    placeholder: '^/files/.*\\.pdf$',
  },
  {
    value: 'REGEX_IGNORE_CASE',
    label: '正则匹配 (~*)',
    tip: '对应 nginx location ~* pattern，忽略大小写',
    placeholder: '^/assets/.*\\.(js|css)$',
  },
]

const activeMatchOption = () =>
  pathMatchOptions.find((item) => item.value === form.pathMatchType) || pathMatchOptions[0]

function onMatchTypeChange(value: PathMatchType) {
  form.pathMatchType = value
}
</script>

<template>
  <div class="step-panel">
    <el-row :gutter="16">
      <el-col :span="12">
        <el-form-item prop="routeId">
          <template #label>
            <FormTip label="路由 ID" tip="唯一标识，创建后不可修改，建议使用英文与连字符，如 user-api" />
          </template>
          <el-input v-model="form.routeId" :disabled="isEdit" placeholder="user-api" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item>
          <template #label>
            <FormTip label="显示名称" tip="仅用于管理界面展示，便于识别" />
          </template>
          <el-input v-model="form.name" placeholder="用户服务" />
        </el-form-item>
      </el-col>
      <el-col :span="24">
        <el-form-item prop="pathMatchType">
          <template #label>
            <FormTip label="匹配方式" tip="与 nginx location 修饰符一致，决定路径如何参与匹配" />
          </template>
          <el-radio-group :model-value="form.pathMatchType || 'PREFIX'" @change="onMatchTypeChange">
            <el-radio-button v-for="item in pathMatchOptions" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-col>
      <el-col :span="24">
        <el-form-item prop="pathPattern">
          <template #label>
            <FormTip :label="'路径规则'" :tip="activeMatchOption().tip" />
          </template>
          <el-input v-model="form.pathPattern" :placeholder="activeMatchOption().placeholder" />
        </el-form-item>
      </el-col>
      <el-col :span="24">
        <el-form-item>
          <template #label>
            <FormTip
              label="转发模式"
              tip="HTTP 代理：常规反向代理；RPC：附加 RPC 协议头。客户端访问网关的 http/https 由网关服务决定，上游地址的协议写在后端「服务地址」中"
            />
          </template>
          <div class="mode-cards">
            <div
              class="mode-card"
              :class="{ active: form.protocol === 'HTTP' }"
              @click="form.protocol = 'HTTP'"
            >
              <div class="mode-card-title">HTTP 反向代理</div>
              <div class="mode-card-desc">将 HTTP 请求原样转发到上游服务，适用于 REST API、Web 页面等</div>
            </div>
            <div
              class="mode-card"
              :class="{ active: form.protocol === 'RPC' }"
              @click="form.protocol = 'RPC'"
            >
              <div class="mode-card-title">RPC 转发</div>
              <div class="mode-card-desc">转发时附加 X-Gateway-Protocol、X-RPC-Path 等头，供 RPC 服务识别</div>
            </div>
          </div>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item>
          <template #label>
            <FormTip label="启用状态" tip="关闭后该路由不会参与转发，配置仍保留" />
          </template>
          <el-switch v-model="form.enabled" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.mode-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  width: 100%;
}

.mode-card {
  padding: 14px 16px;
  border: 1px solid var(--el-border-color);
  border-radius: var(--el-border-radius-base);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}

.mode-card:hover {
  border-color: var(--el-color-primary-light-5);
}

.mode-card.active {
  border-color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.mode-card-title {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 6px;
}

.mode-card-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.5;
}
</style>

<style src="../shared.css"></style>
