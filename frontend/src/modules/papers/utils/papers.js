export const parseStatusMeta = {
  READY: { label: '已完成', type: 'success', className: 'success' },
  PROCESSING: { label: '解析中', type: 'warning', className: 'warning' },
  PENDING: { label: '排队中', type: 'info', className: 'info' },
  FAILED: { label: '失败', type: 'danger', className: 'danger' },
}

export const taskStatusMeta = {
  SUCCESS: { label: '成功', type: 'success', className: 'success' },
  PROCESSING: { label: '处理中', type: 'warning', className: 'warning' },
  PENDING: { label: '排队中', type: 'info', className: 'info' },
  PAUSED: { label: '已暂停', type: 'info', className: 'info' },
  FAILED: { label: '失败', type: 'danger', className: 'danger' },
}

export function getParseStatusMeta(status) {
  return parseStatusMeta[status] || { label: status || '未知', type: 'info', className: 'info' }
}

export function getTaskStatusMeta(status) {
  return taskStatusMeta[status] || { label: status || '未知', type: 'info', className: 'info' }
}

export function formatDateTime(value) {
  if (!value) {
    return '暂无'
  }
  return new Date(value).toLocaleString('zh-CN', {
    hour12: false,
  })
}

export function safeExcerpt(text, limit = 140) {
  const normalized = (text || '').replace(/\s+/g, ' ').trim()
  if (!normalized) {
    return '暂无内容'
  }
  if (normalized.length <= limit) {
    return normalized
  }
  return `${normalized.slice(0, limit - 3).trim()}...`
}

export function buildPaperFileUrl(paperId) {
  return `/api/papers/${paperId}/file`
}

export function summarizeTaskCounts(tasks = []) {
  return tasks.reduce(
    (accumulator, task) => {
      accumulator.total += 1
      if (task.status === 'SUCCESS') {
        accumulator.success += 1
      }
      if (task.status === 'FAILED') {
        accumulator.failed += 1
      }
      if (task.status === 'PENDING' || task.status === 'PROCESSING') {
        accumulator.processing += 1
      }
      if (task.status === 'PAUSED') {
        accumulator.paused += 1
      }
      return accumulator
    },
    { total: 0, success: 0, failed: 0, processing: 0, paused: 0 },
  )
}
