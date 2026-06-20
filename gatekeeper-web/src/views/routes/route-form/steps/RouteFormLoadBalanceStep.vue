<script setup lang="ts">
import { useRouteFormContext } from '../routeFormContext'

const { form } = useRouteFormContext()
</script>

<template>
  <div class="step-panel">
    <div class="section-card lb-card">
      <div class="section-card-head">
        <span class="section-card-title">负载均衡策略</span>
        <span class="section-card-sub">多个后端节点时，按所选策略分配请求；加权模式需在「后端服务」步骤为各节点设置权重</span>
      </div>
      <div class="lb-mode-cards">
        <button
          type="button"
          class="lb-mode-card"
          :class="{ active: form.loadBalanceMode === 'ROUND_ROBIN' }"
          @click="form.loadBalanceMode = 'ROUND_ROBIN'"
        >
          <span class="lb-mode-card-title">轮询</span>
          <span class="lb-mode-card-desc">依次将请求分配到各可用节点，适合节点性能相近的场景</span>
        </button>
        <button
          type="button"
          class="lb-mode-card"
          :class="{ active: form.loadBalanceMode === 'RANDOM' }"
          @click="form.loadBalanceMode = 'RANDOM'"
        >
          <span class="lb-mode-card-title">随机</span>
          <span class="lb-mode-card-desc">每次随机选取一个可用节点，简单且无状态</span>
        </button>
        <button
          type="button"
          class="lb-mode-card"
          :class="{ active: form.loadBalanceMode === 'WEIGHTED' }"
          @click="form.loadBalanceMode = 'WEIGHTED'"
        >
          <span class="lb-mode-card-title">加权</span>
          <span class="lb-mode-card-desc">按各节点权重比例分配流量，权重越大分配越多</span>
        </button>
      </div>
    </div>

    <div class="section-card session-card">
      <div class="session-sticky-row">
        <div>
          <div class="session-sticky-title">会话保持</div>
          <div class="session-sticky-desc">开启后，同一客户端的请求会固定转发到同一后端节点，适用于有状态服务</div>
        </div>
        <el-switch v-model="form.sessionSticky" inline-prompt active-text="开" inactive-text="关" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.lb-card {
  margin-bottom: 14px;
}

.lb-mode-cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.lb-mode-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 14px;
  border: 1px solid var(--el-border-color);
  border-radius: 10px;
  background: var(--el-fill-color-blank);
  cursor: pointer;
  text-align: left;
  transition: border-color 0.15s, background 0.15s;
}

.lb-mode-card:hover {
  border-color: var(--el-color-primary-light-5);
}

.lb-mode-card.active {
  border-color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.lb-mode-card-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.lb-mode-card-desc {
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-secondary);
}

.session-sticky-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.session-sticky-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.session-sticky-desc {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-secondary);
}
</style>

<style src="../shared.css"></style>
