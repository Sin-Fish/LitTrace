<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>首页</h1>
        <p class="desc">
          管理 PDF、解析引用关系，并基于原文进行问答。这里不是宣传页，而是进入阅读和处理任务的工作台。
        </p>
      </div>
      <span class="route-pill">/home</span>
    </header>

    <div class="home-grid">
      <div class="column-grid">
        <section class="workbench">
          <div class="workbench-title">
            <div>
              <h1>学术资料库</h1>
              <p class="desc">
                最近阅读、上传状态、待处理资料集中在这里。真正的操作入口仍然是资料库和详情页。
              </p>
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
              <div class="metric-label">解析完成</div>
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
          </div>

          <div v-if="homeTasks.length > 0" class="list">
            <div v-for="task in homeTasks" :key="task.id" class="item">
              <div>
                <div class="title">{{ task.paperTitle || '待生成资料记录' }}</div>
                <div class="meta">
                  {{ task.errorMessage || `${formatDateTime(task.createdAt)} · 等待或执行解析任务` }}
                </div>
              </div>
              <span class="status-chip" :class="getTaskStatusMeta(task.status).className">
                {{ getTaskStatusMeta(task.status).label }}
              </span>
            </div>
          </div>

          <div v-else class="empty-card">暂无处理任务。</div>
        </section>
      </div>

      <aside class="column-grid">
        <section class="panel">
          <div class="panel-head">
            <div>
              <h2>可能相关</h2>
              <small>占位</small>
            </div>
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

        <section class="panel pad">
          <h2>推荐接口预留</h2>
          <p class="desc">
            首页只需要聚合接口：最近资料、最近任务、统计信息。推荐接口可以先返回空数组，前端显示空状态即可。
          </p>
          <div class="tags">
            <span class="tag-chip primary">/api/home</span>
            <span class="tag-chip primary">/api/tasks/recent</span>
            <span class="tag-chip primary">/api/recommendations</span>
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
        kind: '占位推荐',
        source: '基于资料库主题',
        title: '上传几篇论文后，这里会出现相关论文与图书推荐',
        reason: '当前推荐栏先占位，后续可接关键词画像、主题聚类或外部检索结果。',
      },
    ]
  }

  return topKeywords.map((keyword, index) => ({
    kind: index % 2 === 0 ? '推荐论文' : '推荐图书',
    source: `资料库关键词 · ${keyword}`,
    title: index % 2 === 0 ? `继续扩展 "${keyword}" 方向的相关论文` : `围绕 "${keyword}" 补一条方法论或综述阅读线`,
    reason: `当前资料库已经出现 "${keyword}" 主题，后续可以按该主题生成更精细的推荐结果。`,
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
