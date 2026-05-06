<template>
  <div class="workbench-page" @click="closeTransientUi">
    <section class="workbench-shell" :class="{ 'history-collapsed': historyCollapsed }">
      <WorkbenchHistoryPanel
        :history-collapsed="historyCollapsed"
        :grouped-sessions="groupedSessions"
        :active-session-id="activeSessionId"
        :visible-sessions="visibleSessions"
        :open-menu-key="openMenuKey"
        :build-history-meta="buildHistoryMeta"
        @toggle-collapse="historyCollapsed = !historyCollapsed"
        @start-new-chat="startNewChat"
        @select-session="selectSession"
        @toggle-menu="toggleMenu"
        @rename-session="renameSession"
        @archive-session="archiveSession"
        @delete-session="deleteSession"
      />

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
                <button class="icon-btn menu-trigger" type="button" @click.stop="toggleMenu('active-session')">⋯</button>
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
            <WorkbenchConversationStage
              :show-empty-state="showEmptyState"
              :prompt-seeds="promptSeeds"
              :active-messages="activeMessages"
              :active-session="activeSession"
              :bubble-scope-label="bubbleScopeLabel"
              :split-paragraphs="splitParagraphs"
              :should-show-evidence="shouldShowEvidence"
              :evidence-key="evidenceKey"
              :format-relative-time="formatRelativeTime"
              @run-seed-prompt="runSeedPrompt"
            />
          </div>
        </div>

        <WorkbenchComposerDock
          v-model="composerText"
          :active-popover="activePopover"
          :popover-inline-style="popoverInlineStyle"
          :popover-title="popoverTitle"
          :popover-desc="popoverDesc"
          :scope-options="scopeOptions"
          :current-scope="currentScope"
          :scope-description="scopeDescription"
          :current-settings="currentSettings"
          :current-paper-id="currentPaperId"
          :evidence-bubble-label="evidenceBubbleLabel"
          :context-documents="contextDocuments"
          :active-summary="activeSummary"
          :current-scope-label="currentScopeLabel"
          :loading-ask="loadingAsk"
          :dock-ref-target="bubbleDockRef"
          :popover-ref-target="contextPopoverRef"
          @toggle-popover="togglePopover"
          @close-popover="closePopover"
          @update-scope="updateScope"
          @toggle-setting="toggleSetting"
          @select-context-paper="selectContextPaper"
          @go-library="goLibrary"
          @clear-context-paper="clearContextPaper"
          @refresh-summary="refreshSummary"
          @clear-summary="clearSummary"
          @quote-current-summary="quoteCurrentSummary"
          @clear-context="clearContext"
          @abort-question="abortQuestion"
          @submit-question="submitQuestion"
        />
      </section>
    </section>
  </div>
</template>

<script setup>
import WorkbenchComposerDock from '@/modules/workbench/components/WorkbenchComposerDock.vue'
import WorkbenchConversationStage from '@/modules/workbench/components/WorkbenchConversationStage.vue'
import WorkbenchHistoryPanel from '@/modules/workbench/components/WorkbenchHistoryPanel.vue'
import { useWorkbench } from '@/modules/workbench/composables/useWorkbench.js'

const {
  historyCollapsed,
  openMenuKey,
  activePopover,
  loadingAsk,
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
} = useWorkbench()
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



