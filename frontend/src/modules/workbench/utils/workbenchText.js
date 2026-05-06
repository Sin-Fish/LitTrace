export function scopeLabel(scope) {
  if (scope === 'CURRENT_PAPER') {
    return '当前论文'
  }
  if (scope === 'RELATED_PAPERS') {
    return '关联资料'
  }
  return '全库问答'
}

export function buildHistoryMeta(session) {
  return `${scopeLabel(session.scope)} · ${session.messages.length} 条消息 · ${formatRelativeTime(session.updatedAt)}`
}

export function buildTitle(question) {
  return question.length > 34 ? `${question.slice(0, 34)}...` : question
}

export function splitParagraphs(text) {
  return String(text || '')
    .split(/\n+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function buildSummary(session) {
  if (!session || session.messages.length === 0) {
    return ''
  }

  const firstQuestion = session.messages.find((message) => message.role === 'user')?.content || '新会话'
  const lastAnswer = [...session.messages].reverse().find((message) => message.role === 'assistant' && !message.pending)?.content || ''

  if (!lastAnswer) {
    return firstQuestion
  }

  const conciseAnswer = lastAnswer.replace(/\s+/g, ' ').trim()
  return `${firstQuestion}。当前讨论重点：${conciseAnswer.slice(0, 90)}${conciseAnswer.length > 90 ? '...' : ''}`
}

export function formatRelativeTime(value) {
  if (!value) {
    return '刚刚'
  }

  const date = new Date(value)
  const diff = Date.now() - date.getTime()
  const minutes = Math.max(1, Math.floor(diff / 60000))

  if (minutes < 60) {
    return `${minutes} 分钟前`
  }

  if (isToday(value)) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', hour12: false })
  }

  const yesterday = new Date()
  yesterday.setDate(yesterday.getDate() - 1)
  if (date.toDateString() === yesterday.toDateString()) {
    return '昨天'
  }

  return date.toLocaleDateString('zh-CN', { month: 'numeric', day: 'numeric' })
}

export function isToday(value) {
  const date = new Date(value)
  const now = new Date()
  return date.toDateString() === now.toDateString()
}

export function evidenceKey(evidence) {
  return `${evidence.paperId}-${evidence.sectionTitle || ''}-${evidence.pageNo || ''}-${evidence.score}`
}

export function generateId() {
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`
}

export function sanitizeFileName(value) {
  return value.replace(/[<>:"/\\|?*\u0000-\u001f]/g, '_')
}
