import { ElLoading } from 'element-plus'
import type { LoadingInstance } from 'element-plus/es/components/loading/src/loading'

let pendingCount = 0
let loadingInstance: LoadingInstance | null = null

export function showRequestLoading() {
  pendingCount += 1
  if (pendingCount === 1) {
    loadingInstance = ElLoading.service({
      lock: true,
      text: '加载中...',
      background: 'rgba(255, 255, 255, 0.65)',
    })
  }
}

export function hideRequestLoading() {
  if (pendingCount <= 0) return
  pendingCount -= 1
  if (pendingCount === 0 && loadingInstance) {
    loadingInstance.close()
    loadingInstance = null
  }
}

export function resetRequestLoading() {
  pendingCount = 0
  if (loadingInstance) {
    loadingInstance.close()
    loadingInstance = null
  }
}
