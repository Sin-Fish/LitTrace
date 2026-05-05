<template>
  <div class="workbench-page" @click="closeTransientUi">
    <section class="workbench-shell" :class="{ 'history-collapsed': historyCollapsed }">
      <aside class="history-panel">
        <button
          class="history-edge-toggle"
          type="button"
          :title="historyCollapsed ? '展开会话管理' : '收起会话管理'"
          @click.stop="historyCollapsed = !historyCollapsed"
        >
          {{ historyCollapsed ? '›' : '‹' }}
        </button>

        <div class="history-main">
          <div class="panel-head">
            <div class="panel-title">
              <div>
                <h2>会话管理</h2>
                <p class="desc">历史按问题组织，标题最多两行。</p>
              </div>
            </div>
            <button class="btn new-chat-btn" type="button" @click.stop="startNewChat">＋ 新建对话</button>
          </div>

          <div class="history-scroll">
            <TransitionGroup v-if="groupedSessions.today.length > 0" name="history-stack" tag="div" class="history-group-list">
              <div key="today-title" class="group-title">今天</div>
              <button
                v-for="session in groupedSessions.today"
                :key="session.id"
                class="history-item item-button"
                :class="{ active: session.id === activeSessionId }"
                type="button"
                @click.stop="selectSession(session.id)"
              >
                <div class="row-top">
                  <div class="history-title title-2line">{{ session.title }}</div>
                  <div class="menu-wrap">
                    <button class="icon-btn menu-trigger" type="button" @click.stop="toggleMenu(`history-${session.id}`)">
                      ···
                    </button>
                    <div class="menu" :class="{ show: openMenuKey === `history-${session.id}` }" @click.stop>
                      <button type="button" @click="renameSession(session.id)">重命名会话</button>
                      <button type="button" @click="archiveSession(session.id)">归档</button>
                      <button class="danger" type="button" @click="deleteSession(session.id)">删除当前会话</button>
                    </div>
                  </div>
                </div>
                <div class="history-meta">{{ buildHistoryMeta(session) }}</div>
              </button>
            </TransitionGroup>

            <TransitionGroup v-if="groupedSessions.recent.length > 0" name="history-stack" tag="div" class="history-group-list">
              <div key="recent-title" class="group-title">最近</div>
              <button
                v-for="session in groupedSessions.recent"
                :key="session.id"
                class="history-item item-button"
                :class="{ active: session.id === activeSessionId }"
                type="button"
                @click.stop="selectSession(session.id)"
              >
                <div class="row-top">
                  <div class="history-title title-2line">{{ session.title }}</div>
                  <div class="menu-wrap">
                    <button class="icon-btn menu-trigger" type="button" @click.stop="toggleMenu(`history-${session.id}`)">
                      ···
                    </button>
                    <div class="menu" :class="{ show: openMenuKey === `history-${session.id}` }" @click.stop>
                      <button type="button" @click="renameSession(session.id)">重命名会话</button>
                      <button type="button" @click="archiveSession(session.id)">归档</button>
                      <button class="danger" type="button" @click="deleteSession(session.id)">删除当前会话</button>
                    </div>
                  </div>
                </div>
                <div class="history-meta">{{ buildHistoryMeta(session) }}</div>
              </button>
            </TransitionGroup>

            <div v-if="visibleSessions.length === 0" class="history-empty">
              <p>还没有会话，先用一个问题开始。</p>
            </div>
          </div>
        </div>
      </aside>

      <section class="chat-area">
        <div class="chat-header">
          <div class="chat-title-row">
            <Transition name="title-switch" mode="out-in">
              <div :key="activeSessionId || 'draft'" class="chat-title-wrap">
                <h1 class="chat-title title-2line">{{ chatTitle }}</h1>
                <p class="desc">{{ chatSubtitle }}</p>
              </div>
            </Transition>

            <div class="chat-title-controls">
              <div class="menu-wrap">
                <button class="icon-btn menu-trigger" type="button" @click.stop="toggleMenu('active-session')">···</button>
                <div class="menu" :class="{ show: openMenuKey === 'active-session' }" @click.stop>
                  <button type="button" @click="renameActiveSession" :disabled="!activeSession">重命名当前会话</button>
                  <button type="button" @click="copyActiveSessionLink" :disabled="!activeSession">复制会话链接</button>
                  <button type="button" @click="exportActiveSession" :disabled="!activeSession">导出会话</button>
                  <button class="danger" type="button" @click="deleteActiveSession" :disabled="!activeSession">删除当前会话</button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div ref="chatScrollRef" class="chat-scroll">
          <div class="chat-inner">
            <Transition name="chat-stage" mode="out-in">
            <section v-if="showEmptyState" key="empty" class="empty-state active">
              <div class="empty-card">
                <div>
                  <h2>资料库问答</h2>
                  <p class="desc">新建对话时从这里开始，选择一个问题后进入对话流。</p>
                </div>
                <div class="prompt-grid">
                  <button
                    v-for="prompt in promptSeeds"
                    :key="prompt"
                    class="prompt-chip"
                    type="button"
                    @click.stop="runSeedPrompt(prompt)"
                  >
                    {{ prompt }}
                  </button>
                </div>
              </div>
            </section>

            <section v-else key="conversation" class="conversation">
              <TransitionGroup name="message-stack" tag="div" class="conversation-list">
              <div
                v-for="message in activeMessages"
                :key="message.id"
                class="message-row"
                :class="message.role === 'assistant' ? 'ai-row' : 'user-row'"
              >
                <div class="message-cluster">
                  <div v-if="message.role === 'assistant'" class="avatar ai">AI</div>

                  <div class="message-bubble" :class="{ user: message.role === 'user', pending: message.pending }">
                    <div v-if="message.role === 'assistant'" class="bubble-head">
                      {{ message.pending ? 'LitTrace · 正在检索' : `LitTrace · ${bubbleScopeLabel(message.scope)}` }}
                    </div>
                    <p v-for="line in splitParagraphs(message.content)" :key="line">{{ line }}</p>

                    <div
                      v-if="message.role === 'assistant' && !message.pending && shouldShowEvidence(message) && message.evidences?.length"
                      class="evidence-box"
                    >
                      <div v-for="evidence in message.evidences" :key="evidenceKey(evidence)" class="evidence-item">
                        <div v-if="activeSession?.showSources" class="evidence-meta">
                          {{ evidence.paperTitle }}
                          <span v-if="evidence.sectionTitle"> · {{ evidence.sectionTitle }}</span>
                          <span v-if="activeSession?.showPageNumbers && evidence.pageNo"> · 第 {{ evidence.pageNo }} 页</span>
                        </div>
                        <div>{{ evidence.excerpt }}</div>
                      </div>
                    </div>

                    <div class="bubble-foot">{{ formatRelativeTime(message.createdAt) }}</div>
                  </div>

                  <div v-if="message.role === 'user'" class="avatar user">你</div>
                </div>
              </div>
              </TransitionGroup>
            </section>
            </Transition>
          </div>
        </div>

        <div class="bottom-dock">
          <div class="bottom-inner">
            <div ref="bubbleDockRef" class="bubble-dock">
            <Transition name="popover-panel" mode="out-in">
            <div v-if="activePopover" :key="activePopover" ref="contextPopoverRef" class="context-popover" :style="popoverInlineStyle" @click.stop>
              <div class="popover-head">
                <div>
                  <h3>{{ popoverTitle }}</h3>
                  <p class="desc">{{ popoverDesc }}</p>
                </div>
                <button class="icon-btn" type="button" @click="closePopover">×</button>
              </div>

              <div class="popover-body">
                <template v-if="activePopover === 'range'">
                  <div class="seg-row">
                    <button
                      v-for="option in scopeOptions"
                      :key="option.value"
                      class="seg"
                      :class="{ active: currentScope === option.value }"
                      type="button"
                      @click="updateScope(option.value)"
                    >
                      {{ option.label }}
                    </button>
                  </div>
                  <div class="summary-box">{{ scopeDescription }}</div>
                </template>

                <template v-else-if="activePopover === 'evidence'">
                  <div class="setting-list">
                    <button class="setting-item" type="button" @click="toggleSetting('showEvidence')">
                      <div>
                        <strong>返回证据片段</strong>
                        <p>在回答中附上命中的摘要块或正文片段。</p>
                      </div>
                      <span class="switch" :class="{ on: currentSettings.showEvidence }"></span>
                    </button>
                    <button class="setting-item" type="button" @click="toggleSetting('showSources')">
                      <div>
                        <strong>显示来源论文</strong>
                        <p>返回命中的论文标题与章节信息，方便回到详情页核对。</p>
                      </div>
                      <span class="switch" :class="{ on: currentSettings.showSources }"></span>
                    </button>
                    <button class="setting-item" type="button" @click="toggleSetting('showPageNumbers')">
                      <div>
                        <strong>显示页码</strong>
                        <p>如果原文可定位，优先返回页码和片段位置。</p>
                      </div>
                      <span class="switch" :class="{ on: currentSettings.showPageNumbers }"></span>
                    </button>
                  </div>
                </template>

                <template v-else-if="activePopover === 'docs'">
                  <div class="doc-list">
                    <button
                      v-for="paper in contextDocuments"
                      :key="paper.id"
                      class="doc-item doc-item-button"
                      :class="{ active: currentPaperId === paper.id }"
                      type="button"
                      @click="selectContextPaper(paper.id)"
                    >
                      <div class="doc-title title-2line">{{ paper.title }}</div>
                      <div class="doc-meta">
                        {{ paper.authors || '作者待补充' }}
                        <span v-if="paper.publicationYear"> · {{ paper.publicationYear }}</span>
                      </div>
                    </button>
                  </div>
                  <div class="seg-row">
                    <button class="btn secondary" type="button" @click="goLibrary">浏览资料库</button>
                    <button class="btn secondary" type="button" @click="clearContextPaper">清空命中</button>
                  </div>
                </template>

                <template v-else-if="activePopover === 'summary'">
                  <div class="summary-box">{{ activeSummary || '当前会话还没有摘要。' }}</div>
                  <div class="seg-row">
                    <button class="btn secondary" type="button" @click="refreshSummary">刷新摘要</button>
                    <button class="btn secondary" type="button" @click="clearSummary">清空摘要</button>
                  </div>
                </template>
              </div>
            </div>
            </Transition>

            <div class="bubble-row">
              <button class="context-bubble" :class="{ active: activePopover === 'range' }" data-popover-key="range" type="button" @click.stop="togglePopover('range')">
                范围 <span class="sub">{{ currentScopeLabel }}</span>
              </button>
              <button class="context-bubble" :class="{ active: activePopover === 'evidence' }" data-popover-key="evidence" type="button" @click.stop="togglePopover('evidence')">
                证据 <span class="sub">{{ evidenceBubbleLabel }}</span>
              </button>
              <button class="context-bubble" :class="{ active: activePopover === 'docs' }" data-popover-key="docs" type="button" @click.stop="togglePopover('docs')">
                命中资料 <span class="sub">{{ contextDocuments.length }} 篇</span>
              </button>
              <button class="context-bubble" :class="{ active: activePopover === 'summary' }" data-popover-key="summary" type="button" @click.stop="togglePopover('summary')">
                会话摘要 <span class="sub">{{ activeSummary ? '已生成' : '待生成' }}</span>
              </button>
            </div>

            </div>

            <div class="composer" @click.stop>
              <textarea
                v-model="composerText"
                placeholder="继续追问：例如“如果只保留 3 篇基础论文，你会怎么选？为什么？”"
              ></textarea>
              <div class="composer-bottom">
                <div class="composer-actions">
                  <button class="text-btn" type="button" @click="togglePopover('docs')">＋ 添加资料</button>
                  <button class="text-btn" type="button" @click="quoteCurrentSummary">引用当前会话</button>
                  <button class="text-btn" type="button" @click="clearContext">清空上下文</button>
                </div>
                <div class="composer-actions">
                  <button class="btn secondary" type="button" :disabled="!loadingAsk" @click="abortQuestion">停止生成</button>
                  <button class="btn" type="button" :disabled="loadingAsk" @click="submitQuestion()">
                    {{ loadingAsk ? '发送中...' : '发送问题' }}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import { listPapers } from '@/modules/papers/api/papers'
import { apiPost } from '@/api/client'

const STORAGE_KEY = 'littrace-workbench-sessions-v3'

const route = useRoute()
const router = useRouter()

const historyCollapsed = ref(false)
const openMenuKey = ref('')
const activePopover = ref('')
const loadingAsk = ref(false)
const composerText = ref('')
const bubbleDockRef = ref(null)
const chatScrollRef = ref(null)
const contextPopoverRef = ref(null)
const popoverInlineStyle = ref({})
const papers = ref([])
const sessions = ref(loadSessions())
const activeSessionId = ref(resolveInitialSessionId())
const draftScope = ref(route.query.paperId ? 'CURRENT_PAPER' : 'ENTIRE_LIBRARY')
const draftPaperId = ref(route.query.paperId ? Number(route.query.paperId) : null)
let currentAbortController = null

const promptSeeds = [
  '资料库里哪些论文更适合作为 RAG 与引用图谱结合的系统基础？',
  '如果要补一篇综述，当前资料库最缺哪个方向？',
  '从已有资料中，哪些论文最适合支持引用图谱设计？',
  '对比 DKT、AKT、KTP 的核心建模思路和适用场景。',
]

const scopeOptions = [
  { value: 'CURRENT_PAPER', label: '当前论文' },
  { value: 'RELATED_PAPERS', label: '关联资料' },
  { value: 'ENTIRE_LIBRARY', label: '全库问答' },
]

const activeSession = computed(() => visibleSessions.value.find((session) => session.id === activeSessionId.value) || null)
const activeMessages = computed(() => activeSession.value?.messages || [])
const visibleSessions = computed(() =>
  [...sessions.value]
    .filter((session) => !session.archived)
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

const currentScopeLabel = computed(() => scopeLabel(currentScope.value))
const currentSettings = computed(() => ({
  showEvidence: activeSession.value?.showEvidence ?? true,
  showSources: activeSession.value?.showSources ?? true,
  showPageNumbers: activeSession.value?.showPageNumbers ?? true,
}))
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
      return '控制这一轮提问在什么范围内检索。'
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
    return '当前回答只围绕一篇资料展开，适合读单篇论文、解释方法、追问摘要与证据。'
  }
  if (currentScope.value === 'RELATED_PAPERS') {
    return '当前回答会围绕焦点资料及其关联资料检索，适合比较方法、追溯引用关系和展开相邻论文。'
  }
  return '当前回答会在整个资料库范围内检索，适合做综述、比较、补方向和找系统基础文献。'
})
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
const activeSummary = computed(() => activeSession.value?.summary || '')

watch(
  () => route.query.paperId,
  (paperId) => {
    if (!paperId || activeSession.value) {
      return
    }
    const normalizedPaperId = Number(paperId)
    if (Number.isFinite(normalizedPaperId)) {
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
    persistSessions()
  },
  { deep: true },
)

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
  ensureDraftPaperSelection()
  if (!activeSessionId.value && visibleSessions.value.length > 0) {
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

function persistSessions() {
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(sessions.value))
}

function resolveInitialSessionId() {
  if (typeof route.query.sessionId === 'string') {
    return route.query.sessionId
  }
  return sessions.value.find((session) => !session.archived)?.id || null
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

function updateScope(scope) {
  currentScope.value = scope
  if (scope !== 'ENTIRE_LIBRARY') {
    ensureDraftPaperSelection()
    if (!currentPaperId.value) {
      ElMessage.warning('请先上传可用资料后再切换到单篇或关联问答。')
      currentScope.value = 'ENTIRE_LIBRARY'
      return
    }
  } else {
    currentPaperId.value = null
  }
  syncRoute()
}

function toggleSetting(key) {
  if (!activeSession.value) {
    ElMessage.info('发送第一条问题后再保存证据设置。')
    return
  }
  activeSession.value[key] = !activeSession.value[key]
  touchSession(activeSession.value)
}

function selectContextPaper(paperId) {
  currentPaperId.value = paperId
  if (currentScope.value === 'ENTIRE_LIBRARY') {
    currentScope.value = 'CURRENT_PAPER'
  }
  syncRoute()
}

function clearContextPaper() {
  currentPaperId.value = null
  currentScope.value = 'ENTIRE_LIBRARY'
  syncRoute()
}

function clearContext() {
  currentScope.value = route.query.paperId ? 'CURRENT_PAPER' : 'ENTIRE_LIBRARY'
  currentPaperId.value = route.query.paperId ? Number(route.query.paperId) : null
  if (activeSession.value) {
    activeSession.value.showEvidence = true
    activeSession.value.showSources = true
    activeSession.value.showPageNumbers = true
    touchSession(activeSession.value)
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

function refreshSummary() {
  if (!activeSession.value) {
    return
  }
  activeSession.value.summary = buildSummary(activeSession.value)
  touchSession(activeSession.value)
}

function clearSummary() {
  if (!activeSession.value) {
    return
  }
  activeSession.value.summary = ''
  touchSession(activeSession.value)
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

  const now = new Date().toISOString()
  session.messages.push({
    id: generateId(),
    role: 'user',
    content: question,
    createdAt: now,
  })

  const pendingMessage = {
    id: generateId(),
    role: 'assistant',
    content: '正在检索资料库并整理答案...',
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
    const response = await apiPost(
      '/qa',
      {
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

function archiveSession(sessionId) {
  const session = sessions.value.find((item) => item.id === sessionId)
  if (!session) {
    return
  }
  session.archived = true
  touchSession(session)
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

function touchSession(session) {
  session.updatedAt = new Date().toISOString()
  sessions.value = [...sessions.value]
  syncRoute()
}

function shouldShowEvidence(message) {
  return (activeSession.value?.showEvidence ?? true) && message.evidences?.length > 0
}

function buildHistoryMeta(session) {
  return `${scopeLabel(session.scope)} · ${session.messages.length} 条消息 · ${formatRelativeTime(session.updatedAt)}`
}

function bubbleScopeLabel(scope) {
  return scopeLabel(scope || currentScope.value)
}

function scopeLabel(scope) {
  if (scope === 'CURRENT_PAPER') {
    return '当前论文'
  }
  if (scope === 'RELATED_PAPERS') {
    return '关联资料'
  }
  return '全库问答'
}

function buildTitle(question) {
  return question.length > 34 ? `${question.slice(0, 34)}...` : question
}

function splitParagraphs(text) {
  return String(text || '')
    .split(/\n+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

function buildSummary(session) {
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

function formatRelativeTime(value) {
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

function isToday(value) {
  const date = new Date(value)
  const now = new Date()
  return date.toDateString() === now.toDateString()
}

function evidenceKey(evidence) {
  return `${evidence.paperId}-${evidence.sectionTitle || ''}-${evidence.pageNo || ''}-${evidence.score}`
}

function generateId() {
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`
}

function sanitizeFileName(value) {
  return value.replace(/[<>:"/\\|?*\u0000-\u001f]/g, '_')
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

function goLibrary() {
  router.push({ name: 'library' })
}
</script>

<style scoped>
.workbench-page {
  height: calc(100vh - 58px);
  margin: -22px;
  background: var(--bg);
}

.workbench-shell {
  height: 100%;
  min-height: 0;
  display: grid;
  grid-template-columns: 286px minmax(0, 1fr);
  overflow: hidden;
  transition: grid-template-columns 240ms cubic-bezier(0.22, 1, 0.36, 1);
}

.workbench-shell.history-collapsed {
  grid-template-columns: 0 minmax(0, 1fr);
}

.history-panel {
  min-width: 0;
  min-height: 0;
  border-right: 1px solid var(--line);
  background: #fbfaf7;
  position: relative;
  overflow: visible;
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  z-index: 5;
  transition: border-color 180ms ease, background-color 180ms ease;
}

.history-main {
  min-width: 0;
  min-height: 0;
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  overflow: hidden;
  opacity: 1;
  transform: translateX(0);
  transition: opacity 180ms ease, transform 220ms ease;
}

.workbench-shell.history-collapsed .history-panel {
  border-right: 0;
  background: transparent;
}

.workbench-shell.history-collapsed .history-main {
  opacity: 0;
  transform: translateX(-14px);
  pointer-events: none;
  visibility: hidden;
}

.history-edge-toggle {
  position: absolute;
  top: 50%;
  right: -18px;
  transform: translateY(-50%);
  width: 18px;
  height: 72px;
  border: 1px solid var(--line);
  border-left: 0;
  border-radius: 0 10px 10px 0;
  background: #fff;
  color: #8a8f98;
  display: grid;
  place-items: center;
  z-index: 10;
  font-size: 13px;
  font-weight: 700;
  line-height: 1;
}

.history-edge-toggle:hover {
  background: #f7f6f3;
  color: var(--text);
  border-color: var(--line-strong);
}

.panel-head {
  padding: 13px 14px;
  border-bottom: 1px solid var(--line);
  background: rgba(251, 250, 247, 0.96);
}

.panel-title {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: flex-start;
}

.panel-title h2,
.popover-head h3,
.empty-card h2 {
  margin: 0 0 4px;
}

.desc {
  margin: 0;
  color: var(--muted);
  line-height: 1.55;
  font-size: 12px;
}

.btn {
  border: 1px solid transparent;
  background: var(--primary);
  color: #fff;
  min-height: 34px;
  padding: 0 12px;
  border-radius: 9px;
  font-weight: 650;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  white-space: nowrap;
}

.btn:hover {
  background: #183e61;
}

.btn.secondary {
  background: #fff;
  color: var(--text-soft);
  border-color: var(--line);
}

.btn.secondary:hover {
  background: #f3f2ef;
}

.new-chat-btn {
  width: 100%;
  justify-content: center;
  margin-top: 10px;
}

.history-scroll {
  min-height: 0;
  overflow: auto;
  padding: 12px;
  display: grid;
  gap: 12px;
  align-content: start;
}

.history-group-list {
  display: grid;
  gap: 12px;
  align-content: start;
}

.group-title {
  color: var(--muted-2);
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  padding: 0 4px;
  margin-bottom: -2px;
}

.history-item {
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 12px;
  padding: 10px;
  display: grid;
  gap: 7px;
  min-width: 0;
  transition:
    transform 180ms ease,
    box-shadow 180ms ease,
    background-color 180ms ease,
    border-color 180ms ease;
}

.history-item:hover {
  background: #faf9f6;
  transform: translateY(-1px);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.06);
}

.history-item.active {
  background: #eef4f9;
  border-color: #d8e5ef;
  box-shadow: 0 12px 28px rgba(31, 78, 121, 0.08);
}

.item-button {
  width: 100%;
  text-align: left;
  border: 0;
}

.row-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  min-width: 0;
}

.title-2line {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
  line-height: 1.42;
  max-height: calc(1.42em * 2);
}

.history-title,
.chat-title,
.doc-title {
  color: var(--text);
}

.history-title {
  font-size: 13px;
  font-weight: 650;
  flex: 1;
  min-width: 0;
}

.history-meta,
.doc-meta,
.evidence-meta {
  color: var(--muted);
  font-size: 12px;
  line-height: 1.45;
}

.history-empty {
  padding: 14px;
  border: 1px dashed var(--line-strong);
  border-radius: 12px;
  background: #fff;
  color: var(--muted);
  font-size: 12px;
}

.icon-btn {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--muted);
  display: grid;
  place-items: center;
  flex: 0 0 auto;
}

.icon-btn:hover {
  background: #f0efeb;
  border-color: var(--line);
  color: var(--text);
}

.menu-wrap {
  position: relative;
}

.menu {
  position: absolute;
  right: 0;
  top: calc(100% + 6px);
  width: 170px;
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
  display: none;
  padding: 6px;
  z-index: 20;
}

.menu.show {
  display: block;
}

.menu button {
  width: 100%;
  min-height: 34px;
  border: 0;
  background: transparent;
  text-align: left;
  padding: 0 10px;
  border-radius: 8px;
  color: var(--text-soft);
}

.menu button:hover:not(:disabled) {
  background: #f3f2ef;
}

.menu button.danger {
  color: var(--red);
}

.menu button:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.chat-area {
  min-width: 0;
  min-height: 0;
  display: grid;
  grid-template-rows: auto minmax(0, 1fr) auto;
  overflow: hidden;
  background: var(--bg);
}

.chat-header {
  padding: 12px 20px 10px;
  border-bottom: 1px solid var(--line);
  background: rgba(246, 245, 242, 0.94);
}

.chat-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.chat-title-wrap {
  min-width: 0;
  display: grid;
  gap: 3px;
}

.chat-title {
  margin: 0;
  font-size: 18px;
  font-weight: 760;
  letter-spacing: -0.02em;
  max-width: 860px;
}

.chat-title-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chat-scroll {
  min-height: 0;
  overflow: auto;
  padding: 20px 20px 18px;
}

.chat-inner {
  width: min(100%, 980px);
  margin: 0 auto;
  display: grid;
  gap: 18px;
  align-content: start;
}

.conversation-list {
  display: grid;
  gap: 18px;
}

.empty-state {
  display: none;
}

.empty-state.active {
  display: block;
}

.empty-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 18px;
  display: grid;
  gap: 14px;
}

.empty-card h2 {
  font-size: 18px;
  font-weight: 760;
}

.prompt-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.prompt-chip {
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 12px;
  padding: 11px;
  text-align: left;
  color: var(--text-soft);
  line-height: 1.55;
  min-height: 58px;
}

.prompt-chip:hover {
  background: #faf9f6;
  border-color: var(--line-strong);
}

.conversation {
  display: grid;
  gap: 18px;
}

.conversation.hidden {
  display: none;
}

.message-row {
  width: 100%;
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.ai-row {
  justify-content: flex-start;
}

.user-row {
  justify-content: flex-end;
}

.message-cluster {
  max-width: min(78%, 740px);
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.user-row .message-cluster {
  margin-left: auto;
}

.avatar {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 800;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--text);
  flex: 0 0 auto;
}

.avatar.ai {
  background: var(--primary-soft);
  color: var(--primary);
  border-color: #d8e5ef;
}

.avatar.user {
  background: #f4f1eb;
  color: #5f5445;
}

.message-bubble {
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 16px;
  padding: 14px 14px 10px;
  line-height: 1.68;
  color: var(--text-soft);
  min-width: 220px;
  transition:
    transform 180ms ease,
    border-color 180ms ease,
    box-shadow 180ms ease,
    background-color 180ms ease;
}

.message-bubble.user {
  background: #f4f1eb;
}

.message-bubble.pending {
  border-color: #d8e5ef;
  box-shadow: 0 0 0 1px rgba(31, 78, 121, 0.04), 0 12px 26px rgba(31, 78, 121, 0.06);
  animation: pending-glow 1.8s ease-in-out infinite;
}

.message-bubble p {
  margin: 0 0 8px;
}

.message-bubble p:last-child {
  margin-bottom: 0;
}

.bubble-head {
  font-size: 12px;
  font-weight: 700;
  color: #667085;
  margin-bottom: 8px;
}

.bubble-foot {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
  color: var(--muted);
  font-size: 12px;
  line-height: 1;
}

.evidence-box {
  margin-top: 10px;
  display: grid;
  gap: 7px;
}

.evidence-item {
  border-left: 3px solid #cbd5df;
  background: #fbfaf8;
  padding: 8px 10px;
  color: var(--muted);
  line-height: 1.5;
  font-size: 12px;
}

.evidence-meta {
  margin-bottom: 4px;
}

.bottom-dock {
  padding: 10px 20px 14px;
  border-top: 1px solid rgba(229, 226, 218, 0.72);
  background: var(--bg);
  display: grid;
  gap: 10px;
}

.bottom-inner {
  width: min(100%, 980px);
  margin: 0 auto;
  display: grid;
  gap: 10px;
  position: relative;
  overflow: visible;
}

.bubble-dock {
  position: relative;
  display: grid;
  gap: 10px;
  overflow: visible;
}

.context-popover {
  position: absolute;
  left: 0;
  bottom: calc(100% + 12px);
  width: min(720px, calc(100vw - 88px));
  max-width: 720px;
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 14px;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.06);
  overflow: hidden;
  z-index: 12;
  transform-origin: var(--popover-arrow-left, 32px) bottom;
}

.context-popover::before {
  content: '';
  position: absolute;
  left: var(--popover-arrow-left, 32px);
  bottom: -8px;
  width: 14px;
  height: 14px;
  background: #fff;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  transform: translateX(-50%) rotate(45deg);
}

.popover-head {
  padding: 12px 14px;
  border-bottom: 1px solid var(--line);
  background: #fbfaf8;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.popover-body {
  padding: 14px;
  display: grid;
  gap: 12px;
}

.bubble-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  position: relative;
  z-index: 2;
}

.context-bubble {
  min-height: 30px;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--text-soft);
  border-radius: 999px;
  padding: 0 10px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  font-weight: 640;
}

.context-bubble:hover {
  background: #f4f2ee;
  border-color: var(--line-strong);
}

.context-bubble.active {
  background: #eef4f9;
  color: var(--primary);
  border-color: #d8e5ef;
}

.context-bubble .sub {
  color: var(--muted);
  font-weight: 600;
}

.seg-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.seg {
  min-height: 32px;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--text-soft);
  border-radius: 999px;
  padding: 0 12px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 640;
}

.seg.active {
  background: #e9e6df;
  color: var(--text);
  border-color: var(--line-strong);
}

.setting-list {
  display: grid;
  gap: 10px;
}

.setting-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
  text-align: left;
}

.setting-item strong {
  display: block;
  margin-bottom: 3px;
  font-size: 13px;
}

.setting-item p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.switch {
  width: 38px;
  height: 22px;
  border-radius: 999px;
  background: #d8d5cc;
  position: relative;
  flex: 0 0 auto;
  margin-top: 2px;
}

.switch::after {
  content: '';
  position: absolute;
  top: 3px;
  left: 3px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: #fff;
  transition: left 140ms ease, background 140ms ease;
}

.switch.on {
  background: #d8e5ef;
}

.switch.on::after {
  left: 19px;
  background: #1f4e79;
}

.doc-list {
  display: grid;
  gap: 8px;
}

.doc-item {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px;
  background: #fff;
  display: grid;
  gap: 4px;
}

.doc-item-button {
  width: 100%;
  text-align: left;
}

.doc-item-button.active {
  background: #eef4f9;
  border-color: #d8e5ef;
}

.doc-title {
  font-size: 13px;
  font-weight: 650;
  line-height: 1.42;
}

.summary-box {
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 12px;
  background: #fbfaf8;
  color: var(--text-soft);
  line-height: 1.6;
  font-size: 13px;
}

.composer {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 10px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
}

.composer textarea {
  width: 100%;
  height: 68px;
  max-height: 108px;
  border: 0;
  resize: none;
  outline: none;
  color: var(--text);
  line-height: 1.6;
  padding: 2px 2px 8px;
  background: transparent;
  font-family: inherit;
  font-size: 14px;
}

.composer-bottom {
  border-top: 1px solid var(--line);
  padding-top: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.composer-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.text-btn {
  border: 0;
  background: transparent;
  color: var(--muted);
  padding: 0;
  font-size: 12px;
  font-weight: 620;
}

.text-btn:hover {
  color: var(--text);
}

.history-stack-enter-active,
.history-stack-leave-active,
.message-stack-enter-active,
.message-stack-leave-active,
.title-switch-enter-active,
.title-switch-leave-active,
.chat-stage-enter-active,
.chat-stage-leave-active,
.popover-panel-enter-active,
.popover-panel-leave-active {
  transition: all 220ms cubic-bezier(0.22, 1, 0.36, 1);
}

.history-stack-enter-from,
.history-stack-leave-to {
  opacity: 0;
  transform: translateY(10px);
}

.message-stack-enter-from,
.message-stack-leave-to {
  opacity: 0;
  transform: translateY(14px);
}

.message-stack-move,
.history-stack-move {
  transition: transform 220ms cubic-bezier(0.22, 1, 0.36, 1);
}

.title-switch-enter-from,
.title-switch-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

.chat-stage-enter-from,
.chat-stage-leave-to {
  opacity: 0;
  transform: translateY(12px);
}

.popover-panel-enter-from,
.popover-panel-leave-to {
  opacity: 0;
  transform: translateY(12px) scale(0.985);
}

@keyframes pending-glow {
  0%,
  100% {
    box-shadow: 0 0 0 1px rgba(31, 78, 121, 0.04), 0 12px 26px rgba(31, 78, 121, 0.06);
  }

  50% {
    box-shadow: 0 0 0 1px rgba(31, 78, 121, 0.08), 0 16px 32px rgba(31, 78, 121, 0.1);
  }
}

@media (max-width: 1200px) {
  .workbench-shell {
    grid-template-columns: 260px minmax(0, 1fr);
  }
}

@media (max-width: 960px) {
  .workbench-page {
    margin: -14px;
    height: calc(100vh - 58px);
  }

  .workbench-shell,
  .workbench-shell.history-collapsed {
    grid-template-columns: 1fr;
  }

  .history-panel {
    display: none;
  }

  .prompt-grid {
    grid-template-columns: 1fr;
  }

  .message-cluster {
    max-width: 100%;
  }

  .context-popover {
    max-width: 100%;
  }
}

@media (max-width: 720px) {
  .chat-header,
  .chat-scroll,
  .bottom-dock {
    padding-left: 14px;
    padding-right: 14px;
  }

  .chat-title-row,
  .composer-bottom {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
