<script setup lang="ts">
import FormTip from '@/components/FormTip.vue'
import { useRouteFormContext } from '../routeFormContext'

const { form, tokenSources, generateRevokeToken } = useRouteFormContext()
</script>

<template>
  <div class="step-panel">
    <div class="auth-toggle-row">
      <div>
        <div class="auth-toggle-title">路由认证</div>
        <div class="auth-toggle-desc">开启后，未通过校验的请求将被重定向或拒绝</div>
      </div>
      <el-switch v-model="form.authEnabled" inline-prompt active-text="开" inactive-text="关" />
    </div>

    <template v-if="form.authEnabled">
      <div class="section-card auth-section">
        <div class="section-card-head">
          <span class="section-card-title">Token 提取</span>
          <span class="section-card-sub">可同时启用多种，按 Header → Query → Cookie 顺序尝试</span>
        </div>
        <div class="token-table">
          <div class="token-table-row">
            <el-checkbox v-model="tokenSources.useHeader" class="token-table-check">请求头</el-checkbox>
            <el-input
              v-model="tokenSources.headerName"
              :disabled="!tokenSources.useHeader"
              placeholder="Authorization"
            />
          </div>
          <div class="token-table-row">
            <el-checkbox v-model="tokenSources.useQuery" class="token-table-check">Query</el-checkbox>
            <el-input
              v-model="tokenSources.queryName"
              :disabled="!tokenSources.useQuery"
              placeholder="token"
            />
          </div>
          <div class="token-table-row">
            <el-checkbox v-model="tokenSources.useCookie" class="token-table-check">Cookie</el-checkbox>
            <el-input
              v-model="tokenSources.cookieName"
              :disabled="!tokenSources.useCookie"
              placeholder="SESSION"
            />
          </div>
        </div>
      </div>

      <div class="section-card auth-section">
        <div class="section-card-head">
          <span class="section-card-title">校验与跳转</span>
        </div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item>
              <template #label>
                <FormTip label="认证方式" tip="HTTP：调用 HTTP 接口校验；RPC：调用内部 RPC 服务校验" />
              </template>
              <el-select v-model="form.authType" class="full-width">
                <el-option label="HTTP 接口校验" value="HTTP" />
                <el-option label="RPC 服务校验" value="RPC" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item>
              <template #label>
                <FormTip label="Return URL 参数" tip="登录成功后回跳地址的 Query 参数名" />
              </template>
              <el-input v-model="form.returnUrlParam" placeholder="returnUrl" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>
                <FormTip
                  label="认证接口地址"
                  tip="HTTP 认证时，网关携带 Token 请求该地址；上游需返回 JSON：{ valid: true, ttl: 3600 }，ttl 单位为秒"
                />
              </template>
              <el-input v-model="form.upstreamAuthUrl" placeholder="http://auth-service/validate" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.authType === 'RPC'" :span="24">
            <el-form-item>
              <template #label>
                <FormTip label="RPC 认证服务" tip="RPC 认证时调用的服务标识" />
              </template>
              <el-input v-model="form.upstreamRpcAuthService" placeholder="authService.validate" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>
                <FormTip
                  label="撤销鉴权 Token"
                  tip="上游调用 POST /gatekeeper-auth/token/revoke 时使用，通过 Authorization 或 X-Gateway-Revoke-Token 传递"
                />
              </template>
              <div class="revoke-token-row">
                <el-input
                  v-model="form.tokenRevokeAuthToken"
                  placeholder="仅上游服务持有，用于撤销 token 缓存"
                  show-password
                  class="revoke-token-input"
                />
                <el-button @click="generateRevokeToken">随机生成</el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>
                <FormTip
                  label="认证 Host 白名单"
                  tip="认证开启后默认全部请求都需上游校验；配置白名单后，请求 Host 或客户端 IP 命中任一规则即跳过认证。支持 localhost、192.168.1.*、*.yuming.com"
                />
              </template>
              <el-select
                v-model="form.authHostWhitelist"
                multiple
                filterable
                allow-create
                default-first-option
                placeholder="输入 Host 后回车，如 localhost、192.168.1.*、*.example.com"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>
                <FormTip
                  label="登录页地址"
                  tip="未登录时重定向到此页面；相对路径（如 /login）会自动免认证，且仅精确匹配该路径，不含子路径；http/https 完整地址不自动免认证"
                />
              </template>
              <el-input v-model="form.loginUrl" placeholder="/login" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>
                <FormTip
                  label="免认证路径"
                  tip="额外跳过认证的路径；不含 * 时为精确匹配（如 /login 不匹配 /login/admin），含 * 或 ** 时按通配匹配"
                />
              </template>
              <el-select
                v-model="form.authExcludePaths"
                multiple
                filterable
                allow-create
                default-first-option
                placeholder="输入路径后回车"
                class="full-width"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </div>
    </template>
  </div>
</template>

<style scoped>
.auth-toggle-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  margin-bottom: 14px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
  background: var(--el-fill-color-blank);
}

.auth-toggle-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.auth-toggle-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.auth-section {
  margin-bottom: 12px;
}

.token-table {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.token-table-row {
  display: grid;
  grid-template-columns: 88px 1fr;
  gap: 12px;
  align-items: center;
}

.token-table-check {
  margin: 0;
}

.revoke-token-row {
  display: flex;
  gap: 8px;
  width: 100%;
}

.revoke-token-input {
  flex: 1;
  min-width: 0;
}
</style>

<style src="../shared.css"></style>
