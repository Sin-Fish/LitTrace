<template>
  <div class="bottom-dock">
    <div class="bottom-inner">
      <div :ref="dockRefTarget" class="bubble-dock">
        <Transition name="popover-panel" mode="out-in">
          <div
            v-if="activePopover"
            :key="activePopover"
            :ref="popoverRefTarget"
            class="context-popover"
            :style="popoverInlineStyle"
            @click.stop
          >
            <div class="popover-head">
              <div>
                <h3>{{ popoverTitle }}</h3>
                <p class="desc">{{ popoverDesc }}</p>
              </div>
              <button class="icon-btn" type="button" @click="$emit('close-popover')">×</button>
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
                    @click="$emit('update-scope', option.value)"
                  >
                    {{ option.label }}
                  </button>
                </div>
                <div class="summary-box">{{ scopeDescription }}</div>
              </template>

              <template v-else-if="activePopover === 'evidence'">
                <div class="setting-list">
                  <button class="setting-item" type="button" @click="$emit('toggle-setting', 'showEvidence')">
                    <div>
                      <strong>返回证据片段</strong>
                      <p>在回答中附上命中的摘要块或正文片段。</p>
                    </div>
                    <span class="switch" :class="{ on: currentSettings.showEvidence }"></span>
                  </button>
                  <button class="setting-item" type="button" @click="$emit('toggle-setting', 'showSources')">
                    <div>
                      <strong>显示来源论文</strong>
                      <p>返回命中的论文标题与章节信息，方便回到详情页核对。</p>
                    </div>
                    <span class="switch" :class="{ on: currentSettings.showSources }"></span>
                  </button>
                  <button class="setting-item" type="button" @click="$emit('toggle-setting', 'showPageNumbers')">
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
                    @click="$emit('select-context-paper', paper.id)"
                  >
                    <div class="doc-title title-2line">{{ paper.title }}</div>
                    <div class="doc-meta">
                      {{ paper.authors || '作者待补充' }}
                      <span v-if="paper.publicationYear"> · {{ paper.publicationYear }}</span>
                    </div>
                  </button>
                </div>
                <div class="seg-row">
                  <button class="btn secondary" type="button" @click="$emit('go-library')">浏览资料库</button>
                  <button class="btn secondary" type="button" @click="$emit('clear-context-paper')">清空命中</button>
                </div>
              </template>

              <template v-else-if="activePopover === 'summary'">
                <div class="summary-box">{{ activeSummary || '当前会话还没有摘要。' }}</div>
                <div class="seg-row">
                  <button class="btn secondary" type="button" @click="$emit('refresh-summary')">刷新摘要</button>
                  <button class="btn secondary" type="button" @click="$emit('clear-summary')">清空摘要</button>
                </div>
              </template>
            </div>
          </div>
        </Transition>

        <div class="bubble-row">
          <button class="context-bubble" :class="{ active: activePopover === 'range' }" data-popover-key="range" type="button" @click.stop="$emit('toggle-popover', 'range')">
            范围 <span class="sub">{{ currentScopeLabel }}</span>
          </button>
          <button class="context-bubble" :class="{ active: activePopover === 'evidence' }" data-popover-key="evidence" type="button" @click.stop="$emit('toggle-popover', 'evidence')">
            证据 <span class="sub">{{ evidenceBubbleLabel }}</span>
          </button>
          <button class="context-bubble" :class="{ active: activePopover === 'docs' }" data-popover-key="docs" type="button" @click.stop="$emit('toggle-popover', 'docs')">
            命中资料 <span class="sub">{{ contextDocuments.length }} 篇</span>
          </button>
          <button class="context-bubble" :class="{ active: activePopover === 'summary' }" data-popover-key="summary" type="button" @click.stop="$emit('toggle-popover', 'summary')">
            会话摘要 <span class="sub">{{ activeSummary ? '已生成' : '待生成' }}</span>
          </button>
        </div>
      </div>

      <div class="composer" @click.stop>
        <textarea
          :value="modelValue"
          placeholder="继续追问，例如：如果只保留 3 篇基础论文，你会怎么选，为什么？"
          @input="$emit('update:modelValue', $event.target.value)"
        ></textarea>
        <div class="composer-bottom">
          <div class="composer-actions">
            <button class="text-btn" type="button" @click="$emit('toggle-popover', 'docs')">+ 添加资料</button>
            <button class="text-btn" type="button" @click="$emit('quote-current-summary')">引用当前会话</button>
            <button class="text-btn" type="button" @click="$emit('clear-context')">清空上下文</button>
          </div>
          <div class="composer-actions">
            <button class="btn secondary" type="button" :disabled="!loadingAsk" @click="$emit('abort-question')">停止生成</button>
            <button class="btn" type="button" :disabled="loadingAsk" @click="$emit('submit-question')">
              {{ loadingAsk ? '发送中…' : '发送问题' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  activePopover: {
    type: String,
    default: '',
  },
  popoverInlineStyle: {
    type: Object,
    default: () => ({}),
  },
  popoverTitle: {
    type: String,
    default: '',
  },
  popoverDesc: {
    type: String,
    default: '',
  },
  scopeOptions: {
    type: Array,
    required: true,
  },
  currentScope: {
    type: String,
    required: true,
  },
  scopeDescription: {
    type: String,
    default: '',
  },
  currentSettings: {
    type: Object,
    required: true,
  },
  currentPaperId: {
    type: Number,
    default: null,
  },
  evidenceBubbleLabel: {
    type: String,
    default: '',
  },
  contextDocuments: {
    type: Array,
    required: true,
  },
  activeSummary: {
    type: String,
    default: '',
  },
  currentScopeLabel: {
    type: String,
    default: '',
  },
  loadingAsk: {
    type: Boolean,
    required: true,
  },
  modelValue: {
    type: String,
    default: '',
  },
  dockRefTarget: {
    type: Object,
    default: null,
  },
  popoverRefTarget: {
    type: Object,
    default: null,
  },
})

defineEmits([
  'update:modelValue',
  'toggle-popover',
  'close-popover',
  'update-scope',
  'toggle-setting',
  'select-context-paper',
  'go-library',
  'clear-context-paper',
  'refresh-summary',
  'clear-summary',
  'quote-current-summary',
  'clear-context',
  'abort-question',
  'submit-question',
])
</script>

<style scoped>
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

.popover-head h3 {
  margin: 0 0 4px;
}

.desc {
  margin: 0;
  color: var(--muted);
  line-height: 1.55;
  font-size: 12px;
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
  color: var(--text);
  font-size: 13px;
  font-weight: 650;
  line-height: 1.42;
}

.doc-meta {
  color: var(--muted);
  font-size: 12px;
  line-height: 1.45;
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

.popover-panel-enter-active,
.popover-panel-leave-active {
  transition: all 220ms cubic-bezier(0.22, 1, 0.36, 1);
}

.popover-panel-enter-from,
.popover-panel-leave-to {
  opacity: 0;
  transform: translateY(12px) scale(0.985);
}

@media (max-width: 960px) {
  .context-popover {
    max-width: 100%;
  }
}

@media (max-width: 720px) {
  .bottom-dock {
    padding-left: 14px;
    padding-right: 14px;
  }

  .composer-bottom {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
