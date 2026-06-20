<script setup lang="ts">
import { provide } from 'vue'
import type { FormInstance } from 'element-plus'
import type { Route, RouteCreatePayload } from '@/types'
import RouteFormWizardSidebar from './route-form/RouteFormWizardSidebar.vue'
import RouteFormBasicStep from './route-form/steps/RouteFormBasicStep.vue'
import RouteFormLoadBalanceStep from './route-form/steps/RouteFormLoadBalanceStep.vue'
import RouteFormBackendsStep from './route-form/steps/RouteFormBackendsStep.vue'
import RouteFormProxyLimitsStep from './route-form/steps/RouteFormProxyLimitsStep.vue'
import RouteFormPathRewriteStep from './route-form/steps/RouteFormPathRewriteStep.vue'
import RouteFormHeadersStep from './route-form/steps/RouteFormHeadersStep.vue'
import RouteFormAuthStep from './route-form/steps/RouteFormAuthStep.vue'
import { routeFormContextKey } from './route-form/routeFormContext'
import { useRouteFormWizard } from './route-form/useRouteFormWizard'

const props = defineProps<{
  visible: boolean
  route?: Route | null
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
  submit: [payload: RouteCreatePayload, isEdit: boolean]
}>()

const wizard = useRouteFormWizard(props, emit)
provide(routeFormContextKey, wizard)

const {
  isEdit,
  currentStep,
  currentStepMeta,
  form,
  rules,
  lastStepIndex,
  submitting,
  canSubmitCreate,
  close,
  prevStep,
  nextStep,
  handleSubmit,
} = wizard

function bindFormRef(el: FormInstance | null) {
  wizard.formRef.value = el ?? undefined
}
</script>

<template>
  <el-drawer
    :model-value="visible"
    :title="isEdit ? '编辑路由' : '新建路由'"
    direction="rtl"
    size="960px"
    destroy-on-close
    class="route-drawer"
    :with-header="true"
    @close="close"
  >
    <div class="route-drawer-shell">
      <div class="route-wizard">
        <RouteFormWizardSidebar />

        <div class="wizard-body">
          <header class="wizard-body-head">
            <h3 class="wizard-body-title">{{ currentStepMeta.title }}</h3>
            <p class="wizard-body-desc">{{ currentStepMeta.desc }}</p>
          </header>

          <div class="wizard-body-scroll">
            <el-form :ref="bindFormRef" :model="form" :rules="rules" label-position="top" class="route-form">
              <RouteFormBasicStep v-show="currentStep === 0" />
              <RouteFormLoadBalanceStep v-show="currentStep === 1" />
              <RouteFormBackendsStep v-show="currentStep === 2" />
              <RouteFormProxyLimitsStep v-show="currentStep === 3" />
              <RouteFormPathRewriteStep v-show="currentStep === 4" />
              <RouteFormHeadersStep v-show="currentStep === 5" />
              <RouteFormAuthStep v-show="currentStep === 6" />
            </el-form>
          </div>
        </div>
      </div>

      <footer class="route-drawer-footer">
        <slot name="footer">
          <div class="route-drawer-footer__actions">
            <el-button @click="close">取消</el-button>
            <el-button v-if="currentStep > 0" @click="prevStep">上一步</el-button>
            <el-button v-if="currentStep < lastStepIndex" @click="nextStep">下一步</el-button>
            <el-button
              type="primary"
              :loading="submitting"
              :disabled="!isEdit && !canSubmitCreate"
              @click="handleSubmit"
            >
              保存
            </el-button>
          </div>
        </slot>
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

.route-wizard {
  display: flex;
  gap: 0;
  flex: 1;
  min-height: 0;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: var(--el-border-radius-base);
  overflow: hidden;
  background: var(--el-bg-color);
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
  display: flex;
  flex-direction: column;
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

.wizard-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.wizard-body-head {
  flex-shrink: 0;
  padding: 20px 24px 0;
}

.wizard-body-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.wizard-body-desc {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.wizard-body-scroll {
  flex: 1;
  min-height: 0;
  min-width: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 16px 24px 12px;
}

.route-form {
  min-width: 0;
}
</style>
