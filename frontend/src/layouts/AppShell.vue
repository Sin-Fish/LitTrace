<template>
  <div class="app-shell">
    <aside class="shell-sidebar" :class="{ open: sidebarOpen }">
      <div class="brand">
        <div class="brand-main">
          <span class="brand-mark">LT</span>
          <span>文脉</span>
        </div>
        <p class="brand-sub">LitTrace · 论文库、图谱与阅读工作台</p>
      </div>

      <nav class="nav-group">
        <div class="nav-label">主菜单</div>
        <RouterLink
          v-for="item in navItems"
          :key="item.name"
          :to="{ name: item.name }"
          class="nav-btn"
          :class="{ active: route.name === item.name }"
        >
          <component :is="item.icon" class="nav-icon" />
          <span>{{ item.label }}</span>
        </RouterLink>
      </nav>

      <nav class="nav-group">
        <div class="nav-label">主题入口</div>
        <button
          v-for="topic in quickTopics"
          :key="topic"
          class="nav-btn"
          type="button"
          @click="goTopic(topic)"
        >
          <span class="nav-icon">#</span>
          <span>{{ topic }}</span>
        </button>
      </nav>
    </aside>

    <main class="shell-main" :class="{ 'detail-route-main': isPaperDetailRoute }">
      <header v-if="!isPaperDetailRoute" class="shell-header">
        <button class="app-btn secondary mobile-menu" type="button" @click="sidebarOpen = !sidebarOpen">
          菜单
        </button>

        <label class="search-box">
          <span class="search-icon">⌕</span>
          <input
            v-model="quickKeyword"
            type="search"
            placeholder="搜索论文、作者、关键词"
            @keyup.enter="submitQuickSearch"
          />
        </label>

        <div class="top-actions">
          <button class="app-btn" type="button" @click="openUploadFlow">上传 PDF</button>
          <button class="task-signal" type="button" @click="router.push({ name: 'tasks' })">
            <span class="dot"></span>
            {{ taskSignalText }}
          </button>
        </div>
      </header>

      <section
        class="shell-content"
        :class="{ 'detail-route-content': isPaperDetailRoute }"
        @click="sidebarOpen = false"
      >
        <RouterView />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import {
  ChatLineSquare,
  CollectionTag,
  Connection,
  DataAnalysis,
  House,
} from '@element-plus/icons-vue'

import { listTasks } from '@/modules/papers/api/papers'

const route = useRoute()
const router = useRouter()

const quickKeyword = ref(typeof route.query.keyword === 'string' ? route.query.keyword : '')
const processingCount = ref(0)
const sidebarOpen = ref(false)

const navItems = [
  { name: 'home', label: '首页', icon: House },
  { name: 'workbench', label: '工作台', icon: ChatLineSquare },
  { name: 'library', label: '资料库', icon: CollectionTag },
  { name: 'tasks', label: '处理队列', icon: DataAnalysis },
  { name: 'discover', label: '推荐发现', icon: Connection },
]

const quickTopics = ['RAG', 'LLM Agent', '知识追踪', '引用图谱']

const isPaperDetailRoute = computed(() => route.name === 'paper-detail')

const taskSignalText = computed(() =>
  processingCount.value > 0 ? `${processingCount.value} 个任务处理中` : '当前没有处理中任务',
)

watch(
  () => route.query.keyword,
  (value) => {
    quickKeyword.value = typeof value === 'string' ? value : ''
  },
)

watch(
  () => route.fullPath,
  () => {
    sidebarOpen.value = false
  },
)

let pollerId = null

onMounted(async () => {
  await refreshTaskPreview()
  pollerId = window.setInterval(refreshTaskPreview, 15000)
})

onBeforeUnmount(() => {
  if (pollerId) {
    window.clearInterval(pollerId)
  }
})

async function refreshTaskPreview() {
  try {
    const response = await listTasks({ page: 0, size: 20 })
    processingCount.value = response.items.filter((task) => ['PENDING', 'PROCESSING'].includes(task.status)).length
  } catch {
    processingCount.value = 0
  }
}

function submitQuickSearch() {
  router.push({
    name: 'library',
    query: {
      keyword: quickKeyword.value.trim() || undefined,
      page: 1,
      view: 'list',
    },
  })
}

function openUploadFlow() {
  router.push({
    name: 'library',
    query: {
      ...route.query,
      view: route.query.view || 'list',
      upload: '1',
    },
  })
}

function goTopic(topic) {
  router.push({
    name: 'library',
    query: {
      keyword: topic,
      page: 1,
      view: 'list',
    },
  })
}
</script>

<style scoped>
.app-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 226px minmax(0, 1fr);
}

.shell-sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 18px;
  border-right: 1px solid var(--line);
  background: #fbfaf8;
  z-index: 20;
}

.brand {
  padding: 0 6px 12px;
  border-bottom: 1px solid var(--line);
}

.brand-main {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.brand-mark {
  width: 26px;
  height: 26px;
  border-radius: 7px;
  display: grid;
  place-items: center;
  background: var(--text);
  color: #fff;
  font-size: 12px;
  font-weight: 800;
}

.brand-sub {
  margin: 6px 0 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.45;
}

.nav-group {
  display: grid;
  gap: 4px;
}

.nav-label {
  padding: 0 8px 4px;
  color: var(--muted-2);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.nav-btn {
  width: 100%;
  min-height: 34px;
  padding: 7px 8px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: var(--text-soft);
  display: flex;
  align-items: center;
  gap: 9px;
  text-decoration: none;
  text-align: left;
}

.nav-btn:hover {
  background: #efede8;
}

.nav-btn.active {
  background: #e9e7e1;
  box-shadow: inset 3px 0 0 var(--primary);
  color: var(--text);
  font-weight: 700;
}

.nav-icon {
  width: 18px;
  font-size: 12px;
  color: var(--muted);
  text-align: center;
}

.shell-main {
  min-width: 0;
  display: grid;
  grid-template-rows: 58px minmax(0, 1fr);
}

.shell-main.detail-route-main {
  grid-template-rows: minmax(0, 1fr);
}

.shell-header {
  position: sticky;
  top: 0;
  z-index: 15;
  height: 58px;
  padding: 10px 22px;
  display: flex;
  align-items: center;
  gap: 12px;
  border-bottom: 1px solid var(--line);
  background: rgba(247, 247, 245, 0.9);
  backdrop-filter: blur(12px);
}

.search-box {
  position: relative;
  flex: 1;
  max-width: 760px;
}

.search-box input {
  width: 100%;
  height: 36px;
  padding: 0 12px 0 34px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  outline: none;
  color: var(--text);
}

.search-box input:focus {
  border-color: #b8c7d4;
  box-shadow: 0 0 0 3px rgba(31, 78, 121, 0.08);
}

.search-icon {
  position: absolute;
  left: 11px;
  top: 7px;
  color: var(--muted-2);
  font-size: 17px;
}

.top-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
}

.task-signal {
  min-height: 34px;
  padding: 0 11px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--muted);
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--yellow);
}

.shell-content {
  min-width: 0;
  padding: 22px;
}

.shell-content.detail-route-content {
  padding: 0;
}

.mobile-menu {
  display: none;
}

@media (max-width: 840px) {
  .app-shell {
    grid-template-columns: 1fr;
  }

  .shell-sidebar {
    position: fixed;
    left: 0;
    top: 0;
    width: 240px;
    transform: translateX(-100%);
    transition: transform 180ms ease;
  }

  .shell-sidebar.open {
    transform: translateX(0);
  }

  .mobile-menu {
    display: inline-flex;
  }

  .shell-header {
    height: auto;
    flex-wrap: wrap;
    padding: 10px;
  }

  .shell-content {
    padding: 14px;
  }
}
</style>
