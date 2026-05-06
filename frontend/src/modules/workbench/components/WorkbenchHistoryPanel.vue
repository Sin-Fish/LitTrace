<template>
  <aside class="history-panel" :class="{ collapsed: historyCollapsed }">
    <button
      class="history-edge-toggle"
      type="button"
      :title="historyCollapsed ? '展开会话管理' : '收起会话管理'"
      @click.stop="$emit('toggle-collapse')"
    >
      {{ historyCollapsed ? '›' : '‹' }}
    </button>

    <div class="history-main" :class="{ collapsed: historyCollapsed }">
      <div class="panel-head">
        <div class="panel-title">
          <div>
            <h2>会话管理</h2>
            <p class="desc">历史按问题组织，标题最多显示两行。</p>
          </div>
        </div>
        <button class="btn new-chat-btn" type="button" @click.stop="$emit('start-new-chat')">+ 新建对话</button>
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
            @click.stop="$emit('select-session', session.id)"
          >
            <div class="row-top">
              <div class="history-title title-2line">{{ session.title }}</div>
              <div class="menu-wrap">
                <button class="icon-btn menu-trigger" type="button" @click.stop="$emit('toggle-menu', `history-${session.id}`)">
                  ⋯
                </button>
                <div class="menu" :class="{ show: openMenuKey === `history-${session.id}` }" @click.stop>
                  <button type="button" @click="$emit('rename-session', session.id)">重命名会话</button>
                  <button type="button" @click="$emit('archive-session', session.id)">归档</button>
                  <button class="danger" type="button" @click="$emit('delete-session', session.id)">删除当前会话</button>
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
            @click.stop="$emit('select-session', session.id)"
          >
            <div class="row-top">
              <div class="history-title title-2line">{{ session.title }}</div>
              <div class="menu-wrap">
                <button class="icon-btn menu-trigger" type="button" @click.stop="$emit('toggle-menu', `history-${session.id}`)">
                  ⋯
                </button>
                <div class="menu" :class="{ show: openMenuKey === `history-${session.id}` }" @click.stop>
                  <button type="button" @click="$emit('rename-session', session.id)">重命名会话</button>
                  <button type="button" @click="$emit('archive-session', session.id)">归档</button>
                  <button class="danger" type="button" @click="$emit('delete-session', session.id)">删除当前会话</button>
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
</template>

<script setup>
defineProps({
  historyCollapsed: {
    type: Boolean,
    required: true,
  },
  groupedSessions: {
    type: Object,
    required: true,
  },
  activeSessionId: {
    type: String,
    default: null,
  },
  visibleSessions: {
    type: Array,
    required: true,
  },
  openMenuKey: {
    type: String,
    default: '',
  },
  buildHistoryMeta: {
    type: Function,
    required: true,
  },
})

defineEmits([
  'toggle-collapse',
  'start-new-chat',
  'select-session',
  'toggle-menu',
  'rename-session',
  'archive-session',
  'delete-session',
])
</script>

<style scoped>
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

.history-panel.collapsed {
  border-right: 0;
  background: transparent;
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

.history-main.collapsed {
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

.panel-title h2 {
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

.history-title {
  color: var(--text);
  font-size: 13px;
  font-weight: 650;
  flex: 1;
  min-width: 0;
}

.history-meta {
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

.history-stack-enter-active,
.history-stack-leave-active {
  transition: all 220ms cubic-bezier(0.22, 1, 0.36, 1);
}

.history-stack-enter-from,
.history-stack-leave-to {
  opacity: 0;
  transform: translateY(10px);
}

.history-stack-move {
  transition: transform 220ms cubic-bezier(0.22, 1, 0.36, 1);
}
</style>
