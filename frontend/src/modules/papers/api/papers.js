import { apiDelete, apiGet, apiPost, apiPut } from '@/api/client'

export function listPapers(params) {
  return apiGet('/papers', { params })
}

export function getPaperDetail(paperId) {
  return apiGet(`/papers/${paperId}`)
}

export function getPaperGraph(paperId) {
  return apiGet(`/papers/${paperId}/graph`)
}

export function askQuestion(payload) {
  return apiPost('/qa', payload)
}

export function listQaSessions(params = {}) {
  return apiGet('/qa/sessions', { params })
}

export function getQaSession(sessionId) {
  return apiGet(`/qa/sessions/${sessionId}`)
}

export function saveQaSession(payload) {
  return apiPost('/qa/sessions', payload)
}

export function deleteQaSession(sessionId) {
  return apiDelete(`/qa/sessions/${sessionId}`)
}

export function uploadPapers(files) {
  const formData = new FormData()
  files.forEach((file) => {
    formData.append('files', file)
  })
  return apiPost('/papers/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  })
}

export function listTasks(params) {
  return apiGet('/admin/tasks', { params })
}

export function moveTaskToFront(taskId) {
  return apiPost(`/admin/tasks/${taskId}/front`)
}

export function pauseTask(taskId) {
  return apiPost(`/admin/tasks/${taskId}/pause`)
}

export function resumeTask(taskId) {
  return apiPost(`/admin/tasks/${taskId}/resume`)
}

export function retryTask(taskId) {
  return apiPost(`/admin/tasks/${taskId}/retry`)
}

export function deleteTask(taskId) {
  return apiDelete(`/admin/tasks/${taskId}`)
}

export function updatePaper(paperId, payload) {
  return apiPut(`/admin/papers/${paperId}`, payload)
}

export function getPaperFileUrl(paperId) {
  return `/api/papers/${paperId}/file`
}
