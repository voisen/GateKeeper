<script setup lang="ts">
import { Connection } from '@element-plus/icons-vue'

defineProps<{
  title: string
  subtitle: string
  badge?: string
}>()
</script>

<template>
  <div class="auth-shell">
    <aside class="auth-visual" aria-hidden="true">
      <div class="auth-visual-grid" />
      <div class="auth-visual-glow" />

      <div class="auth-visual-body">
        <div class="auth-brand-mark">
          <el-icon :size="22"><Connection /></el-icon>
        </div>
        <p class="auth-brand-name">GateKeeper</p>
        <p class="auth-brand-tagline">统一入口 · 智能路由 · 安全转发</p>

        <svg class="gateway-diagram" viewBox="0 0 420 240" fill="none" xmlns="http://www.w3.org/2000/svg">
          <defs>
            <linearGradient id="gw-line" x1="0%" y1="0%" x2="100%" y2="0%">
              <stop offset="0%" stop-color="#64748b" stop-opacity="0.2" />
              <stop offset="50%" stop-color="#38bdf8" stop-opacity="0.9" />
              <stop offset="100%" stop-color="#64748b" stop-opacity="0.2" />
            </linearGradient>
          </defs>

          <path d="M76 120 H148" class="gw-path" />
          <path d="M252 120 H348" class="gw-path" />
          <path d="M200 148 V168 H348" class="gw-path gw-path-branch" />

          <circle cx="48" cy="120" r="28" class="gw-node gw-node-client" />
          <text x="48" y="124" class="gw-label">Client</text>

          <rect x="148" y="92" width="104" height="56" rx="10" class="gw-node gw-node-gateway" />
          <text x="200" y="126" class="gw-label gw-label-gateway">Gateway</text>

          <circle cx="372" cy="120" r="24" class="gw-node gw-node-upstream" />
          <text x="372" y="124" class="gw-label">API</text>

          <circle cx="372" cy="168" r="24" class="gw-node gw-node-upstream" />
          <text x="372" y="172" class="gw-label">Svc</text>

          <circle r="4" class="gw-packet gw-packet-a">
            <animateMotion dur="2.4s" repeatCount="indefinite" path="M76 120 H148" />
          </circle>
          <circle r="4" class="gw-packet gw-packet-b">
            <animateMotion dur="2.2s" repeatCount="indefinite" begin="0.6s" path="M252 120 H348" />
          </circle>
          <circle r="3" class="gw-packet gw-packet-c">
            <animateMotion dur="2.6s" repeatCount="indefinite" begin="1s" path="M200 148 V168 H348" />
          </circle>
        </svg>

        <ul class="auth-capabilities">
          <li>路由与负载均衡</li>
          <li>认证鉴权</li>
          <li>运行监控</li>
        </ul>
      </div>
    </aside>

    <main class="auth-main">
      <div class="auth-card">
        <header class="auth-card-head">
          <span v-if="badge" class="auth-badge">{{ badge }}</span>
          <h1>{{ title }}</h1>
          <p>{{ subtitle }}</p>
        </header>

        <div v-if="$slots.hint" class="auth-hint">
          <slot name="hint" />
        </div>

        <div class="auth-form">
          <slot />
        </div>
      </div>

      <p class="auth-footer">GateKeeper Admin Console</p>
    </main>
  </div>
</template>

<style scoped>
.auth-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  background: #f8fafc;
}

.auth-visual {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 40px;
  background: #0b1120;
  color: #e2e8f0;
}

.auth-visual-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(148, 163, 184, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.06) 1px, transparent 1px);
  background-size: 32px 32px;
  mask-image: radial-gradient(ellipse 80% 70% at 50% 45%, black 20%, transparent 100%);
}

.auth-visual-glow {
  position: absolute;
  width: 420px;
  height: 420px;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -55%);
  border-radius: 50%;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.14) 0%, transparent 68%);
  pointer-events: none;
}

.auth-visual-body {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 420px;
}

.auth-brand-mark {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: rgba(56, 189, 248, 0.12);
  border: 1px solid rgba(56, 189, 248, 0.28);
  color: #7dd3fc;
  margin-bottom: 16px;
}

.auth-brand-name {
  margin: 0;
  font-size: 26px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: #f8fafc;
}

.auth-brand-tagline {
  margin: 8px 0 36px;
  font-size: 14px;
  color: #94a3b8;
  letter-spacing: 0.04em;
}

.gateway-diagram {
  width: 100%;
  height: auto;
  margin-bottom: 28px;
}

.gw-path {
  stroke: url(#gw-line);
  stroke-width: 2;
  stroke-linecap: round;
  stroke-dasharray: 6 8;
  animation: gw-dash 1.2s linear infinite;
}

.gw-path-branch {
  opacity: 0.65;
}

.gw-node {
  fill: rgba(15, 23, 42, 0.85);
  stroke: rgba(148, 163, 184, 0.35);
  stroke-width: 1.5;
}

.gw-node-gateway {
  fill: rgba(14, 165, 233, 0.15);
  stroke: rgba(56, 189, 248, 0.65);
  stroke-width: 2;
  filter: drop-shadow(0 0 12px rgba(56, 189, 248, 0.35));
}

.gw-node-client,
.gw-node-upstream {
  stroke: rgba(100, 116, 139, 0.5);
}

.gw-label {
  fill: #94a3b8;
  font-size: 11px;
  text-anchor: middle;
  font-family: ui-sans-serif, system-ui, sans-serif;
}

.gw-label-gateway {
  fill: #bae6fd;
  font-size: 12px;
  font-weight: 600;
}

.gw-packet {
  fill: #38bdf8;
  filter: drop-shadow(0 0 6px rgba(56, 189, 248, 0.8));
}

.gw-packet-b {
  fill: #22d3ee;
}

.gw-packet-c {
  fill: #67e8f9;
  opacity: 0.85;
}

.auth-capabilities {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  list-style: none;
  margin: 0;
  padding: 0;
}

.auth-capabilities li {
  padding: 6px 12px;
  border-radius: 999px;
  font-size: 12px;
  color: #cbd5e1;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(148, 163, 184, 0.18);
}

.auth-main {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
}

.auth-card {
  width: 100%;
  max-width: 400px;
}

.auth-card-head {
  margin-bottom: 28px;
}

.auth-badge {
  display: inline-block;
  margin-bottom: 12px;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.auth-card-head h1 {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 600;
  line-height: 1.25;
  color: #0f172a;
}

.auth-card-head p {
  margin: 0;
  font-size: 14px;
  line-height: 1.65;
  color: #64748b;
}

.auth-hint {
  margin-bottom: 20px;
  padding: 12px 14px;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.6;
  color: #475569;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
}

.auth-form :deep(.el-form-item__label) {
  font-weight: 500;
  color: #334155;
  padding-bottom: 6px;
}

.auth-form :deep(.el-input__wrapper) {
  border-radius: 10px;
  box-shadow: 0 0 0 1px #e2e8f0 inset;
}

.auth-form :deep(.el-input__wrapper:hover),
.auth-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--el-color-primary) inset;
}

.auth-footer {
  margin: 32px 0 0;
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 0.02em;
}

@keyframes gw-dash {
  to {
    stroke-dashoffset: -14;
  }
}

@media (max-width: 900px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }

  .auth-visual {
    padding: 32px 24px 28px;
  }

  .gateway-diagram {
    max-width: 360px;
    margin-left: auto;
    margin-right: auto;
  }

  .auth-capabilities {
    justify-content: center;
  }

  .auth-main {
    padding-top: 8px;
  }
}

@media (max-width: 480px) {
  .auth-visual {
    display: none;
  }

  .auth-main {
    min-height: 100vh;
    padding: 32px 20px;
  }

  .auth-card-head h1 {
    font-size: 24px;
  }
}
</style>
