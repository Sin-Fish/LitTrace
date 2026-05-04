<template>
  <div class="page-stack">
    <section class="hero-card">
      <div class="hero-copy">
        <p class="eyebrow">Overview</p>
        <h3>先从主页分发功能，再回到资料本身。</h3>
        <p>
          首页负责把资料库、上传入口、处理队列和推荐发现组织成一条清晰的主流程。你可以先进入资料库，也可以从这里直接发起上传。
        </p>
        <div class="hero-actions">
          <el-button type="primary" @click="goLibrary">进入资料库</el-button>
          <el-button plain @click="openUploadFlow">上传资料</el-button>
        </div>
      </div>

      <div class="hero-metrics">
        <article class="metric-card">
          <span>资料总数</span>
          <strong>{{ papers.totalItems }}</strong>
        </article>
        <article class="metric-card">
          <span>近期已完成</span>
          <strong>{{ readyPaperCount }}</strong>
        </article>
        <article class="metric-card">
          <span>处理中任务</span>
          <strong>{{ taskCounts.processing }}</strong>
        </article>
        <article class="metric-card">
          <span>失败任务</span>
          <strong>{{ taskCounts.failed }}</strong>
        </article>
      </div>
    </section>

    <section class="panel-grid">
      <article class="panel-card action-panel">
        <div class="section-heading">
          <div>
            <p class="eyebrow">Flow Entry</p>
            <h3>功能入口</h3>
          </div>
        </div>
        <div class="action-grid">
          <button class="action-tile" @click="goLibrary">
            <strong>资料库</strong>
            <span>浏览资料、筛选关键词、打开详情页。</span>
          </button>
          <button class="action-tile" @click="openUploadFlow">
            <strong>上传资料</strong>
            <span>批量导入 PDF，创建解析任务并查看队列。</span>
          </button>
          <button class="action-tile" @click="goTasks">
            <strong>处理队列</strong>
            <span>查看排队、处理中、成功和失败任务。</span>
          </button>
          <button class="action-tile" @click="goDiscover">
            <strong>推荐发现</strong>
            <span>基于资料库主题生成推荐占位。</span>
          </button>
        </div>
      </article>

      <article class="panel-card">
        <div class="section-heading">
          <div>
            <p class="eyebrow">Recent Papers</p>
            <h3>最近资料</h3>
          </div>
          <el-button text @click="goLibrary">查看全部</el-button>
        </div>
        <div class="paper-list">
          <button
            v-for="paper in recentPapers"
            :key="paper.id"
            class="paper-row"
            @click="goPaperDetail(paper.id)"
          >
            <div>
              <strong>{{ paper.title }}</strong>
              <p>{{ safeExcerpt(paper.aiSummary || paper.authors, 90) }}</p>
            </div>
            <el-tag :type="getParseStatusMeta(paper.parseStatus).type" round>
              {{ getParseStatusMeta(paper.parseStatus).label }}
            </el-tag>
          </button>
          <el-empty v-if="recentPapers.length === 0" description="还没有资料，先上传一批 PDF。" />
        </div>
      </article>
    </section>

    <section class="panel-grid">
      <article class="panel-card">
        <div class="section-heading">
          <div>
            <p class="eyebrow">Queue</p>
            <h3>处理动态</h3>
          </div>
          <el-button text @click="goTasks">进入处理队列</el-button>
        </div>
        <div class="task-list">
          <div v-for="task in recentTasks" :key="task.id" class="task-item">
            <div>
              <strong>{{ task.paperTitle }}</strong>
              <p>{{ formatDateTime(task.createdAt) }}</p>
            </div>
            <el-tag :type="getTaskStatusMeta(task.status).type" round>
              {{ getTaskStatusMeta(task.status).label }}
            </el-tag>
          </div>
          <el-empty v-if="recentTasks.length === 0" description="暂无处理任务。" />
        </div>
      </article>

      <article class="panel-card recommendation-panel">
        <div class="section-heading">
          <div>
            <p class="eyebrow">Placeholder</p>
            <h3>推荐栏</h3>
          </div>
          <span class="placeholder-note">后续可接入真实推荐服务</span>
        </div>
        <div class="recommendation-list">
          <article v-for="item in recommendationCards" :key="item.title" class="recommendation-card">
            <div class="recommendation-top">
              <el-tag size="small" effect="plain" round>{{ item.kind }}</el-tag>
              <span>{{ item.source }}</span>
            </div>
            <strong>{{ item.title }}</strong>
            <p>{{ item.reason }}</p>
          </article>
        </div>
      </article>
    </section>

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
  safeExcerpt,
  summarizeTaskCounts,
} from '@/utils/papers'

const router = useRouter()

const uploadDialogVisible = ref(false)
const papers = ref({
  items: [],
  totalItems: 0,
  totalPages: 0,
  pageNumber: 0,
  pageSize: 8,
})
const tasks = ref([])

const recentPapers = computed(() => papers.value.items.slice(0, 5))
const recentTasks = computed(() => tasks.value.slice(0, 6))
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
    title: index % 2 === 0 ? `继续扩展 "${keyword}" 方向的相关论文` : `补一本文献导读或研究方法相关书籍`,
    reason: `当前资料库已经出现 "${keyword}" 主题，后续可以按该主题生成更精细的推荐结果。`,
  }))
})

onMounted(async () => {
  await Promise.all([fetchPapers(), fetchTasks()])
})

async function fetchPapers() {
  papers.value = await listPapers({ page: 0, size: 8 })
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
.page-stack {
  display: grid;
  gap: 22px;
}

.hero-card,
.panel-card {
  border-radius: 30px;
  border: 1px solid rgba(44, 82, 65, 0.08);
  background: rgba(255, 252, 246, 0.86);
  box-shadow: 0 18px 40px rgba(44, 82, 65, 0.08);
}

.hero-card {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(320px, 0.85fr);
  gap: 24px;
  padding: 30px;
}

.hero-copy h3 {
  margin: 0;
  font-size: clamp(1.8rem, 2.2vw, 2.5rem);
  line-height: 1.14;
}

.hero-copy p:last-of-type {
  margin: 14px 0 0;
  color: var(--muted-text);
  line-height: 1.8;
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}

.hero-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.metric-card,
.recommendation-card {
  padding: 18px;
  border-radius: 22px;
  background: linear-gradient(180deg, rgba(246, 242, 232, 0.92), rgba(234, 241, 231, 0.9));
  border: 1px solid rgba(44, 82, 65, 0.08);
}

.metric-card span {
  display: block;
  margin-bottom: 10px;
  color: var(--muted-text);
}

.metric-card strong {
  font-size: 34px;
}

.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 22px;
}

.panel-card {
  padding: 24px;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 18px;
}

.section-heading h3 {
  margin: 0;
  font-size: 1.3rem;
}

.action-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.action-tile,
.paper-row {
  width: 100%;
  text-align: left;
  border: 1px solid rgba(44, 82, 65, 0.09);
  background: rgba(255, 255, 255, 0.72);
  border-radius: 22px;
  padding: 18px;
  cursor: pointer;
  transition: transform 180ms ease, border-color 180ms ease, box-shadow 180ms ease;
}

.action-tile:hover,
.paper-row:hover {
  transform: translateY(-1px);
  border-color: rgba(53, 91, 70, 0.18);
  box-shadow: 0 14px 26px rgba(44, 82, 65, 0.08);
}

.action-tile strong,
.paper-row strong,
.task-item strong,
.recommendation-card strong {
  display: block;
  margin-bottom: 8px;
  font-size: 1rem;
}

.action-tile span,
.paper-row p,
.task-item p,
.recommendation-card p,
.placeholder-note {
  color: var(--muted-text);
  line-height: 1.65;
}

.paper-list,
.task-list,
.recommendation-list {
  display: grid;
  gap: 12px;
}

.paper-row {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
}

.task-item {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  padding: 16px 18px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(44, 82, 65, 0.08);
}

.recommendation-top {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-bottom: 14px;
  color: var(--muted-text);
  font-size: 13px;
}

@media (max-width: 1100px) {
  .hero-card,
  .panel-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .hero-card,
  .panel-card {
    padding: 20px;
  }

  .hero-metrics,
  .action-grid {
    grid-template-columns: 1fr;
  }

  .hero-actions,
  .paper-row,
  .task-item {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
