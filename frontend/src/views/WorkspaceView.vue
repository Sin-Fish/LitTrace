<template>
  <main class="workspace-page">
    <section class="hero-panel">
      <div class="hero-copy">
        <p class="eyebrow">AIReader MVP</p>
        <h1>从论文文件到可检索、可关联、可问答的结构化文献库</h1>
        <p class="hero-description">
          当前版本围绕方案书的 MVP 边界实现：批量上传、自动摘要、显式引用图谱、证据驱动问答，以及解析任务管理。
        </p>
      </div>
      <div class="metric-grid">
        <article class="metric-card">
          <span>当前页论文</span>
          <strong>{{ papers.totalItems }}</strong>
        </article>
        <article class="metric-card">
          <span>解析中任务</span>
          <strong>{{ processingTaskCount }}</strong>
        </article>
        <article class="metric-card">
          <span>当前引用边</span>
          <strong>{{ currentRelationCount }}</strong>
        </article>
        <article class="metric-card">
          <span>当前切片数</span>
          <strong>{{ selectedPaper?.chunkCount || 0 }}</strong>
        </article>
      </div>
    </section>

    <PaperUploadPanel ref="uploadPanelRef" :uploading="loading.upload" @submit="handleUpload" />

    <section class="content-grid">
      <PaperListTable
        :papers="papers.items"
        :loading="loading.papers"
        :selected-paper-id="selectedPaperId"
        :total-items="papers.totalItems"
        :page-number="papers.pageNumber"
        :page-size="papers.pageSize"
        @search="handleSearch"
        @select-paper="selectPaper"
        @change-page="handlePageChange"
      />

      <div class="detail-stack">
        <PaperDetailPanel :paper="selectedPaper" :saving="loading.savePaper" @save="handleSavePaper" />
        <PaperGraphPanel :graph="graph" />
        <PaperQaPanel :paper="selectedPaper" :answer="qaResult" :loading="loading.qa" @submit="handleAskQuestion" />
      </div>
    </section>

    <TaskBoard
      :tasks="tasks"
      :loading="loading.tasks"
      :retrying-task-id="retryingTaskId"
      @refresh="fetchTasks"
      @retry="handleRetryTask"
    />
  </main>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'

import TaskBoard from '@/components/admin/TaskBoard.vue'
import PaperDetailPanel from '@/components/papers/PaperDetailPanel.vue'
import PaperGraphPanel from '@/components/papers/PaperGraphPanel.vue'
import PaperListTable from '@/components/papers/PaperListTable.vue'
import PaperQaPanel from '@/components/papers/PaperQaPanel.vue'
import PaperUploadPanel from '@/components/papers/PaperUploadPanel.vue'
import {
  askQuestion,
  getPaperDetail,
  getPaperGraph,
  listPapers,
  listTasks,
  retryTask,
  updatePaper,
  uploadPapers,
} from '@/api/papers'

const uploadPanelRef = ref(null)
const selectedPaperId = ref(null)
const selectedPaper = ref(null)
const graph = ref(null)
const qaResult = ref(null)
const retryingTaskId = ref(null)

const filters = reactive({
  keyword: undefined,
  year: undefined,
})

const papers = reactive({
  items: [],
  totalItems: 0,
  totalPages: 0,
  pageNumber: 0,
  pageSize: 12,
})

const tasks = ref([])

const loading = reactive({
  upload: false,
  papers: false,
  detail: false,
  tasks: false,
  qa: false,
  savePaper: false,
})

const processingTaskCount = computed(() =>
  tasks.value.filter((task) => task.status === 'PENDING' || task.status === 'PROCESSING').length,
)

const currentRelationCount = computed(() => {
  if (!selectedPaper.value) {
    return 0
  }
  return selectedPaper.value.outboundCitationCount + selectedPaper.value.inboundCitationCount
})

let pollerId = null

onMounted(async () => {
  await Promise.all([fetchPapers(), fetchTasks()])
  pollerId = window.setInterval(async () => {
    if (processingTaskCount.value === 0 && selectedPaper.value?.parseStatus !== 'PROCESSING') {
      return
    }
    await Promise.allSettled([fetchTasks(), selectedPaperId.value ? refreshSelectedPaper() : Promise.resolve()])
  }, 12000)
})

onBeforeUnmount(() => {
  if (pollerId) {
    window.clearInterval(pollerId)
  }
})

async function fetchPapers() {
  loading.papers = true
  try {
    const response = await listPapers({
      keyword: filters.keyword,
      year: filters.year,
      page: papers.pageNumber,
      size: papers.pageSize,
    })
    papers.items = response.items
    papers.totalItems = response.totalItems
    papers.totalPages = response.totalPages
    papers.pageNumber = response.pageNumber
    papers.pageSize = response.pageSize

    if (!selectedPaperId.value && response.items.length > 0) {
      await selectPaper(response.items[0].id)
    }
  } finally {
    loading.papers = false
  }
}

async function fetchTasks() {
  loading.tasks = true
  try {
    const response = await listTasks({ page: 0, size: 20 })
    tasks.value = response.items
  } finally {
    loading.tasks = false
  }
}

async function refreshSelectedPaper() {
  if (!selectedPaperId.value) {
    return
  }
  await Promise.all([fetchPaperDetail(selectedPaperId.value), fetchGraph(selectedPaperId.value)])
}

async function selectPaper(paperId) {
  selectedPaperId.value = paperId
  qaResult.value = null
  await Promise.all([fetchPaperDetail(paperId), fetchGraph(paperId)])
}

async function fetchPaperDetail(paperId) {
  loading.detail = true
  try {
    selectedPaper.value = await getPaperDetail(paperId)
  } finally {
    loading.detail = false
  }
}

async function fetchGraph(paperId) {
  graph.value = await getPaperGraph(paperId)
}

async function handleSearch(nextFilters) {
  filters.keyword = nextFilters.keyword
  filters.year = nextFilters.year
  papers.pageNumber = 0
  await fetchPapers()
}

async function handlePageChange(nextPageNumber) {
  papers.pageNumber = nextPageNumber
  await fetchPapers()
}

async function handleUpload(files) {
  loading.upload = true
  try {
    const response = await uploadPapers(files)
    ElMessage.success(`已创建 ${response.uploadedCount} 个解析任务`)
    uploadPanelRef.value?.clearFiles()
    await Promise.all([fetchPapers(), fetchTasks()])
    if (response.paperIds.length > 0) {
      await selectPaper(response.paperIds[0])
    }
  } finally {
    loading.upload = false
  }
}

async function handleSavePaper(payload) {
  if (!selectedPaperId.value) {
    return
  }
  loading.savePaper = true
  try {
    selectedPaper.value = await updatePaper(selectedPaperId.value, payload)
    await Promise.all([fetchPapers(), fetchGraph(selectedPaperId.value)])
    ElMessage.success('论文元数据已更新')
  } finally {
    loading.savePaper = false
  }
}

async function handleAskQuestion(payload) {
  if (!selectedPaperId.value && payload.scope !== 'ENTIRE_LIBRARY') {
    ElMessage.warning('请先选择一篇论文')
    return
  }
  loading.qa = true
  try {
    qaResult.value = await askQuestion({
      paperId: payload.scope === 'ENTIRE_LIBRARY' ? selectedPaperId.value : selectedPaperId.value,
      scope: payload.scope,
      question: payload.question,
    })
  } finally {
    loading.qa = false
  }
}

async function handleRetryTask(taskId) {
  retryingTaskId.value = taskId
  try {
    await retryTask(taskId)
    ElMessage.success('任务已重新入队')
    await Promise.all([fetchTasks(), selectedPaperId.value ? refreshSelectedPaper() : Promise.resolve()])
  } finally {
    retryingTaskId.value = null
  }
}
</script>

<style scoped>
.workspace-page {
  width: min(1440px, calc(100vw - 32px));
  margin: 0 auto;
  padding: 32px 0 56px;
  display: grid;
  gap: 24px;
}

.hero-panel {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(360px, 0.9fr);
  gap: 24px;
  padding: 36px;
  border-radius: 32px;
  background:
    radial-gradient(circle at top right, rgba(240, 212, 116, 0.25), transparent 28%),
    linear-gradient(135deg, rgba(37, 58, 46, 0.96), rgba(74, 97, 70, 0.94));
  color: #f7f8f3;
  box-shadow: 0 24px 70px rgba(20, 36, 28, 0.18);
}

.hero-copy h1 {
  font-size: clamp(2rem, 3vw, 3.3rem);
  line-height: 1.16;
  margin-bottom: 14px;
}

.hero-description {
  max-width: 700px;
  line-height: 1.8;
  color: rgba(247, 248, 243, 0.78);
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.metric-card {
  padding: 22px;
  border-radius: 24px;
  background: rgba(250, 250, 244, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(10px);
}

.metric-card span {
  display: block;
  color: rgba(247, 248, 243, 0.7);
  margin-bottom: 8px;
}

.metric-card strong {
  font-size: 34px;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.detail-stack {
  display: grid;
  gap: 24px;
}

@media (max-width: 1180px) {
  .hero-panel,
  .content-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .workspace-page {
    width: min(100vw - 20px, 1440px);
    padding-top: 20px;
  }

  .hero-panel {
    padding: 24px;
  }

  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>
