<template>
  <div class="app-shell">
    <aside class="shell-sidebar">
      <div class="brand-block">
        <p class="brand-kicker">AIReader</p>
        <h1>学术资料阅读台</h1>
        <p class="brand-description">围绕资料管理、图谱追踪与证据问答组织你的论文工作流。</p>
      </div>

      <nav class="nav-list">
        <RouterLink
          v-for="item in navItems"
          :key="item.name"
          :to="{ name: item.name }"
          class="nav-item"
          :class="{ 'nav-item-active': route.name === item.name }"
        >
          <component :is="item.icon" class="nav-icon" />
          <div>
            <strong>{{ item.label }}</strong>
            <span>{{ item.hint }}</span>
          </div>
        </RouterLink>
      </nav>

      <div class="sidebar-foot">
        <div class="processing-pulse" :class="{ 'processing-pulse-live': processingCount > 0 }"></div>
        <div>
          <strong>{{ processingCount }}</strong>
          <span>个任务处理中</span>
        </div>
      </div>
    </aside>

    <main class="shell-main">
      <header class="shell-header">
        <div>
          <p class="header-kicker">{{ currentMeta.kicker }}</p>
          <h2>{{ currentMeta.heading }}</h2>
        </div>

        <div class="header-actions">
          <el-input
            v-model="quickKeyword"
            class="search-input"
            clearable
            placeholder="搜索标题、作者、摘要关键词"
            @keyup.enter="submitQuickSearch"
          />
          <el-button plain @click="submitQuickSearch">搜索资料库</el-button>
          <el-button type="primary" @click="openUploadFlow">上传资料</el-button>
        </div>
      </header>

      <section class="shell-stage">
        <RouterView />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import {
  CollectionTag,
  Connection,
  DataAnalysis,
  House,
} from '@element-plus/icons-vue'

import { listTasks } from '@/api/papers'

const route = useRoute()
const router = useRouter()

const quickKeyword = ref(route.query.keyword || '')
const processingCount = ref(0)

const navItems = [
  { name: 'home', label: '首页', hint: '入口、推荐与最近动态', icon: House },
  { name: 'library', label: '资料库', hint: '浏览、筛选与上传资料', icon: CollectionTag },
  { name: 'tasks', label: '处理队列', hint: '查看解析状态与重试任务', icon: DataAnalysis },
  { name: 'discover', label: '推荐发现', hint: '基于资料库的占位推荐', icon: Connection },
]

const routeMetaMap = {
  home: { kicker: 'Home', heading: '从首页进入你的学术资料工作流' },
  library: { kicker: 'Library', heading: '管理资料、上传新文件并进入论文详情' },
  'paper-detail': { kicker: 'Paper Detail', heading: '围绕单篇资料查看概览、图谱与问答' },
  'paper-reader': { kicker: 'Paper Reader', heading: '原文与结构化摘要联动阅读' },
  tasks: { kicker: 'Queue', heading: '追踪解析任务与处理状态' },
  discover: { kicker: 'Discover', heading: '根据现有资料库生成推荐占位' },
}

const currentMeta = computed(() => routeMetaMap[route.name] || routeMetaMap.home)

watch(
  () => route.query.keyword,
  (value) => {
    if (typeof value === 'string') {
      quickKeyword.value = value
    }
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
      keyword: quickKeyword.value?.trim() || undefined,
      page: 1,
    },
  })
}

function openUploadFlow() {
  router.push({
    name: 'library',
    query: {
      ...route.query,
      upload: '1',
    },
  })
}
</script>

<style scoped>
.app-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
}

.shell-sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  padding: 28px 24px;
  display: grid;
  grid-template-rows: auto 1fr auto;
  gap: 28px;
  background:
    radial-gradient(circle at top left, rgba(240, 212, 116, 0.2), transparent 28%),
    linear-gradient(180deg, rgba(23, 37, 33, 0.98), rgba(35, 51, 46, 0.96));
  color: #f7f7f1;
  border-right: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-kicker,
.header-kicker {
  margin: 0 0 10px;
  font-size: 12px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: rgba(245, 244, 236, 0.55);
}

.brand-block h1 {
  margin: 0;
  font-size: 28px;
  line-height: 1.18;
}

.brand-description {
  margin: 12px 0 0;
  color: rgba(245, 244, 236, 0.72);
  line-height: 1.7;
}

.nav-list {
  display: grid;
  gap: 10px;
}

.nav-item {
  display: grid;
  grid-template-columns: 22px minmax(0, 1fr);
  gap: 14px;
  align-items: start;
  padding: 15px 16px;
  border-radius: 20px;
  color: inherit;
  text-decoration: none;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid transparent;
  transition: transform 180ms ease, background 180ms ease, border-color 180ms ease;
}

.nav-item:hover {
  transform: translateY(-1px);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(255, 255, 255, 0.08);
}

.nav-item strong {
  display: block;
  margin-bottom: 5px;
  font-size: 15px;
}

.nav-item span {
  display: block;
  color: rgba(245, 244, 236, 0.68);
  font-size: 13px;
  line-height: 1.5;
}

.nav-item-active {
  background: rgba(240, 212, 116, 0.13);
  border-color: rgba(240, 212, 116, 0.16);
}

.nav-icon {
  width: 18px;
  margin-top: 2px;
}

.sidebar-foot {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.05);
}

.sidebar-foot strong {
  display: block;
  font-size: 26px;
}

.sidebar-foot span {
  color: rgba(245, 244, 236, 0.7);
}

.processing-pulse {
  width: 12px;
  height: 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.26);
}

.processing-pulse-live {
  background: #f0d474;
  box-shadow: 0 0 0 10px rgba(240, 212, 116, 0.14);
}

.shell-main {
  min-width: 0;
  padding: 30px 34px 40px;
}

.shell-header {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-end;
  margin-bottom: 28px;
}

.shell-header h2 {
  margin: 0;
  font-size: clamp(1.8rem, 2vw, 2.6rem);
  line-height: 1.16;
}

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  width: 320px;
}

.shell-stage {
  min-width: 0;
}

@media (max-width: 1200px) {
  .app-shell {
    grid-template-columns: 1fr;
  }

  .shell-sidebar {
    position: static;
    height: auto;
    grid-template-rows: auto auto auto;
  }
}

@media (max-width: 860px) {
  .shell-main {
    padding: 20px 16px 28px;
  }

  .shell-header,
  .header-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .search-input {
    width: 100%;
  }
}
</style>
