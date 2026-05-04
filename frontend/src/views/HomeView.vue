<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>首页</h1>
      </div>
      <span class="route-pill">/home</span>
    </header>

    <div class="home-grid">
      <div class="column-grid">
        <section class="workbench">
          <div class="workbench-title">
            <div>
              <h1>学术资料库</h1>
            </div>

            <div class="quick-actions">
              <button class="app-btn" type="button" @click="openUploadFlow">上传 PDF</button>
              <button class="app-btn secondary" type="button" @click="goLibrary">进入资料库</button>
              <button class="app-btn secondary" type="button" @click="goWorkbench">进入工作台</button>
              <button class="app-btn secondary" type="button" @click="goTasks">查看队列</button>
            </div>
          </div>

          <div class="metric-row">
            <div class="metric">
              <div class="metric-value">{{ papers.totalItems }}</div>
              <div class="metric-label">资料总数</div>
            </div>
            <div class="metric">
              <div class="metric-value">{{ readyPaperCount }}</div>
              <div class="metric-label">已完成</div>
            </div>
            <div class="metric">
              <div class="metric-value">{{ taskCounts.processing }}</div>
              <div class="metric-label">处理中</div>
            </div>
            <div class="metric">
              <div class="metric-value">{{ taskCounts.failed }}</div>
              <div class="metric-label">失败任务</div>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <h2>最近阅读</h2>
            <button class="app-btn ghost" type="button" @click="goLibrary">全部资料</button>
          </div>

          <div v-if="recentPapers.length > 0" class="list">
            <button
              v-for="paper in recentPapers"
              :key="paper.id"
              class="item item-button"
              type="button"
              @click="goPaperDetail(paper.id)"
            >
              <div>
                <div class="title">{{ paper.title }}</div>
                <div class="meta">{{ paper.authors || '作者待补充' }}</div>
              </div>
              <span class="status-chip" :class="getParseStatusMeta(paper.parseStatus).className">
                {{ getParseStatusMeta(paper.parseStatus).label }}
              </span>
            </button>
          </div>

          <div v-else class="empty-card">还没有资料，先上传一批 PDF。</div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <h2>待处理</h2>
              <small>最近上传与失败任务</small>
            </div>
            <button class="app-btn ghost" type="button" @click="goTasks">打开队列</button>
          </div>

          <div v-if="homeTasks.length > 0" class="list">
            <div v-for="task in homeTasks" :key="task.id" class="item">
              <div>
                <div class="title">{{ task.paperTitle || '待创建资料' }}</div>
                <div class="meta">
                  {{ task.errorMessage || `${formatDateTime(task.createdAt)} · 等待或执行解析任务` }}
                </div>
              </div>
              <span class="status-chip" :class="getTaskStatusMeta(task.status).className">
                {{ getTaskStatusMeta(task.status).label }}
              </span>
            </div>
          </div>

          <div v-else class="empty-card">当前没有待处理任务。</div>
        </section>
      </div>

      <aside class="column-grid">
        <section class="panel">
          <div class="panel-head">
            <div>
              <h2>推荐发现</h2>
              <small>根据资料库主题整理</small>
            </div>
            <button class="app-btn ghost" type="button" @click="goDiscover">查看全部</button>
          </div>

          <div class="recommendation-list">
            <article v-for="item in recommendationCards" :key="item.title" class="recommendation-card">
              <div class="recommendation-top">
                <span class="tag-chip primary">{{ item.kind }}</span>
                <span class="recommendation-source">{{ item.source }}</span>
              </div>
              <h3>{{ item.title }}</h3>
              <p>{{ item.reason }}</p>
            </article>
          </div>
        </section>
      </aside>
    </div>

    <UploadFlowDialog v-model="uploadDialogVisible" @uploaded="handleUploaded" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import UploadFlowDialog from '@/components/papers/UploadFlowDialog.vue'
import { listPapers, listTasks } from '@/api/papers'
import {
  formatDateTime,
  getParseStatusMeta,
  getTaskStatusMeta,
  summarizeTaskCounts,
} from '@/utils/papers'

const router = useRouter()

const uploadDialogVisible = ref(false)
const papers = ref({
  items: [],
  totalItems: 0,
  totalPages: 0,
  pageNumber: 0,
  pageSize: 24,
})
const tasks = ref([])

const recentPapers = computed(() => papers.value.items.slice(0, 5))
const homeTasks = computed(() => {
  const prioritized = tasks.value.filter((task) => task.status !== 'SUCCESS')
  return prioritized.slice(0, 4)
})
const readyPaperCount = computed(() => papers.value.items.filter((paper) => paper.parseStatus === 'READY').length)
const taskCounts = computed(() => summarizeTaskCounts(tasks.value))

const recommendationCards = computed(() => {
  const keywords = recentPapers.value.flatMap((paper) => paper.keywords || []).filter(Boolean)
  const topKeywords = [...new Set(keywords)].slice(0, 3)

  if (topKeywords.length === 0) {
    return [
      {
        kind: '推荐',
        source: '资料库',
        title: '上传资料后生成推荐内容',
        reason: '这里会根据你的资料主题展示相关论文与书目。',
      },
    ]
  }

  return topKeywords.map((keyword, index) => ({
    kind: index % 2 === 0 ? '论文' : '书目',
    source: `主题 · ${keyword}`,
    title: index % 2 === 0 ? `与 ${keyword} 相关的延伸阅读` : `围绕 ${keyword} 的补充书单`,
    reason: '结合当前资料库的主题整理。',
  }))
})

onMounted(async () => {
  await Promise.all([fetchPapers(), fetchTasks()])
})

async function fetchPapers() {
  papers.value = await listPapers({ page: 0, size: 24 })
}

async function fetchTasks() {
  const response = await listTasks({ page: 0, size: 12 })
  tasks.value = response.items
}

function goLibrary() {
  router.push({ name: 'library' })
}

function goTasks() {
  router.push({ name: 'tasks' })
}

function goWorkbench() {
  router.push({ name: 'workbench' })
}

function goDiscover() {
  router.push({ name: 'discover' })
}

function goPaperDetail(paperId) {
  router.push({ name: 'paper-detail', params: { paperId } })
}

function openUploadFlow() {
  uploadDialogVisible.value = true
}

async function handleUploaded() {
  await Promise.all([fetchPapers(), fetchTasks()])
}
</script>

<style scoped>
.home-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  align-items: start;
  gap: 14px;
}

.column-grid {
  display: grid;
  gap: 14px;
}

.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.recommendation-list {
  display: grid;
  gap: 10px;
  padding: 14px;
}

.recommendation-card {
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
}

.recommendation-card h3 {
  margin-bottom: 6px;
  font-size: 14px;
}

.recommendation-card p {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
  font-size: 13px;
}

.recommendation-top {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: center;
  margin-bottom: 10px;
}

.recommendation-source {
  color: var(--muted);
  font-size: 12px;
}

@media (max-width: 1160px) {
  .home-grid {
    grid-template-columns: 1fr;
  }
}
</style>
