import { HANDOFF_STORAGE_KEY } from '@/modules/workbench/constants.js'

export function writeWorkbenchHandoff(payload) {
  if (!payload) {
    return
  }

  window.sessionStorage.setItem(HANDOFF_STORAGE_KEY, JSON.stringify(payload))
}

export function consumeWorkbenchHandoff() {
  const raw = window.sessionStorage.getItem(HANDOFF_STORAGE_KEY)
  if (!raw) {
    return null
  }

  window.sessionStorage.removeItem(HANDOFF_STORAGE_KEY)

  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}
