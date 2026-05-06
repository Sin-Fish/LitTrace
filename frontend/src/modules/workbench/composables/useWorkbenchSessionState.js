import { computed, ref, watch } from 'vue'

import { STORAGE_KEY } from '@/modules/workbench/constants.js'
import { buildTitle, generateId, isToday, scopeLabel } from '@/modules/workbench/utils/workbenchText.js'

export function useWorkbenchSessionState({ route, router, papers }) {
  const sessions = ref(loadSessions())
  const activeSessionId = ref(resolveInitialSessionId(sessions.value, route.query.sessionId))
  const draftScope = ref(route.query.paperId ? 'CURRENT_PAPER' : 'ENTIRE_LIBRARY')
  const draftPaperId = ref(normalizePaperId(route.query.paperId))

  const activeSession = computed(() => visibleSessions.value.find((session) => session.id === activeSessionId.value) || null)
  const activeMessages = computed(() => activeSession.value?.messages || [])

  const visibleSessions = computed(() =>
    [...sessions.value]
      .filter((session) => !session.archived)
      .filter((session) => hasSessionContent(session))
      .sort((left, right) => new Date(right.updatedAt).getTime() - new Date(left.updatedAt).getTime()),
  )

  const groupedSessions = computed(() => {
    const today = []
    const recent = []

    visibleSessions.value.forEach((session) => {
      if (isToday(session.updatedAt)) {
        today.push(session)
      } else {
        recent.push(session)
      }
    })

    return { today, recent }
  })

  const availablePapers = computed(() => {
    const sorted = [...papers.value].sort((left, right) => new Date(right.createdAt).getTime() - new Date(left.createdAt).getTime())
    const ready = sorted.filter((paper) => paper.parseStatus === 'READY')
    return ready.length > 0 ? ready : sorted
  })

  const currentScope = computed({
    get() {
      return activeSession.value?.scope || draftScope.value
    },
    set(value) {
      if (activeSession.value) {
        activeSession.value.scope = value
        touchSession(activeSession.value)
      } else {
        draftScope.value = value
      }
    },
  })

  const currentPaperId = computed({
    get() {
      return activeSession.value?.paperId ?? draftPaperId.value
    },
    set(value) {
      if (activeSession.value) {
        activeSession.value.paperId = value
        touchSession(activeSession.value)
      } else {
        draftPaperId.value = value
      }
    },
  })

  const currentSettings = computed(() => ({
    showEvidence: activeSession.value?.showEvidence ?? true,
    showSources: activeSession.value?.showSources ?? true,
    showPageNumbers: activeSession.value?.showPageNumbers ?? true,
  }))

  const currentScopeLabel = computed(() => scopeLabel(currentScope.value))
  const activeSummary = computed(() => activeSession.value?.summary || '')

  const contextDocuments = computed(() => {
    const byId = new Map()

    if (currentPaperId.value) {
      const currentPaper = papers.value.find((paper) => paper.id === currentPaperId.value)
      if (currentPaper) {
        byId.set(currentPaper.id, currentPaper)
      }
    }

    const latestAssistant = [...activeMessages.value].reverse().find((message) => message.role === 'assistant' && message.evidences?.length)
    latestAssistant?.evidences?.forEach((evidence) => {
      const match = papers.value.find((paper) => paper.id === evidence.paperId)
      if (match) {
        byId.set(match.id, match)
      } else {
        byId.set(evidence.paperId, {
          id: evidence.paperId,
          title: evidence.paperTitle,
          authors: '',
          publicationYear: '',
          parseStatus: 'READY',
        })
      }
    })

    availablePapers.value.slice(0, 6).forEach((paper) => {
      if (byId.size < 6) {
        byId.set(paper.id, paper)
      }
    })

    return [...byId.values()].slice(0, 6)
  })

  watch(
    () => route.query.paperId,
    (paperId) => {
      if (!paperId || activeSession.value) {
        return
      }

      const normalizedPaperId = normalizePaperId(paperId)
      if (normalizedPaperId !== null) {
        draftPaperId.value = normalizedPaperId
        draftScope.value = 'CURRENT_PAPER'
      }
    },
  )

  watch(
    () => route.query.sessionId,
    (sessionId) => {
      if (typeof sessionId !== 'string') {
        return
      }

      const match = visibleSessions.value.find((session) => session.id === sessionId)
      if (match) {
        activeSessionId.value = match.id
      }
    },
  )

  watch(
    sessions,
    () => {
      persistSessions(sessions.value)
    },
    { deep: true },
  )

  function touchSession(session) {
    session.updatedAt = new Date().toISOString()
    sessions.value = [...sessions.value]
    syncRoute()
  }

  function syncRoute() {
    const query = { ...route.query }

    if (activeSessionId.value) {
      query.sessionId = activeSessionId.value
    } else {
      delete query.sessionId
    }

    const paperId = activeSession.value?.paperId ?? currentPaperId.value
    if (paperId) {
      query.paperId = String(paperId)
    } else {
      delete query.paperId
    }

    router.replace({ name: 'workbench', query })
  }

  function ensureDraftPaperSelection() {
    if (currentScope.value === 'ENTIRE_LIBRARY') {
      return
    }

    if (currentPaperId.value) {
      return
    }

    if (availablePapers.value.length > 0) {
      currentPaperId.value = availablePapers.value[0].id
      return
    }

    draftScope.value = 'ENTIRE_LIBRARY'
  }

  function createSession(question) {
    const now = new Date().toISOString()
    const session = {
      id: generateId(),
      title: buildTitle(question),
      scope: currentScope.value,
      paperId: currentScope.value === 'ENTIRE_LIBRARY' ? null : currentPaperId.value,
      createdAt: now,
      updatedAt: now,
      archived: false,
      summary: '',
      showEvidence: true,
      showSources: true,
      showPageNumbers: true,
      messages: [],
    }

    sessions.value = [session, ...sessions.value]
    activeSessionId.value = session.id
    syncRoute()
    return session
  }

  return {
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
  }
}

function loadSessions() {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    if (!raw) {
      return []
    }

    const parsed = JSON.parse(raw)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

function persistSessions(sessions) {
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(sessions))
}

function resolveInitialSessionId(sessions, routeSessionId) {
  if (typeof routeSessionId === 'string') {
    const match = sessions.find(
      (session) => session.id === routeSessionId && !session.archived && hasSessionContent(session),
    )
    if (match) {
      return match.id
    }
  }

  return sessions.find((session) => !session.archived && hasSessionContent(session))?.id || null
}

function normalizePaperId(paperId) {
  const normalized = Number(paperId)
  return Number.isFinite(normalized) ? normalized : null
}

function hasSessionContent(session) {
  return Array.isArray(session?.messages) && session.messages.length > 0
}
