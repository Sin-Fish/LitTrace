import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import { apiPost } from '@/api/client'
import {
  deleteQaSession,
  getQaSession,
  listPapers,
  listQaSessions,
  saveQaSession,
} from '@/modules/papers/api/papers'
import { promptSeeds, scopeOptions } from '@/modules/workbench/constants.js'
import { useWorkbenchSessionState } from '@/modules/workbench/composables/useWorkbenchSessionState.js'
import {
  buildTitle,
  buildHistoryMeta,
  buildSummary,
  evidenceKey,
  formatRelativeTime,
  generateId,
  sanitizeFileName,
  scopeLabel,
  splitParagraphs,
} from '@/modules/workbench/utils/workbenchText.js'
import { consumeWorkbenchHandoff } from '@/modules/workbench/utils/workbenchHandoff.js'

export function useWorkbench() {
  const route = useRoute()
  const router = useRouter()

  const historyCollapsed = ref(false)
  const openMenuKey = ref('')
  const activePopover = ref('')
  const loadingAsk = ref(false)
  const loadingSessions = ref(false)
  const composerText = ref('')
  const bubbleDockRef = ref(null)
  const chatScrollRef = ref(null)
  const contextPopoverRef = ref(null)
  const popoverInlineStyle = ref({})
  const papers = ref([])
  let currentAbortController = null

  const {
    sessions,
    activeSessionId,
    draftScope,
    draftPaperId,
    activeSession,
    activeMessages,
    visibleSessions,
    groupedSessions,
    availablePapers,
    currentScope,
    currentPaperId,
    currentSettings,
    currentScopeLabel,
    contextDocuments,
    activeSummary,
    touchSession,
    syncRoute,
    ensureDraftPaperSelection,
    createSession,
  } = useWorkbenchSessionState({ route, router, papers })

  const evidenceBubbleLabel = computed(() => (currentSettings.value.showEvidence ? '已开启' : '仅答案'))
  const showEmptyState = computed(() => !activeSession.value || activeMessages.value.length === 0)
  const chatTitle = computed(() => activeSession.value?.title || '新建对话')

  const chatSubtitle = computed(() => {
    const evidenceText = currentSettings.value.showEvidence ? '返回证据片段' : '仅返回答案'
    return `当前会话 · ${currentScopeLabel.value} · ${evidenceText}`
  })

  const popoverTitle = computed(() => {
    switch (activePopover.value) {
      case 'range':
        return '检索范围'
      case 'evidence':
        return '证据策略'
      case 'docs':
        return '命中资料'
      case 'summary':
        return '会话摘要'
      default:
        return ''
    }
  })

  const popoverDesc = computed(() => {
    switch (activePopover.value) {
      case 'range':
        return '控制这一轮提问会在什么范围内检索。'
      case 'evidence':
        return '控制回答返回哪些证据与来源信息。'
      case 'docs':
        return '查看或切换当前会话使用的资料。'
      case 'summary':
        return '查看当前会话的摘要与主题记忆。'
      default:
        return ''
    }
  })

  const scopeDescription = computed(() => {
    if (currentScope.value === 'CURRENT_PAPER') {
      return '当前回答只围绕一篇资料展开，适合阅读单篇论文、解释方法、追问摘要与证据。'
    }
    if (currentScope.value === 'RELATED_PAPERS') {
      return '当前回答会围绕焦点资料及其关联资料检索，适合比较方法、追溯引用关系和展开相邻论文。'
    }
    return '当前回答会在整个资料库范围内检索，适合做综述、比较、补方向和寻找系统基础文献。'
  })

  watch(
    () => activeSessionId.value,
    async () => {
      await nextTick()
      scrollChatViewport(showEmptyState.value ? 'auto' : 'smooth')
    },
  )

  watch(
    () => activeMessages.value.length,
    async (nextLength, previousLength) => {
      if (nextLength === previousLength) {
        return
      }
      await nextTick()
      scrollChatViewport(previousLength > 0 ? 'smooth' : 'auto')
    },
  )

  watch(
    () => activePopover.value,
    async (value) => {
      if (!value) {
        popoverInlineStyle.value = {}
        return
      }
      await nextTick()
      updatePopoverPosition()
    },
  )

  onMounted(async () => {
    const response = await listPapers({ page: 0, size: 80 })
    papers.value = response.items
    await hydrateRemoteSessions()
    ensureDraftPaperSelection()

    const handledHandoff = await importTransferredConversation()
    await importRemoteQaSession()

    if (!activeSessionId.value && visibleSessions.value.length > 0 && !handledHandoff) {
      activeSessionId.value = visibleSessions.value[0].id
    }

    syncRoute()
    window.addEventListener('resize', handleWorkbenchResize)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', handleWorkbenchResize)
  })

  function handleWorkbenchResize() {
    if (!activePopover.value) {
      return
    }
    updatePopoverPosition()
  }

  function updatePopoverPosition() {
    const dock = bubbleDockRef.value
    const popover = contextPopoverRef.value
    if (!dock || !popover || !activePopover.value) {
      return
    }

    const anchor = dock.querySelector(`.context-bubble[data-popover-key="${activePopover.value}"]`)
    if (!anchor) {
      return
    }

    const dockRect = dock.getBoundingClientRect()
    const anchorRect = anchor.getBoundingClientRect()
    const popoverRect = popover.getBoundingClientRect()
    const anchorCenter = anchorRect.left - dockRect.left + anchorRect.width / 2
    const maxLeft = Math.max(0, dockRect.width - popoverRect.width)
    const left = Math.min(Math.max(anchorCenter - popoverRect.width / 2, 0), maxLeft)
    const arrowLeft = Math.min(Math.max(anchorCenter - left, 24), Math.max(popoverRect.width - 24, 24))

    popoverInlineStyle.value = {
      left: `${left}px`,
      '--popover-arrow-left': `${arrowLeft}px`,
    }
  }

  function scrollChatViewport(behavior = 'smooth') {
    const container = chatScrollRef.value
    if (!container) {
      return
    }

    if (showEmptyState.value) {
      container.scrollTo({ top: 0, behavior })
      return
    }

    container.scrollTo({ top: container.scrollHeight, behavior })
  }

  function startNewChat() {
    activeSessionId.value = null
    composerText.value = ''
    closePopover()
    openMenuKey.value = ''

    if (route.query.paperId) {
      draftPaperId.value = Number(route.query.paperId)
      draftScope.value = 'CURRENT_PAPER'
    } else {
      draftScope.value = 'ENTIRE_LIBRARY'
      draftPaperId.value = availablePapers.value[0]?.id ?? null
    }

    syncRoute()
  }

  function selectSession(sessionId) {
    activeSessionId.value = sessionId
    openMenuKey.value = ''
    composerText.value = ''
    syncRoute()
  }

  function toggleMenu(menuKey) {
    closePopover()
    openMenuKey.value = openMenuKey.value === menuKey ? '' : menuKey
  }

  function closeTransientUi() {
    openMenuKey.value = ''
    closePopover()
  }

  function togglePopover(popoverKey) {
    openMenuKey.value = ''
    activePopover.value = activePopover.value === popoverKey ? '' : popoverKey
  }

  function closePopover() {
    activePopover.value = ''
  }

  async function updateScope(scope) {
    currentScope.value = scope

    if (scope !== 'ENTIRE_LIBRARY') {
      ensureDraftPaperSelection()
      if (!currentPaperId.value) {
        ElMessage.warning('请先上传可用资料后，再切换到单篇或关联问答。')
        currentScope.value = 'ENTIRE_LIBRARY'
        return
      }
    } else {
      currentPaperId.value = null
    }

    touchSessionIfActive()
    syncRoute()
  }

  async function toggleSetting(key) {
    if (!activeSession.value) {
      ElMessage.info('发送第一条问题后再保存证据设置。')
      return
    }

    activeSession.value[key] = !activeSession.value[key]
    touchSession(activeSession.value)
    await persistSessionSnapshot(activeSession.value)
  }

  async function selectContextPaper(paperId) {
    currentPaperId.value = paperId
    if (currentScope.value === 'ENTIRE_LIBRARY') {
      currentScope.value = 'CURRENT_PAPER'
    }
    touchSessionIfActive()
    syncRoute()
  }

  async function clearContextPaper() {
    currentPaperId.value = null
    currentScope.value = 'ENTIRE_LIBRARY'
    touchSessionIfActive()
    syncRoute()
  }

  async function clearContext() {
    currentScope.value = route.query.paperId ? 'CURRENT_PAPER' : 'ENTIRE_LIBRARY'
    currentPaperId.value = route.query.paperId ? Number(route.query.paperId) : null

    if (activeSession.value) {
      activeSession.value.showEvidence = true
      activeSession.value.showSources = true
      activeSession.value.showPageNumbers = true
      touchSession(activeSession.value)
      await persistSessionSnapshot(activeSession.value)
    }

    closePopover()
  }

  function quoteCurrentSummary() {
    const summary = activeSummary.value || buildSummary(activeSession.value)
    if (!summary) {
      ElMessage.info('当前会话还没有可引用的摘要。')
      return
    }

    composerText.value = composerText.value
      ? `${composerText.value}\n\n基于当前会话：${summary}`
      : `基于当前会话：${summary}`
  }

  async function refreshSummary() {
    if (!activeSession.value) {
      return
    }

    activeSession.value.summary = buildSummary(activeSession.value)
    touchSession(activeSession.value)
    await persistSessionSnapshot(activeSession.value)
  }

  async function clearSummary() {
    if (!activeSession.value) {
      return
    }

    activeSession.value.summary = ''
    touchSession(activeSession.value)
    await persistSessionSnapshot(activeSession.value)
  }

  async function runSeedPrompt(prompt) {
    composerText.value = prompt
    await submitQuestion(prompt)
  }

  async function submitQuestion(presetQuestion) {
    const question = (presetQuestion ?? composerText.value).trim()
    if (!question) {
      ElMessage.warning('请先输入问题。')
      return
    }

    if (currentScope.value !== 'ENTIRE_LIBRARY' && !currentPaperId.value) {
      ElMessage.warning('请先选择一篇焦点资料。')
      return
    }

    closePopover()
    openMenuKey.value = ''

    const session = activeSession.value || createSession(question)
    session.scope = currentScope.value
    session.paperId = currentScope.value === 'ENTIRE_LIBRARY' ? null : currentPaperId.value

    if (session.messages.length === 0) {
      session.title = buildTitle(question)
    }

    session.messages.push({
      id: generateId(),
      role: 'user',
      content: question,
      createdAt: new Date().toISOString(),
      scope: currentScope.value,
      evidences: [],
    })

    const pendingMessage = {
      id: generateId(),
      role: 'assistant',
      content: '正在检索资料库并整理答案…',
      createdAt: new Date().toISOString(),
      scope: currentScope.value,
      evidences: [],
      pending: true,
    }

    session.messages.push(pendingMessage)
    touchSession(session)
    composerText.value = ''
    loadingAsk.value = true

    currentAbortController = new AbortController()
    try {
      const previousId = session.id
      const response = await apiPost(
        '/qa',
        {
          sessionId: numericSessionId(session.id),
          paperId: currentScope.value === 'ENTIRE_LIBRARY' ? null : Number(currentPaperId.value),
          scope: currentScope.value,
          question,
        },
        { signal: currentAbortController.signal },
      )

      pendingMessage.pending = false
      pendingMessage.content = response.answer
      pendingMessage.scope = response.scope
      pendingMessage.evidences = response.evidences || []
      if (response.sessionId) {
        session.id = String(response.sessionId)
        if (activeSessionId.value === previousId) {
          activeSessionId.value = session.id
        }
      }
      session.summary = buildSummary(session)
      touchSession(session)
    } catch (error) {
      const aborted = currentAbortController?.signal.aborted
      session.messages = session.messages.filter((message) => message.id !== pendingMessage.id)
      if (aborted) {
        ElMessage.info('已停止本次生成。')
      }
      touchSession(session)
    } finally {
      currentAbortController = null
      loadingAsk.value = false
    }
  }

  function abortQuestion() {
    if (!currentAbortController) {
      return
    }
    currentAbortController.abort()
  }

  async function renameSession(sessionId) {
    const session = sessions.value.find((item) => item.id === sessionId)
    if (!session) {
      return
    }

    openMenuKey.value = ''
    const { value } = await ElMessageBox.prompt('输入新的会话标题', '重命名会话', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValue: session.title,
    }).catch(() => ({ value: null }))

    if (!value) {
      return
    }

    session.title = value.trim() || session.title
    touchSession(session)
    await persistSessionSnapshot(session)
  }

  function renameActiveSession() {
    if (!activeSession.value) {
      return
    }
    renameSession(activeSession.value.id)
  }

  async function deleteSession(sessionId) {
    const session = sessions.value.find((item) => item.id === sessionId)
    if (!session) {
      return
    }

    openMenuKey.value = ''
    const confirmed = await ElMessageBox.confirm('删除后无法恢复，是否继续？', '删除会话', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    }).then(() => true).catch(() => false)

    if (!confirmed) {
      return
    }

    sessions.value = sessions.value.filter((item) => item.id !== sessionId)
    const remoteId = numericSessionId(session.id)
    if (remoteId !== null) {
      await deleteQaSession(remoteId)
    }
    if (activeSessionId.value === sessionId) {
      activeSessionId.value = visibleSessions.value[0]?.id || null
    }
    syncRoute()
  }

  function deleteActiveSession() {
    if (!activeSession.value) {
      return
    }
    deleteSession(activeSession.value.id)
  }

  async function archiveSession(sessionId) {
    const session = sessions.value.find((item) => item.id === sessionId)
    if (!session) {
      return
    }

    session.archived = true
    touchSession(session)
    await persistSessionSnapshot(session)
    if (activeSessionId.value === sessionId) {
      activeSessionId.value = visibleSessions.value.find((item) => item.id !== sessionId)?.id || null
    }
    openMenuKey.value = ''
    syncRoute()
  }

  async function copyActiveSessionLink() {
    if (!activeSession.value) {
      return
    }

    const url = new URL(window.location.href)
    url.searchParams.set('sessionId', activeSession.value.id)
    if (activeSession.value.paperId) {
      url.searchParams.set('paperId', String(activeSession.value.paperId))
    } else {
      url.searchParams.delete('paperId')
    }

    await navigator.clipboard.writeText(url.toString())
    openMenuKey.value = ''
    ElMessage.success('会话链接已复制。')
  }

  function exportActiveSession() {
    if (!activeSession.value) {
      return
    }

    const lines = [
      activeSession.value.title,
      `范围：${scopeLabel(activeSession.value.scope)}`,
      '',
      ...activeSession.value.messages.flatMap((message) => [
        `${message.role === 'assistant' ? 'LitTrace' : '你'}：${message.content}`,
        ...(message.evidences || []).map((evidence) => `  - ${evidence.paperTitle}: ${evidence.excerpt}`),
        '',
      ]),
    ]

    const blob = new Blob([lines.join('\n')], { type: 'text/plain;charset=utf-8' })
    const objectUrl = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = objectUrl
    anchor.download = `${sanitizeFileName(activeSession.value.title)}.txt`
    anchor.click()
    URL.revokeObjectURL(objectUrl)
    openMenuKey.value = ''
  }

  function shouldShowEvidence(message) {
    return (activeSession.value?.showEvidence ?? true) && message.evidences?.length > 0
  }

  function bubbleScopeLabel(scope) {
    return scopeLabel(scope || currentScope.value)
  }

  function goLibrary() {
    router.push({ name: 'library' })
  }

  async function hydrateRemoteSessions() {
    loadingSessions.value = true
    try {
      const summaries = await listQaSessions()
      if (!summaries.length) {
        return
      }

      const details = await Promise.all(summaries.map((summary) => getQaSession(summary.id)))
      const remoteSessions = details.map(mapQaSessionDetailToWorkbenchSession)
      sessions.value = mergeRemoteSessions(remoteSessions, sessions.value)
    } finally {
      loadingSessions.value = false
    }
  }

  async function importTransferredConversation() {
    if (!route.query.handoff) {
      return false
    }

    const payload = consumeWorkbenchHandoff()
    const nextQuery = { ...route.query }
    delete nextQuery.handoff

    await router.replace({ name: 'workbench', query: nextQuery })

    if (!payload) {
      return false
    }

    const transferredSessionId = toPositiveSessionId(payload.qaSessionId)
    if (transferredSessionId !== null) {
      const remoteSession = await ensureRemoteSessionImported(transferredSessionId)
      activeSessionId.value = remoteSession.id
      draftScope.value = payload.scope || remoteSession.scope || 'CURRENT_PAPER'
      draftPaperId.value = payload.paperId ?? remoteSession.paperId ?? null
      composerText.value = payload.draftQuestion || ''
      syncRoute()
      return true
    }

    if ((!payload.messages || payload.messages.length === 0) && payload.draftQuestion) {
      activeSessionId.value = null
      draftScope.value = payload.scope || (payload.paperId ? 'CURRENT_PAPER' : 'ENTIRE_LIBRARY')
      draftPaperId.value = payload.paperId ?? null
      composerText.value = payload.draftQuestion
      syncRoute()
      return true
    }

    const importedSession = {
      id: generateId(),
      title: payload.title || buildTitle(payload.draftQuestion || payload.paperTitle || '转接会话'),
      scope: payload.scope || (payload.paperId ? 'CURRENT_PAPER' : 'ENTIRE_LIBRARY'),
      paperId: payload.paperId ?? null,
      createdAt: payload.transferredAt || new Date().toISOString(),
      updatedAt: new Date().toISOString(),
      archived: false,
      summary: payload.summary || '',
      showEvidence: true,
      showSources: true,
      showPageNumbers: true,
      messages: (payload.messages || []).map((message) => ({
        id: message.id || generateId(),
        role: message.role,
        content: message.content,
        createdAt: message.createdAt || new Date().toISOString(),
        scope: message.scope || payload.scope || 'CURRENT_PAPER',
        evidences: (message.evidences || []).map((evidence) => ({ ...evidence })),
      })),
    }

    if (importedSession.messages.length === 0 && !payload.draftQuestion) {
      return false
    }

    sessions.value = [importedSession, ...sessions.value]
    activeSessionId.value = importedSession.id
    draftScope.value = importedSession.scope
    draftPaperId.value = importedSession.paperId
    composerText.value = payload.draftQuestion || ''

    return true
  }

  async function importRemoteQaSession() {
    const qaSessionId = toPositiveSessionId(route.query.qaSessionId)
    if (qaSessionId === null) {
      return false
    }

    const importedSession = await ensureRemoteSessionImported(qaSessionId)
    activeSessionId.value = importedSession.id
    return true
  }

  async function persistSessionSnapshot(session) {
    if (!session || session.messages.length === 0) {
      return
    }

    try {
      const detail = await saveQaSession({
        id: numericSessionId(session.id),
        paperId: session.paperId ?? null,
        title: session.title,
        summary: session.summary || buildSummary(session),
        scope: session.scope,
        archived: !!session.archived,
        showEvidence: session.showEvidence ?? true,
        showSources: session.showSources ?? true,
        showPageNumbers: session.showPageNumbers ?? true,
        messages: session.messages
          .filter((message) => !message.pending)
          .map((message) => ({
            id: message.id,
            role: message.role,
            content: message.content,
            createdAt: message.createdAt,
            scope: message.scope || session.scope,
            evidences: (message.evidences || []).map((evidence) => ({
              paperId: evidence.paperId,
              paperTitle: evidence.paperTitle,
              sectionTitle: evidence.sectionTitle,
              pageNo: evidence.pageNo,
              excerpt: evidence.excerpt,
              score: evidence.score,
            })),
          })),
      })

      replaceSession(session.id, mapQaSessionDetailToWorkbenchSession(detail))
    } catch (error) {
      const message = String(error?.message || '')
      if (message.includes("Request method 'POST' is not supported")) {
        return
      }
      throw error
    }
  }

  function replaceSession(previousId, nextSession) {
    sessions.value = sessions.value.map((item) => (item.id === previousId ? nextSession : item))
    if (activeSessionId.value === previousId) {
      activeSessionId.value = nextSession.id
    }
  }

  async function ensureRemoteSessionImported(sessionId) {
    const existing = sessions.value.find((session) => numericSessionId(session.id) === sessionId)
    if (existing) {
      return existing
    }

    const detail = await getQaSession(sessionId)
    const importedSession = mapQaSessionDetailToWorkbenchSession(detail)
    sessions.value = [importedSession, ...sessions.value]
    return importedSession
  }

  function mergeRemoteSessions(remoteSessions, localSessions) {
    const drafts = localSessions.filter((session) => numericSessionId(session.id) === null)
    return [...drafts, ...remoteSessions]
  }

  function mapQaSessionDetailToWorkbenchSession(detail) {
    return {
      id: String(detail.id),
      title: detail.title || buildTitle(detail.question || '历史问答'),
      scope: detail.scope || 'CURRENT_PAPER',
      paperId: detail.paperId ?? null,
      createdAt: detail.createdAt || new Date().toISOString(),
      updatedAt: detail.updatedAt || new Date().toISOString(),
      archived: !!detail.archived,
      summary: detail.summary || '',
      showEvidence: detail.showEvidence ?? true,
      showSources: detail.showSources ?? true,
      showPageNumbers: detail.showPageNumbers ?? true,
      messages: (detail.messages || []).map((message) => ({
        id: message.id || generateId(),
        role: message.role,
        content: message.content,
        createdAt: message.createdAt || new Date().toISOString(),
        scope: message.scope || detail.scope || 'CURRENT_PAPER',
        evidences: (message.evidences || []).map((evidence) => ({ ...evidence })),
      })),
    }
  }

  function numericSessionId(value) {
    return /^\d+$/.test(String(value || '')) ? Number(value) : null
  }

  function toPositiveSessionId(value) {
    const sessionId = numericSessionId(value)
    return sessionId !== null && sessionId > 0 ? sessionId : null
  }

  function touchSessionIfActive() {
    if (!activeSession.value) {
      return
    }
    touchSession(activeSession.value)
    void persistSessionSnapshot(activeSession.value)
  }

  return {
    historyCollapsed,
    openMenuKey,
    activePopover,
    loadingAsk,
    loadingSessions,
    composerText,
    bubbleDockRef,
    chatScrollRef,
    contextPopoverRef,
    popoverInlineStyle,
    promptSeeds,
    scopeOptions,
    activeSessionId,
    activeSession,
    activeMessages,
    visibleSessions,
    groupedSessions,
    currentScope,
    currentPaperId,
    currentScopeLabel,
    currentSettings,
    evidenceBubbleLabel,
    showEmptyState,
    chatTitle,
    chatSubtitle,
    popoverTitle,
    popoverDesc,
    scopeDescription,
    contextDocuments,
    activeSummary,
    startNewChat,
    selectSession,
    toggleMenu,
    closeTransientUi,
    togglePopover,
    closePopover,
    updateScope,
    toggleSetting,
    selectContextPaper,
    clearContextPaper,
    clearContext,
    quoteCurrentSummary,
    refreshSummary,
    clearSummary,
    runSeedPrompt,
    submitQuestion,
    abortQuestion,
    renameSession,
    renameActiveSession,
    deleteSession,
    deleteActiveSession,
    archiveSession,
    copyActiveSessionLink,
    exportActiveSession,
    shouldShowEvidence,
    buildHistoryMeta,
    bubbleScopeLabel,
    splitParagraphs,
    formatRelativeTime,
    evidenceKey,
    goLibrary,
  }
}
