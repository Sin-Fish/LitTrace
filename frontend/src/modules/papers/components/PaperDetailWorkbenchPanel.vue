<template>
  <section class="detail-workbench">
    <section class="chat-area">
      <div class="intro">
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
          你可以围绕当前资料连续提问。系统会优先返回可追溯的回答，并在需要时给出对应原文证据，之后也可以把这段对话继续转接到完整工作台。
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
      </div>

      <div class="messages-shell">
        <div v-if="conversationMessages.length" class="conversation">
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
                      <span> · {{ evidence.paperId === paper?.id ? '当前资料' : evidence.paperTitle || '关联资料' }}</span>
                    </div>
                    <div class="source-quote">{{ evidence.excerpt || evidence.quoteText }}</div>
                  </div>
                </details>
              </div>
            </div>

            <div v-if="message.role === 'user'" class="avatar user-avatar">你</div>
          </article>
        </div>

        <div v-else class="conversation-empty">
          <h3>先从当前资料发起一个问题</h3>
          <p>你可以先询问方法、问题、结论或与关联资料的差异，形成一轮问答后再加入完整工作台继续整理。</p>
        </div>
      </div>

      <div class="composer-wrap">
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
            placeholder="继续追问这篇资料，例如：它和相关资料的方法差异是什么？"
          ></textarea>

          <div class="composer-footer">
            <span class="scope-tip">{{ scopeDescription }}</span>
            <button type="button" class="send" :disabled="loadingAsk" @click="submitQuestion">
              {{ loadingAsk ? '正在问答...' : '发送' }}
            </button>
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
            <div class="history-meta">
              {{ scopeLabel(session.scope) }} · {{ historyMeta(session) }}
            </div>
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
})

const emit = defineEmits(['transfer'])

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

const scopeDescription = computed(() => {
  if (scope.value === 'CURRENT_PAPER') {
    return '围绕当前资料直接提问'
  }
  if (scope.value === 'RELATED_PAPERS') {
    return '带上关联资料一起回答'
  }
  return '在整个资料库中检索作答'
})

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
  const firstQuestion = conversationMessages.value.find((message) => message.role === 'user')?.content || question.value.trim()
  if (!firstQuestion) {
    return props.paper?.title || '资料详情问答'
  }
  return firstQuestion.length > 34 ? `${firstQuestion.slice(0, 34)}...` : firstQuestion
}

function deriveConversationSummary() {
  const lastAnswer = [...conversationMessages.value].reverse().find((message) => message.role === 'assistant')?.content || ''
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

<style scoped>
.detail-workbench {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 318px;
  gap: 16px;
  align-items: stretch;
}

.chat-area {
  min-width: 0;
  min-height: 720px;
  display: grid;
  grid-template-rows: auto minmax(0, 1fr) auto;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: var(--panel);
}

.intro {
  margin: 18px 18px 0;
  padding: 16px 18px;
  border: 1px solid var(--line);
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(238, 244, 249, 0.58), rgba(255, 255, 255, 0.92));
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.intro-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 8px;
}

.intro-title strong {
  font-size: 16px;
  letter-spacing: -0.01em;
}

.intro-actions {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  min-height: 28px;
  padding: 0 10px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: var(--primary-soft);
  color: var(--primary);
  font-size: 12px;
  font-weight: 800;
}

.status-badge.success {
  background: var(--green-soft);
  border-color: #d3e6db;
  color: var(--green);
}

.status-badge.warning,
.status-badge.info {
  background: var(--primary-soft);
  border-color: #d9e6f2;
  color: var(--primary);
}

.status-badge.danger {
  background: var(--red-soft);
  border-color: #f4d8d2;
  color: var(--red);
}

.mini-action {
  height: 28px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--muted);
  font-size: 12px;
  font-weight: 700;
}

.mini-action:hover {
  border-color: var(--line-strong);
  color: var(--text-soft);
}

.intro p {
  margin: 0;
  color: var(--muted);
  line-height: 1.65;
  font-size: 13px;
}

.quick-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.quick {
  padding: 8px 11px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--text-soft);
  font-size: 13px;
  font-weight: 700;
}

.quick:hover {
  border-color: #d9e6f2;
  background: var(--primary-soft);
  color: var(--primary);
}

.messages-shell {
  min-height: 0;
  overflow: auto;
  padding: 18px 18px 20px;
  background:
    radial-gradient(circle at top left, rgba(238, 244, 249, 0.7), transparent 320px),
    var(--bg);
}

.conversation {
  max-width: 880px;
  margin: 0 auto;
}

.conversation-empty {
  max-width: 880px;
  margin: 0 auto;
  padding: 24px 22px;
  border: 1px dashed var(--line-strong);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
}

.conversation-empty h3 {
  margin-bottom: 8px;
  font-size: 16px;
}

.conversation-empty p {
  margin-bottom: 0;
  color: var(--muted);
  line-height: 1.7;
}

.message {
  display: grid;
  grid-template-columns: 36px minmax(0, 1fr);
  gap: 10px;
  margin: 14px 0;
}

.message.user {
  grid-template-columns: minmax(0, 1fr) 36px;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 850;
  background: #fff;
  color: var(--primary);
  border: 1px solid var(--line);
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.user-avatar {
  grid-column: 2;
  background: var(--primary);
  color: #fff;
  border-color: var(--primary);
}

.bubble-wrap {
  min-width: 0;
}

.message.user .bubble-wrap {
  grid-column: 1;
  justify-self: end;
}

.bubble-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 7px;
  color: var(--muted);
  font-size: 12px;
  font-weight: 800;
}

.message.user .bubble-meta {
  justify-content: flex-end;
  color: rgba(31, 78, 121, 0.75);
}

.bubble {
  width: fit-content;
  max-width: min(720px, 100%);
  padding: 13px 15px;
  border-radius: 17px;
  line-height: 1.72;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.message.assistant .bubble {
  background: #fff;
  border: 1px solid var(--line);
  border-top-left-radius: 7px;
}

.message.user .bubble {
  justify-self: end;
  background: var(--primary-soft);
  color: var(--text);
  border: 1px solid #d8e4ef;
  border-top-right-radius: 7px;
}

.bubble p {
  margin: 0 0 10px;
}

.bubble p:last-child {
  margin-bottom: 0;
}

.sources {
  margin-top: 12px;
  border-top: 1px solid var(--line);
  padding-top: 10px;
}

.sources summary {
  color: var(--primary);
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  list-style: none;
}

.sources summary::-webkit-details-marker {
  display: none;
}

.source-card {
  margin-top: 10px;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #faf9f6;
}

.source-meta {
  margin-bottom: 6px;
  color: var(--muted);
  font-size: 12px;
  font-weight: 700;
}

.source-quote {
  color: var(--text-soft);
  line-height: 1.68;
}

.composer-wrap {
  border-top: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.92);
}

.composer {
  padding: 14px 18px 18px;
}

.composer-tools {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 12px;
}

.scope-group {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
}

.scope-btn {
  height: 34px;
  padding: 0 14px;
  border-radius: 999px;
  background: transparent;
  color: var(--muted);
  font-weight: 700;
}

.scope-btn.active {
  background: var(--primary-soft);
  color: var(--primary);
}

.composer-join {
  height: 36px;
  padding: 0 14px;
  border: 1px solid var(--line);
  border-radius: 11px;
  background: #fff;
  color: var(--text-soft);
  font-weight: 800;
}

.composer-join:hover:not(:disabled) {
  border-color: #d9e6f2;
  background: var(--primary-soft);
  color: var(--primary);
}

.composer-join:disabled,
.send:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.composer textarea {
  width: 100%;
  min-height: 118px;
  resize: vertical;
  padding: 14px 15px;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: #fff;
  color: var(--text);
  line-height: 1.68;
  outline: none;
}

.composer textarea:focus {
  border-color: #bdd1e3;
  box-shadow: 0 0 0 3px rgba(31, 78, 121, 0.08);
}

.composer-footer {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.scope-tip {
  color: var(--muted);
  font-size: 12px;
}

.send {
  height: 38px;
  padding: 0 18px;
  border-radius: 11px;
  background: var(--primary);
  color: #fff;
  font-weight: 800;
  box-shadow: 0 8px 18px rgba(31, 78, 121, 0.16);
}

.rightbar {
  min-width: 0;
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  gap: 12px;
}

.side-card {
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.history-card {
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.side-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.side-title {
  margin: 0;
  font-size: 15px;
  font-weight: 850;
}

.side-link {
  padding: 0;
  background: transparent;
  color: var(--primary);
  font-size: 12px;
  font-weight: 700;
}

.paper-mini-title {
  margin-bottom: 8px;
  font-weight: 850;
  line-height: 1.45;
}

.paper-mini-meta {
  margin-bottom: 10px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.65;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.stat {
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fbfaf8;
}

.stat b {
  display: block;
  font-size: 18px;
  line-height: 1.15;
  letter-spacing: -0.02em;
}

.stat span {
  display: block;
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
}

.history-list {
  display: grid;
  gap: 8px;
  overflow-y: auto;
  padding-right: 4px;
  align-content: start;
}

.history-card .history-list {
  flex: 1;
  min-height: 0;
}

.history-list::-webkit-scrollbar {
  width: 6px;
}

.history-list::-webkit-scrollbar-thumb {
  background: #d7dde5;
  border-radius: 999px;
}

.history-item {
  width: 100%;
  padding: 10px 11px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fbfaf8;
  text-align: left;
}

.history-item:hover {
  border-color: #d9e6f2;
  background: var(--primary-soft);
}

.history-item.active {
  border-color: #d9e6f2;
  background: var(--primary-soft);
}

.history-q {
  margin-bottom: 5px;
  color: var(--text);
  font-size: 13px;
  font-weight: 700;
  line-height: 1.45;
}

.history-meta,
.history-empty {
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
}

.history-empty {
  padding: 2px 2px 0;
}

@media (max-width: 1180px) {
  .detail-workbench {
    grid-template-columns: 1fr;
  }

  .rightbar {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    grid-template-rows: auto;
  }
}

@media (max-width: 860px) {
  .chat-area {
    min-height: auto;
  }

  .composer-tools,
  .composer-footer,
  .intro-title,
  .side-title-row {
    flex-direction: column;
    align-items: stretch;
  }

  .scope-group {
    flex-wrap: wrap;
    border-radius: 16px;
  }

  .scope-btn {
    flex: 1 1 calc(50% - 6px);
  }

  .rightbar {
    grid-template-columns: 1fr;
  }
}
</style>
