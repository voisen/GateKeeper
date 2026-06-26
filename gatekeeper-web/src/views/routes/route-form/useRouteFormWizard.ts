import { computed, reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import type { HeaderVariable } from '@/constants/headerVariables'
import { DEFAULT_COMPRESSION_CONTENT_TYPES } from '@/constants/compression'
import type { Route, RouteCreatePayload } from '@/types'
import { FORWARD_WHITELIST_PRESETS, PATH_REWRITE_PRESET_GROUPS, wizardSteps } from './constants'
import type { CustomHeaderRow, PathRewritePreset } from './types'

export type RouteFormWizardProps = {
  visible: boolean
  route?: Route | null
}

export type RouteFormWizardEmit = {
  (event: 'update:visible', value: boolean): void
  (event: 'submit', payload: RouteCreatePayload, isEdit: boolean): void
}

export function useRouteFormWizard(props: RouteFormWizardProps, emit: RouteFormWizardEmit) {
  const formRef = ref<FormInstance>()
  const currentStep = ref(0)
  const submitting = ref(false)

  const isEdit = computed(() => !!props.route)

  const firstOptionalStepIndex = computed(() => wizardSteps.findIndex((step) => step.optional))

  const lastStepIndex = computed(() => wizardSteps.length - 1)

  const stripPrefixPreview = computed(() => {
    const sample = '/api/user/list'
    const parts = sample.split('/').filter(Boolean)
    const layers = form.stripPrefix ?? 0
    if (layers <= 0) return sample
    const rest = parts.slice(layers).join('/')
    return rest ? `/${rest}` : '/'
  })

  const activeBackendCount = computed(() => form.backends.filter((b) => b.enabled).length)

  const sortedBackendEntries = computed(() =>
    form.backends
      .map((backend, index) => ({ backend, index }))
      .sort((a, b) => {
        if (a.backend.enabled !== b.backend.enabled) {
          return a.backend.enabled ? -1 : 1
        }
        return (b.backend.weight ?? 1) - (a.backend.weight ?? 1)
      }),
  )

  const enabledBackendWeightTotal = computed(() => {
    const total = form.backends
      .filter((b) => b.enabled)
      .reduce((sum, b) => sum + (b.weight ?? 1), 0)
    return total || 1
  })

  function backendWeightShare(backend: (typeof form.backends)[number]) {
    if (!backend.enabled) return 0
    return Math.round(((backend.weight ?? 1) / enabledBackendWeightTotal.value) * 100)
  }

  function prepareBackendsPayload() {
    const valid = form.backends.filter((b) => b.uri.trim())
    const sorted = [...valid].sort((a, b) => (b.weight ?? 1) - (a.weight ?? 1))
    return sorted.map((backend, index) => ({
      ...backend,
      uri: backend.uri.trim(),
      sortOrder: index,
    }))
  }

  const currentStepMeta = computed(() => wizardSteps[currentStep.value])

  function isStepDisabled(index: number) {
    return !isEdit.value && index > currentStep.value
  }

  function goToStep(index: number) {
    if (isStepDisabled(index)) return
    currentStep.value = index
  }

  const activeVarPickerRow = ref<number | null>(null)

  function toggleVarPicker(index: number) {
    activeVarPickerRow.value = activeVarPickerRow.value === index ? null : index
  }

  function closeVarPicker() {
    activeVarPickerRow.value = null
  }

  const tokenSources = reactive({
    useHeader: true,
    headerName: 'Authorization',
    useQuery: false,
    queryName: 'token',
    useCookie: false,
    cookieName: 'SESSION',
  })

  const pathRewrite = reactive({
    enabled: false,
    regex: '',
    replacement: '',
  })

  const proxyLimits = reactive({
    useConnectTimeout: false,
    connectTimeoutSec: 60,
    useReadTimeout: false,
    readTimeoutSec: 60,
    useSendTimeout: false,
    sendTimeoutSec: 60,
    useMaxBody: false,
    maxClientBodyMb: 1,
    responseCompressionMinKb: 1,
    compressionContentTypes: [] as string[],
  })

  function defaultCompressionContentTypes() {
    return [...DEFAULT_COMPRESSION_CONTENT_TYPES]
  }

  function resetCompressionContentTypes() {
    proxyLimits.compressionContentTypes.splice(
      0,
      proxyLimits.compressionContentTypes.length,
      ...defaultCompressionContentTypes(),
    )
  }

  function normalizedCompressionContentTypes() {
    return proxyLimits.compressionContentTypes.map((item) => item.trim()).filter(Boolean)
  }

  function addCompressionContentType() {
    proxyLimits.compressionContentTypes.push('')
  }

  function removeCompressionContentType(index: number) {
    proxyLimits.compressionContentTypes.splice(index, 1)
  }

  function resetProxyLimits() {
    proxyLimits.useConnectTimeout = false
    proxyLimits.connectTimeoutSec = 60
    proxyLimits.useReadTimeout = false
    proxyLimits.readTimeoutSec = 60
    proxyLimits.useSendTimeout = false
    proxyLimits.sendTimeoutSec = 60
    proxyLimits.useMaxBody = false
    proxyLimits.maxClientBodyMb = 1
    proxyLimits.responseCompressionMinKb = 1
    proxyLimits.compressionContentTypes.splice(0)
  }

  function loadProxyLimits(route: Route) {
    resetProxyLimits()
    if (route.connectTimeoutMs && route.connectTimeoutMs > 0) {
      proxyLimits.useConnectTimeout = true
      proxyLimits.connectTimeoutSec = Math.round(route.connectTimeoutMs / 1000)
    }
    if (route.readTimeoutMs && route.readTimeoutMs > 0) {
      proxyLimits.useReadTimeout = true
      proxyLimits.readTimeoutSec = Math.round(route.readTimeoutMs / 1000)
    }
    if (route.sendTimeoutMs && route.sendTimeoutMs > 0) {
      proxyLimits.useSendTimeout = true
      proxyLimits.sendTimeoutSec = Math.round(route.sendTimeoutMs / 1000)
    }
    if (route.maxClientBodyBytes && route.maxClientBodyBytes > 0) {
      proxyLimits.useMaxBody = true
      proxyLimits.maxClientBodyMb = Math.max(1, Math.round(route.maxClientBodyBytes / (1024 * 1024)))
    }
    if (route.responseCompressionMinBytes && route.responseCompressionMinBytes > 0) {
      proxyLimits.responseCompressionMinKb = Math.max(1, Math.round(route.responseCompressionMinBytes / 1024))
    } else if (route.responseCompressionEnabled) {
      proxyLimits.responseCompressionMinKb = 1
    }
    if (route.responseCompressionEnabled) {
      const types = route.responseCompressionContentTypes?.length
        ? route.responseCompressionContentTypes
        : defaultCompressionContentTypes()
      proxyLimits.compressionContentTypes.splice(0, proxyLimits.compressionContentTypes.length, ...types)
    }
  }

  function applyProxyLimitsToForm() {
    form.connectTimeoutMs = proxyLimits.useConnectTimeout
      ? Math.max(1, proxyLimits.connectTimeoutSec) * 1000
      : undefined
    form.readTimeoutMs = proxyLimits.useReadTimeout
      ? Math.max(1, proxyLimits.readTimeoutSec) * 1000
      : undefined
    form.sendTimeoutMs = proxyLimits.useSendTimeout
      ? Math.max(1, proxyLimits.sendTimeoutSec) * 1000
      : undefined
    form.maxClientBodyBytes = proxyLimits.useMaxBody
      ? Math.max(1, proxyLimits.maxClientBodyMb) * 1024 * 1024
      : undefined
    form.responseCompressionMinBytes = form.responseCompressionEnabled
      ? Math.max(1, proxyLimits.responseCompressionMinKb) * 1024
      : undefined
    if (!form.responseCompressionEnabled) {
      form.responseCompressionContentTypes = undefined
    } else {
      const types = normalizedCompressionContentTypes()
      form.responseCompressionContentTypes = types.length ? types : undefined
    }
  }

  const headerConfig = reactive({
    forwardMode: 'all' as 'all' | 'whitelist',
    forwardNames: [] as string[],
    customHeaders: [] as CustomHeaderRow[],
  })

  const defaultForm = (): RouteCreatePayload => ({
    routeId: '',
    name: '',
    pathPattern: '',
    pathMatchType: 'PREFIX',
    protocol: 'HTTP',
    stripPrefix: 0,
    loadBalanceMode: 'ROUND_ROBIN',
    sessionSticky: false,
    ignoreSslVerification: false,
    responseCompressionEnabled: false,
    enabled: true,
    authEnabled: false,
    authType: 'HTTP',
    tokenHeader: 'Authorization',
    returnUrlParam: 'returnUrl',
    authExcludePaths: [],
    authHostWhitelist: [],
    backends: [{ uri: '', weight: 1, enabled: true, sortOrder: 0 }],
    forwardHeaderNames: [],
    customRequestHeaders: {},
  })

  const form = reactive<RouteCreatePayload>(defaultForm())

  const canSubmitCreate = computed(() => {
    if (!form.routeId.trim() || !form.pathPattern.trim()) return false
    if (!form.backends.length || form.backends.some((b) => !b.uri.trim())) return false
    if (pathRewrite.enabled && !pathRewrite.regex.trim()) return false
    if (form.authEnabled) {
      const hasTokenSource =
        (tokenSources.useHeader && tokenSources.headerName.trim()) ||
        (tokenSources.useQuery && tokenSources.queryName.trim()) ||
        (tokenSources.useCookie && tokenSources.cookieName.trim())
      if (!hasTokenSource) return false
    }
    return true
  })

  function resetTokenSources() {
    tokenSources.useHeader = true
    tokenSources.headerName = 'Authorization'
    tokenSources.useQuery = false
    tokenSources.queryName = 'token'
    tokenSources.useCookie = false
    tokenSources.cookieName = 'SESSION'
  }

  function resetHeaderConfig() {
    headerConfig.forwardMode = 'all'
    headerConfig.forwardNames = []
    headerConfig.customHeaders = []
    activeVarPickerRow.value = null
  }

  function resetPathRewrite() {
    pathRewrite.enabled = false
    pathRewrite.regex = ''
    pathRewrite.replacement = ''
  }

  function loadPathRewrite(route: Route) {
    if (route.rewritePathRegex) {
      pathRewrite.enabled = true
      pathRewrite.regex = route.rewritePathRegex
      pathRewrite.replacement = route.rewritePathReplacement ?? ''
    } else {
      resetPathRewrite()
    }
  }

  function applyPathRewritePreset(preset: PathRewritePreset) {
    pathRewrite.enabled = true
    pathRewrite.regex = preset.regex
    pathRewrite.replacement = preset.replacement
  }

  function applyPathRewriteToForm() {
    if (pathRewrite.enabled && pathRewrite.regex.trim()) {
      form.rewritePathRegex = pathRewrite.regex.trim()
      form.rewritePathReplacement = pathRewrite.replacement.trim()
    } else {
      form.rewritePathRegex = undefined
      form.rewritePathReplacement = undefined
    }
  }

  function loadTokenSources(route: Route) {
    tokenSources.useHeader = !!route.tokenHeader
    tokenSources.headerName = route.tokenHeader || 'Authorization'
    tokenSources.useQuery = !!route.tokenQueryParam
    tokenSources.queryName = route.tokenQueryParam || 'token'
    tokenSources.useCookie = !!route.tokenCookie
    tokenSources.cookieName = route.tokenCookie || 'SESSION'
  }

  function normalizeHeaderName(name: string) {
    return name.trim().toLowerCase()
  }

  function findCustomHeaderIndex(headerName: string, excludeIndex = -1) {
    const normalized = normalizeHeaderName(headerName)
    if (!normalized) return -1
    return headerConfig.customHeaders.findIndex(
      (row, index) => index !== excludeIndex && normalizeHeaderName(row.key) === normalized,
    )
  }

  function dedupeCustomHeaderRows() {
    const deduped: CustomHeaderRow[] = []
    for (const row of headerConfig.customHeaders) {
      const key = row.key.trim()
      if (!key) {
        deduped.push({ ...row })
        continue
      }
      const existingIndex = deduped.findIndex((item) => normalizeHeaderName(item.key) === normalizeHeaderName(key))
      if (existingIndex >= 0) {
        deduped[existingIndex] = { key, value: row.value }
      } else {
        deduped.push({ key, value: row.value })
      }
    }
    headerConfig.customHeaders.splice(0, headerConfig.customHeaders.length, ...deduped)
  }

  function dedupeForwardHeaderNames(names: string[]) {
    const result: string[] = []
    for (const name of names) {
      const trimmed = name.trim()
      if (!trimmed) continue
      const index = result.findIndex((item) => item.toLowerCase() === trimmed.toLowerCase())
      if (index >= 0) {
        result.splice(index, 1)
      }
      result.push(trimmed)
    }
    return result
  }

  function onCustomHeaderKeyBlur(index: number) {
    const row = headerConfig.customHeaders[index]
    if (!row?.key.trim()) return
    const duplicateIndex = findCustomHeaderIndex(row.key, index)
    if (duplicateIndex >= 0) {
      headerConfig.customHeaders[duplicateIndex].value = row.value
      headerConfig.customHeaders.splice(index, 1)
      ElMessage.warning(`请求头 ${row.key.trim()} 已存在，已合并到已有项`)
    }
  }

  function generateRevokeToken() {
    const bytes = new Uint8Array(24)
    crypto.getRandomValues(bytes)
    form.tokenRevokeAuthToken = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('')
  }

  function loadHeaderConfig(route: Route) {
    const names = route.forwardHeaderNames || []
    headerConfig.forwardMode = names.length ? 'whitelist' : 'all'
    headerConfig.forwardNames = [...names]
    headerConfig.customHeaders = Object.entries(route.customRequestHeaders || {}).map(([key, value]) => ({
      key,
      value,
    }))
    dedupeCustomHeaderRows()
  }

  function applyTokenSourcesToForm() {
    form.tokenHeader = tokenSources.useHeader ? tokenSources.headerName.trim() || 'Authorization' : undefined
    form.tokenQueryParam = tokenSources.useQuery ? tokenSources.queryName.trim() || undefined : undefined
    form.tokenCookie = tokenSources.useCookie ? tokenSources.cookieName.trim() || undefined : undefined
  }

  function applyHeaderConfigToForm() {
    dedupeCustomHeaderRows()
    form.forwardHeaderNames =
      headerConfig.forwardMode === 'whitelist'
        ? dedupeForwardHeaderNames(headerConfig.forwardNames)
        : []
    const custom: Record<string, string> = {}
    for (const row of headerConfig.customHeaders) {
      const key = row.key.trim()
      if (!key) continue
      const existingKey = Object.keys(custom).find((item) => item.toLowerCase() === key.toLowerCase())
      if (existingKey) {
        delete custom[existingKey]
      }
      custom[key] = row.value
    }
    form.customRequestHeaders = custom
  }

  function applyForwardWhitelistPreset(headers: readonly string[]) {
    headerConfig.forwardNames = dedupeForwardHeaderNames([...headerConfig.forwardNames, ...headers])
  }

  function addCustomHeader() {
    headerConfig.customHeaders.push({ key: '', value: '' })
    activeVarPickerRow.value = headerConfig.customHeaders.length - 1
  }

  function removeCustomHeader(index: number) {
    headerConfig.customHeaders.splice(index, 1)
    if (activeVarPickerRow.value === index) {
      activeVarPickerRow.value = null
    } else if (activeVarPickerRow.value != null && activeVarPickerRow.value > index) {
      activeVarPickerRow.value -= 1
    }
  }

  function applyHeaderVariableToRow(index: number, variable: HeaderVariable) {
    const row = headerConfig.customHeaders[index]
    if (!row) return
    if (!row.key.trim()) {
      row.key = variable.suggestedHeader
    }
    row.value = variable.key
    onCustomHeaderKeyBlur(index)
  }

  function applyHeaderVariableQuick(variable: HeaderVariable) {
    const existingIndex = findCustomHeaderIndex(variable.suggestedHeader)
    if (existingIndex >= 0) {
      applyHeaderVariableToRow(existingIndex, variable)
      return
    }
    const keyEmptyIndex = headerConfig.customHeaders.findIndex((row) => !row.key.trim())
    if (keyEmptyIndex >= 0) {
      applyHeaderVariableToRow(keyEmptyIndex, variable)
      return
    }
    headerConfig.customHeaders.push({
      key: variable.suggestedHeader,
      value: variable.key,
    })
  }

  const rules: FormRules = {
    routeId: [{ required: true, message: '请输入路由 ID', trigger: 'blur' }],
    pathPattern: [{ required: true, message: '请输入路径匹配规则', trigger: 'blur' }],
  }

  watch(
    () => form.responseCompressionEnabled,
    (enabled) => {
      if (enabled && !proxyLimits.compressionContentTypes.length) {
        resetCompressionContentTypes()
      }
      if (!enabled) {
        proxyLimits.compressionContentTypes.splice(0)
      }
    },
  )

  watch(
    () => [props.visible, props.route?.routeId] as const,
    ([visible]) => {
      if (!visible) return
      currentStep.value = 0
      submitting.value = false
      Object.assign(form, defaultForm())
      resetTokenSources()
      resetHeaderConfig()
      resetPathRewrite()
      resetProxyLimits()
      if (props.route) {
        Object.assign(form, {
          routeId: props.route.routeId,
          name: props.route.name,
          pathPattern: props.route.pathPattern,
          pathMatchType: props.route.pathMatchType || 'PREFIX',
          protocol: props.route.protocol === 'RPC' ? 'RPC' : 'HTTP',
          stripPrefix: props.route.stripPrefix,
          rewritePathRegex: props.route.rewritePathRegex,
          rewritePathReplacement: props.route.rewritePathReplacement,
          loadBalanceMode: props.route.loadBalanceMode,
          sessionSticky: props.route.sessionSticky,
          ignoreSslVerification: props.route.ignoreSslVerification ?? false,
          enabled: props.route.enabled,
          authEnabled: props.route.authEnabled,
          authType: props.route.authType,
          tokenHeader: props.route.tokenHeader,
          tokenQueryParam: props.route.tokenQueryParam,
          tokenCookie: props.route.tokenCookie,
          upstreamAuthUrl: props.route.upstreamAuthUrl,
          upstreamRpcAuthService: props.route.upstreamRpcAuthService,
          tokenRevokeAuthToken: props.route.tokenRevokeAuthToken,
          loginUrl: props.route.loginUrl,
          returnUrlParam: props.route.returnUrlParam,
          authExcludePaths: props.route.authExcludePaths || [],
          authHostWhitelist: props.route.authHostWhitelist || [],
          forwardHeaderNames: props.route.forwardHeaderNames || [],
          customRequestHeaders: props.route.customRequestHeaders || {},
          responseCompressionEnabled: props.route.responseCompressionEnabled ?? false,
          backends: [...props.route.backends]
            .map((b) => ({
              uri: b.uri,
              weight: b.weight,
              enabled: b.enabled,
              sortOrder: b.sortOrder,
            }))
            .sort((a, b) => (b.weight ?? 1) - (a.weight ?? 1)),
        })
        loadTokenSources(props.route)
        loadHeaderConfig(props.route)
        loadPathRewrite(props.route)
        loadProxyLimits(props.route)
      }
    },
  )

  function addBackend() {
    form.backends.push({ uri: '', weight: 1, enabled: true, sortOrder: 0 })
  }

  function removeBackend(index: number) {
    if (form.backends.length <= 1) return
    form.backends.splice(index, 1)
  }

  function close() {
    emit('update:visible', false)
  }

  async function nextStep() {
    if (currentStep.value === 0) {
      const valid = await formRef.value?.validateField(['routeId', 'pathPattern']).catch(() => false)
      if (!valid) return
    }
    if (currentStep.value === 2) {
      if (!form.backends.length || form.backends.some((b) => !b.uri.trim())) return
    }
    if (currentStep.value === 4) {
      if (pathRewrite.enabled && !pathRewrite.regex.trim()) {
        ElMessage.warning('请填写路径重写正则表达式')
        return
      }
    }
    if (currentStep.value < lastStepIndex.value) currentStep.value++
  }

  function prevStep() {
    if (currentStep.value > 0) currentStep.value--
  }

  async function handleSubmit() {
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) {
      currentStep.value = 0
      return
    }
    if (!form.backends.length || form.backends.some((b) => !b.uri.trim())) {
      currentStep.value = 2
      return
    }
    applyTokenSourcesToForm()
    applyHeaderConfigToForm()
    applyPathRewriteToForm()
    applyProxyLimitsToForm()
    if (form.responseCompressionEnabled && (!proxyLimits.responseCompressionMinKb || proxyLimits.responseCompressionMinKb < 1)) {
      ElMessage.warning('请指定响应压缩的最小大小')
      currentStep.value = 3
      return
    }
    if (form.responseCompressionEnabled && !normalizedCompressionContentTypes().length) {
      ElMessage.warning('请至少保留一项 Content-Type 白名单')
      currentStep.value = 3
      return
    }
    if (pathRewrite.enabled && !pathRewrite.regex.trim()) {
      ElMessage.warning('请填写路径重写正则表达式')
      currentStep.value = 4
      return
    }
    if (form.authEnabled && !form.tokenHeader && !form.tokenQueryParam && !form.tokenCookie) {
      ElMessage.warning('请至少启用一种 Token 提取方式')
      currentStep.value = 6
      return
    }
    submitting.value = true
    try {
      emit('submit', { ...form, backends: prepareBackendsPayload() }, isEdit.value)
    } finally {
      submitting.value = false
    }
  }

  return {
    formRef,
    currentStep,
    submitting,
    isEdit,
    wizardSteps,
    firstOptionalStepIndex,
    lastStepIndex,
    stripPrefixPreview,
    activeBackendCount,
    sortedBackendEntries,
    backendWeightShare,
    currentStepMeta,
    isStepDisabled,
    goToStep,
    activeVarPickerRow,
    toggleVarPicker,
    closeVarPicker,
    FORWARD_WHITELIST_PRESETS,
    PATH_REWRITE_PRESET_GROUPS,
    tokenSources,
    pathRewrite,
    proxyLimits,
    resetCompressionContentTypes,
    addCompressionContentType,
    removeCompressionContentType,
    headerConfig,
    form,
    canSubmitCreate,
    applyPathRewritePreset,
    onCustomHeaderKeyBlur,
    generateRevokeToken,
    applyForwardWhitelistPreset,
    addCustomHeader,
    removeCustomHeader,
    applyHeaderVariableToRow,
    applyHeaderVariableQuick,
    rules,
    addBackend,
    removeBackend,
    close,
    nextStep,
    prevStep,
    handleSubmit,
  }
}

export type RouteFormWizardContext = ReturnType<typeof useRouteFormWizard>
