<template>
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
            @click.stop="$emit('run-seed-prompt', prompt)"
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
</template>

<script setup>
defineProps({
  showEmptyState: {
    type: Boolean,
    required: true,
  },
  promptSeeds: {
    type: Array,
    required: true,
  },
  activeMessages: {
    type: Array,
    required: true,
  },
  activeSession: {
    type: Object,
    default: null,
  },
  bubbleScopeLabel: {
    type: Function,
    required: true,
  },
  splitParagraphs: {
    type: Function,
    required: true,
  },
  shouldShowEvidence: {
    type: Function,
    required: true,
  },
  evidenceKey: {
    type: Function,
    required: true,
  },
  formatRelativeTime: {
    type: Function,
    required: true,
  },
})

defineEmits(['run-seed-prompt'])
</script>

<style scoped>
.desc {
  margin: 0;
  color: var(--muted);
  line-height: 1.55;
  font-size: 12px;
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
  margin: 0 0 4px;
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

.conversation-list {
  display: grid;
  gap: 18px;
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
  color: var(--muted);
  font-size: 12px;
  line-height: 1.45;
  margin-bottom: 4px;
}

.message-stack-enter-active,
.message-stack-leave-active,
.chat-stage-enter-active,
.chat-stage-leave-active {
  transition: all 220ms cubic-bezier(0.22, 1, 0.36, 1);
}

.message-stack-enter-from,
.message-stack-leave-to {
  opacity: 0;
  transform: translateY(14px);
}

.message-stack-move {
  transition: transform 220ms cubic-bezier(0.22, 1, 0.36, 1);
}

.chat-stage-enter-from,
.chat-stage-leave-to {
  opacity: 0;
  transform: translateY(12px);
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

@media (max-width: 960px) {
  .prompt-grid {
    grid-template-columns: 1fr;
  }

  .message-cluster {
    max-width: 100%;
  }
}
</style>
