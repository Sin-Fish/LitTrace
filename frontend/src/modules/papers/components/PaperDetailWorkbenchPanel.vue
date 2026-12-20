<template>
  <section class="detail-workbench">
    <section class="chat-area">
      <nav class="chat-tabs">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          class="chat-tab"
          :class="{ active: activeTab === tab.value }"
          @click="emit('select-tab', tab.value)"
        >
          {{ tab.label }}
        </button>
      </nav>

      <div class="messages-shell">
        <div class="conversation">
          <section class="intro">
            <div class="intro-title">
              <strong>和这篇资料对话</strong>
              <div class="intro-actions">
                <span class="status-badge" :class="statusMeta.className">{{ statusMeta.label }}</span>
                <button v-if="canClear" type="button" class="mini-action" @click="resetConversation">
                  清空
                </button>
              </div>
            </div>

            <p>
              你可以像聊天一样追问当前 PDF。系统会优先返回可追溯的回答，并在需要时给出对应原文证据，之后也可以把这段对话继续转接到完整工作台。
            </p>

            <div class="quick-row">
              <button
                v-for="seed in quickPrompts"
                :key="seed"
                type="button"
                class="quick"
                @click="applySeed(seed)"
              >
                {{ seed }}
              </button>
            </div>
          </section>

          <div v-if="conversationMessages.length" class="conversation-thread">
            <article
              v-for="message in conversationMessages"
              :key="message.id"
              class="message"
              :class="message.role"
            >
              <div v-if="message.role === 'assistant'" class="avatar">AI</div>

              <div class="bubble-wrap">
                <div class="bubble-meta">
                  <template v-if="message.role === 'assistant'">
                    <span>LitTrace</span>
                    <span>·</span>
                    <span>{{ assistantMeta(message) }}</span>
                  </template>
                  <template v-else>
                    <span>你</span>
                    <span>·</span>
                    <span>{{ scopeLabel(message.scope || scope) }}</span>
                  </template>
                </div>

                <div class="bubble">
                  <p v-for="paragraph in splitParagraphs(message.content)" :key="paragraph">
                    {{ paragraph }}
                  </p>

                  <details v-if="message.role === 'assistant' && message.evidences?.length" class="sources">
                    <summary>查看本回答引用的 {{ message.evidences.length }} 条原文证据</summary>
                    <div
                      v-for="(evidence, index) in message.evidences"
                      :key="`${message.id}-${index}`"
                      class="source-card"
                    >
                      <div class="source-meta">
                        [{{ index + 1 }}]
                        {{ evidence.sectionTitle || '正文切片' }}
                        <span v-if="evidence.pageNo"> · p.{{ evidence.pageNo }}</span>
                        <span>
                          ·
                          {{ evidence.paperId === paper?.id ? '当前资料' : evidence.paperTitle || '关联资料' }}
                        </span>
                      </div>
                      <div class="source-quote">{{ evidence.excerpt || evidence.quoteText }}</div>
                    </div>
                  </details>
                </div>
              </div>

              <div v-if="message.role === 'user'" class="avatar user-avatar">你</div>
            </article>
          </div>

          <section v-else class="conversation-empty">
            <h3>先从当前资料发起一个问题</h3>
            <p>你可以先询问方法、问题、结论，或与关联资料的差异，形成一轮问答后再加入工作台继续整理。</p>
          </section>
        </div>
      </div>

      <div class="composer-wrap">
        <div class="composer-inner">
          <div class="composer">
            <div class="composer-tools">
              <div class="scope-group">
                <button
                  v-for="option in scopeOptions"
                  :key="option.value"
                  type="button"
                  class="scope-btn"
                  :class="{ active: scope === option.value }"
                  @click="scope = option.value"
                >
                  {{ option.label }}
                </button>
              </div>

              <button
                type="button"
                class="composer-join"
                :disabled="!canTransfer"
                @click="transferToWorkbench"
              >
                加入工作台
              </button>
            </div>

            <textarea
              v-model="question"
              placeholder="继续追问这篇资料，例如：它和相关论文的方法差异是什么？"
            ></textarea>

            <div class="composer-footer">
              <button type="button" class="send" :disabled="loadingAsk" @click="submitQuestion">
                {{ loadingAsk ? '问答中...' : '发送' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <aside class="rightbar">
      <section class="side-card">
        <h3 class="side-title">当前资料</h3>
        <div class="paper-mini-title">{{ paper?.title || '未命名资料' }}</div>
        <div class="paper-mini-meta">
          作者：{{ paper?.authors || '待补充' }}<br>
          年份：{{ paper?.publicationYear || '未知' }}<br>
          来源：{{ paper?.venue || paper?.originalFileName || 'PDF 已解析' }}
        </div>

        <div class="stat-grid">
          <div class="stat">
            <b>{{ paper?.chunkCount ?? 0 }}</b>
            <span>文本块</span>
          </div>
          <div class="stat">
            <b>{{ relationEdgeCount }}</b>
            <span>关系边</span>
          </div>
          <div class="stat">
            <b>{{ paper?.references?.length ?? 0 }}</b>
            <span>参考文献</span>
          </div>
          <div class="stat">
            <b>{{ citationSummary }}</b>
            <span>出 / 入引</span>
          </div>
        </div>
      </section>

      <section class="side-card history-card">
        <div class="side-title-row">
          <h3 class="side-title">最近问答</h3>
          <button type="button" class="side-link" :disabled="loadingHistory" @click="loadRecentSessions">
            {{ loadingHistory ? '刷新中' : '刷新' }}
          </button>
        </div>

        <div v-if="recentSessions.length" class="history-list">
          <button
            v-for="session in recentSessions"
            :key="session.id"
            type="button"
            class="history-item"
            :class="{ active: selectedPersistedSessionId === session.id }"
            @click="openPersistedSession(session.id)"
          >
            <div class="history-q">{{ session.question }}</div>
            <div class="history-meta">{{ scopeLabel(session.scope) }} · {{ historyMeta(session) }}</div>
          </button>
        </div>

        <div v-else class="history-empty">
          当前资料还没有历史问答，发送第一条问题后，这里就会出现。
        </div>
      </section>
    </aside>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

import '@/modules/papers/styles/paper-detail-workbench.css'
import { askQuestion, getQaSession, listQaSessions } from '@/modules/papers/api/papers'
import { getParseStatusMeta } from '@/modules/papers/utils/papers'
import { formatRelativeTime, scopeLabel, splitParagraphs } from '@/modules/workbench/utils/workbenchText.js'

const DETAIL_WORKBENCH_STORAGE_PREFIX = 'littrace-paper-detail-workbench-'

const quickPrompts = [
  '这篇资料的核心方法是什么？',
  '它解决了什么问题？',
  '哪些结论有原文依据？',
  '和相关资料有什么差异？',
]

const scopeOptions = [
  { value: 'CURRENT_PAPER', label: '当前资料' },
  { value: 'RELATED_PAPERS', label: '关联资料' },
  { value: 'ENTIRE_LIBRARY', label: '全库' },
]

const props = defineProps({
  paper: {
    type: Object,
    default: null,
  },
  graph: {
    type: Object,
    default: null,
  },
  tabs: {
    type: Array,
    default: () => [],
  },
  activeTab: {
    type: String,
    default: 'qa',
  },
})

const emit = defineEmits(['transfer', 'select-tab'])

const scope = ref('CURRENT_PAPER')
const question = ref('')
const loadingAsk = ref(false)
const loadingHistory = ref(false)
const selectedPersistedSessionId = ref(null)
const activeBackendSessionId = ref(null)
const recentSessions = ref([])
const conversationMessages = ref([])

const canTransfer = computed(() => conversationMessages.value.length > 0 || question.value.trim().length > 0)
const canClear = computed(() => conversationMessages.value.length > 0 || question.value.trim().length > 0)
const statusMeta = computed(() => getParseStatusMeta(props.paper?.parseStatus))
const relationEdgeCount = computed(() => props.graph?.edges?.length ?? 0)
const citationSummary = computed(
  () => `${props.paper?.outboundCitationCount ?? 0} / ${props.paper?.inboundCitationCount ?? 0}`,
)

watch(
  () => props.paper?.id,
  async () => {
    scope.value = 'CURRENT_PAPER'
    question.value = ''
    selectedPersistedSessionId.value = null
    activeBackendSessionId.value = null
    conversationMessages.value = loadDraft()
    await loadRecentSessions()
  },
  { immediate: true },
)

watch(
  [scope, question, conversationMessages, selectedPersistedSessionId],
  () => {
    persistDraft()
  },
  { deep: true },
)

function applySeed(seed) {
  question.value = seed
}

function historyMeta(session) {
  const messageCount = Number(session.messageCount || 0)
  return messageCount > 0 ? `${messageCount} 条消息` : formatRelativeTime(session.updatedAt)
}

function assistantMeta(message) {
  const evidenceCount = message.evidences?.length || 0
  return evidenceCount > 0 ? `引用 ${evidenceCount} 条证据` : scopeLabel(message.scope || scope.value)
}

async function loadRecentSessions() {
  if (!props.paper?.id) {
    recentSessions.value = []
    return
  }

  loadingHistory.value = true
  try {
    recentSessions.value = (await listQaSessions({ paperId: props.paper.id })).slice(0, 8)
  } finally {
    loadingHistory.value = false
  }
}

async function openPersistedSession(sessionId) {
  selectedPersistedSessionId.value = sessionId
  const session = await getQaSession(sessionId)
  scope.value = session.scope || 'CURRENT_PAPER'
  question.value = ''
  activeBackendSessionId.value = session.id
  conversationMessages.value = buildMessagesFromSession(session)
}

async function submitQuestion() {
  const trimmed = question.value.trim()
  if (!trimmed) {
    ElMessage.warning('请先输入问题')
    return
  }

  if (!props.paper?.id) {
    ElMessage.warning('当前资料尚未加载完成')
    return
  }

  loadingAsk.value = true
  selectedPersistedSessionId.value = null

  const userMessage = {
    id: `user-${Date.now()}`,
    role: 'user',
    content: trimmed,
    createdAt: new Date().toISOString(),
    scope: scope.value,
  }

  const pendingMessage = {
    id: `assistant-${Date.now()}`,
    role: 'assistant',
    content: '正在检索当前资料范围并整理回答…',
    createdAt: new Date().toISOString(),
    scope: scope.value,
    evidences: [],
  }

  conversationMessages.value = [...conversationMessages.value, userMessage, pendingMessage]
  question.value = ''

  try {
    const answer = await askQuestion({
      sessionId: normalizePositiveSessionId(activeBackendSessionId.value),
      paperId: Number(props.paper.id),
      scope: scope.value,
      question: trimmed,
    })

    pendingMessage.content = answer.answer
    pendingMessage.backendSessionId = answer.sessionId || null
    pendingMessage.evidences = answer.evidences || []
    activeBackendSessionId.value = answer.sessionId || activeBackendSessionId.value
    conversationMessages.value = [...conversationMessages.value]
    await loadRecentSessions()
  } catch (error) {
    conversationMessages.value = conversationMessages.value.filter((message) => message.id !== pendingMessage.id)
    question.value = trimmed
  } finally {
    loadingAsk.value = false
  }
}

function transferToWorkbench() {
  emit('transfer', {
    paperId: props.paper?.id ?? null,
    paperTitle: props.paper?.title || '',
    qaSessionId: normalizePositiveSessionId(activeBackendSessionId.value),
    scope: scope.value,
    draftQuestion: question.value.trim(),
    title: deriveConversationTitle(),
    summary: deriveConversationSummary(),
    messages: conversationMessages.value.map((message) => ({
      id: message.id,
      role: message.role,
      content: message.content,
      createdAt: message.createdAt,
      scope: message.scope,
      evidences: (message.evidences || []).map((evidence) => ({ ...evidence })),
    })),
  })
}

function resetConversation() {
  question.value = ''
  selectedPersistedSessionId.value = null
  activeBackendSessionId.value = null
  conversationMessages.value = []
  clearDraft()
}

function deriveConversationTitle() {
  const firstQuestion =
    conversationMessages.value.find((message) => message.role === 'user')?.content || question.value.trim()
  if (!firstQuestion) {
    return props.paper?.title || '资料详情问答'
  }
  return firstQuestion.length > 34 ? `${firstQuestion.slice(0, 34)}...` : firstQuestion
}

function deriveConversationSummary() {
  const lastAnswer =
    [...conversationMessages.value].reverse().find((message) => message.role === 'assistant')?.content || ''
  return lastAnswer.slice(0, 120)
}

function buildMessagesFromSession(session) {
  if (Array.isArray(session.messages) && session.messages.length) {
    return session.messages.map((message) => ({
      id: message.id || `${message.role}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
      role: message.role,
      content: message.content,
      createdAt: message.createdAt,
      scope: message.scope || session.scope,
      evidences: (message.evidences || []).map((evidence) => ({
        paperId: evidence.paperId,
        paperTitle: evidence.paperTitle,
        sectionTitle: evidence.sectionTitle,
        pageNo: evidence.pageNo,
        excerpt: evidence.excerpt || evidence.quoteText,
        score: evidence.score,
      })),
    }))
  }

  const messages = []
  if (session.question) {
    messages.push({
      id: `${session.id}-question`,
      role: 'user',
      content: session.question,
      createdAt: session.createdAt,
      scope: session.scope,
      evidences: [],
    })
  }
  if (session.answer) {
    messages.push({
      id: `${session.id}-answer`,
      role: 'assistant',
      content: session.answer,
      createdAt: session.updatedAt,
      scope: session.scope,
      evidences: (session.evidences || []).map((evidence) => ({
        paperId: evidence.paperId,
        paperTitle: evidence.paperTitle,
        sectionTitle: evidence.sectionTitle,
        pageNo: evidence.pageNo,
        excerpt: evidence.quoteText,
        score: evidence.score,
      })),
    })
  }
  return messages
}

function draftStorageKey() {
  if (!props.paper?.id) {
    return null
  }
  return `${DETAIL_WORKBENCH_STORAGE_PREFIX}${props.paper.id}`
}

function loadDraft() {
  const storageKey = draftStorageKey()
  if (!storageKey) {
    return []
  }

  try {
    const raw = window.sessionStorage.getItem(storageKey)
    if (!raw) {
      return []
    }

    const parsed = JSON.parse(raw)
    scope.value = parsed.scope || 'CURRENT_PAPER'
    question.value = parsed.question || ''
    selectedPersistedSessionId.value = normalizePositiveSessionId(parsed.selectedPersistedSessionId)
    activeBackendSessionId.value = normalizePositiveSessionId(parsed.activeBackendSessionId)
    return Array.isArray(parsed.messages) ? parsed.messages : []
  } catch {
    return []
  }
}

function persistDraft() {
  const storageKey = draftStorageKey()
  if (!storageKey) {
    return
  }

  if (!conversationMessages.value.length && !question.value.trim()) {
    window.sessionStorage.removeItem(storageKey)
    return
  }

  window.sessionStorage.setItem(
    storageKey,
    JSON.stringify({
      scope: scope.value,
      question: question.value,
      selectedPersistedSessionId: selectedPersistedSessionId.value,
      activeBackendSessionId: activeBackendSessionId.value,
      messages: conversationMessages.value,
    }),
  )
}

function clearDraft() {
  const storageKey = draftStorageKey()
  if (!storageKey) {
    return
  }
  window.sessionStorage.removeItem(storageKey)
}

function normalizePositiveSessionId(value) {
  const sessionId = Number(value)
  return Number.isInteger(sessionId) && sessionId > 0 ? sessionId : null
}
</script>
