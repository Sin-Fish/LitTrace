<template>
  <div class="page-stack">
    <section class="library-hero">
      <div>
        <p class="eyebrow">Repository</p>
        <h3>先看资料库，再进入单篇资料的阅读与分析。</h3>
        <p>
          资料库负责承接浏览、筛选、上传与详情跳转。上传不会把你带离主流程，而是通过一个独立的上传流程层展示处理队列。
        </p>
      </div>
      <div class="library-metrics">
        <article class="metric-card">
          <span>资料总数</span>
          <strong>{{ papers.totalItems }}</strong>
        </article>
        <article class="metric-card">
          <span>当前页</span>
          <strong>{{ pageNumber }}</strong>
        </article>
      </div>
    </section>

    <section class="filter-card">
      <div class="filter-header">
        <div>
          <p class="eyebrow">Filter</p>
          <h3>检索资料</h3>
        </div>
        <div class="filter-actions">
          <el-radio-group v-model="viewMode" size="small">
            <el-radio-button label="grid">卡片</el-radio-button>
            <el-radio-button label="list">列表</el-radio-button>
          </el-radio-group>
          <el-button type="primary" @click="openUploadDialog">上传资料</el-button>
        </div>
      </div>

      <div class="filter-form">
        <el-input
          v-model="filters.keyword"
          clearable
          placeholder="搜索标题、作者、摘要关键词"
          @keyup.enter="applyFilters"
        />
        <el-input-number v-model="filters.year" :min="1990" :max="2035" :controls="false" placeholder="年份" />
        <el-button plain @click="resetFilters">重置</el-button>
        <el-button type="primary" @click="applyFilters">开始检索</el-button>
      </div>
    </section>

    <section v-if="viewMode === 'grid'" class="paper-grid">
      <button v-for="paper in papers.items" :key="paper.id" class="paper-card" @click="goDetail(paper.id)">
        <div class="paper-card-top">
          <el-tag :type="getParseStatusMeta(paper.parseStatus).type" round>
            {{ getParseStatusMeta(paper.parseStatus).label }}
          </el-tag>
          <span>{{ paper.publicationYear || '年份未知' }}</span>
        </div>
        <strong>{{ paper.title }}</strong>
        <p>{{ paper.authors || '作者待补充' }}</p>
        <p class="paper-summary">{{ safeExcerpt(paper.aiSummary || '当前资料还没有结构化摘要。', 120) }}</p>
        <div class="keyword-row">
          <span v-for="keyword in paper.keywords.slice(0, 4)" :key="keyword" class="keyword-pill">{{ keyword }}</span>
        </div>
      </button>
      <el-empty v-if="papers.items.length === 0" description="还没有匹配到资料，试试换个关键词或者先上传 PDF。" />
    </section>

    <section v-else class="paper-list-card">
      <div v-for="paper in papers.items" :key="paper.id" class="paper-list-row" @click="goDetail(paper.id)">
        <div class="paper-list-main">
          <strong>{{ paper.title }}</strong>
          <p>{{ paper.authors || '作者待补充' }}</p>
          <p>{{ safeExcerpt(paper.aiSummary || '当前资料还没有结构化摘要。', 150) }}</p>
        </div>
        <div class="paper-list-side">
          <el-tag :type="getParseStatusMeta(paper.parseStatus).type" round>
            {{ getParseStatusMeta(paper.parseStatus).label }}
          </el-tag>
          <span>{{ paper.publicationYear || '未知年份' }}</span>
        </div>
      </div>
      <el-empty v-if="papers.items.length === 0" description="还没有匹配到资料，试试换个关键词或者先上传 PDF。" />
    </section>

    <section class="pagination-card">
      <span>共 {{ papers.totalItems }} 条资料</span>
      <el-pagination
        layout="prev, pager, next"
        :total="papers.totalItems"
        :page-size="papers.pageSize"
        :current-page="pageNumber"
        @current-change="handlePageChange"
      />
    </section>

    <UploadFlowDialog v-model="uploadDialogVisible" @uploaded="handleUploaded" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import UploadFlowDialog from '@/components/papers/UploadFlowDialog.vue'
import { listPapers } from '@/api/papers'
import { getParseStatusMeta, safeExcerpt } from '@/utils/papers'

const route = useRoute()
const router = useRouter()

const papers = ref({
  items: [],
  totalItems: 0,
  totalPages: 0,
  pageNumber: 0,
  pageSize: 12,
})

const filters = reactive({
  keyword: typeof route.query.keyword === 'string' ? route.query.keyword : '',
  year: route.query.year ? Number(route.query.year) : null,
})

const viewMode = ref(route.query.view === 'list' ? 'list' : 'grid')
const uploadDialogVisible = ref(route.query.upload === '1')

const pageNumber = computed(() => Number(route.query.page || 1))

watch(
  () => route.query,
  async (query) => {
    filters.keyword = typeof query.keyword === 'string' ? query.keyword : ''
    filters.year = query.year ? Number(query.year) : null
    viewMode.value = query.view === 'list' ? 'list' : 'grid'
    uploadDialogVisible.value = query.upload === '1'
    await fetchPapers()
  },
)

watch(uploadDialogVisible, (visible) => {
  if (!visible && route.query.upload) {
    const nextQuery = { ...route.query }
    delete nextQuery.upload
    router.replace({ name: 'library', query: nextQuery })
  }
})

watch(viewMode, (value) => {
  router.replace({
    name: 'library',
    query: {
      ...route.query,
      view: value,
    },
  })
})

onMounted(fetchPapers)

async function fetchPapers() {
  papers.value = await listPapers({
    keyword: filters.keyword || undefined,
    year: filters.year || undefined,
    page: pageNumber.value - 1,
    size: 12,
  })
}

function applyFilters() {
  router.push({
    name: 'library',
    query: {
      keyword: filters.keyword?.trim() || undefined,
      year: filters.year || undefined,
      page: 1,
      view: viewMode.value,
    },
  })
}

function resetFilters() {
  filters.keyword = ''
  filters.year = null
  router.push({
    name: 'library',
    query: {
      view: viewMode.value,
      page: 1,
    },
  })
}

function handlePageChange(nextPage) {
  router.push({
    name: 'library',
    query: {
      ...route.query,
      page: nextPage,
    },
  })
}

function goDetail(paperId) {
  router.push({ name: 'paper-detail', params: { paperId } })
}

function openUploadDialog() {
  uploadDialogVisible.value = true
  router.replace({
    name: 'library',
    query: {
      ...route.query,
      upload: '1',
    },
  })
}

async function handleUploaded() {
  await fetchPapers()
}
</script>

<style scoped>
.page-stack {
  display: grid;
  gap: 22px;
}

.library-hero,
.filter-card,
.paper-list-card,
.pagination-card {
  padding: 24px;
  border-radius: 28px;
  background: rgba(255, 252, 246, 0.86);
  border: 1px solid rgba(44, 82, 65, 0.08);
  box-shadow: 0 18px 38px rgba(44, 82, 65, 0.07);
}

.library-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) 260px;
  gap: 24px;
}

.library-hero h3,
.filter-header h3 {
  margin: 0;
  font-size: 1.45rem;
}

.library-hero p:last-of-type {
  margin: 12px 0 0;
  color: var(--muted-text);
  line-height: 1.75;
}

.library-metrics {
  display: grid;
  gap: 12px;
}

.metric-card {
  padding: 18px;
  border-radius: 22px;
  background: linear-gradient(180deg, rgba(246, 242, 232, 0.92), rgba(234, 241, 231, 0.9));
}

.metric-card span {
  display: block;
  margin-bottom: 8px;
  color: var(--muted-text);
}

.metric-card strong {
  font-size: 30px;
}

.filter-header,
.pagination-card {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.filter-actions,
.filter-form {
  display: flex;
  gap: 12px;
  align-items: center;
}

.filter-form :deep(.el-input) {
  flex: 1;
}

.paper-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.paper-card,
.paper-list-row {
  width: 100%;
  text-align: left;
  padding: 20px;
  border-radius: 24px;
  border: 1px solid rgba(44, 82, 65, 0.08);
  background: rgba(255, 255, 255, 0.8);
  cursor: pointer;
  transition: transform 180ms ease, border-color 180ms ease, box-shadow 180ms ease;
}

.paper-card:hover,
.paper-list-row:hover {
  transform: translateY(-1px);
  border-color: rgba(53, 91, 70, 0.18);
  box-shadow: 0 18px 32px rgba(44, 82, 65, 0.08);
}

.paper-card-top,
.paper-list-side {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  color: var(--muted-text);
  font-size: 13px;
}

.paper-card strong,
.paper-list-main strong {
  display: block;
  margin: 14px 0 10px;
  font-size: 1.05rem;
  line-height: 1.45;
}

.paper-card p,
.paper-list-main p {
  margin: 0;
  color: var(--muted-text);
  line-height: 1.7;
}

.paper-summary {
  margin-top: 12px !important;
}

.keyword-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 16px;
}

.keyword-pill {
  padding: 7px 10px;
  border-radius: 999px;
  background: rgba(53, 91, 70, 0.08);
  color: var(--accent);
  font-size: 12px;
}

.paper-list-card {
  display: grid;
  gap: 12px;
}

.paper-list-row {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
}

.paper-list-main {
  min-width: 0;
}

.paper-list-side {
  flex-direction: column;
  align-items: flex-end;
}

@media (max-width: 1180px) {
  .paper-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .library-hero,
  .filter-header,
  .filter-actions,
  .filter-form,
  .paper-list-row,
  .pagination-card {
    grid-template-columns: 1fr;
    flex-direction: column;
    align-items: stretch;
  }

  .paper-grid {
    grid-template-columns: 1fr;
  }

  .paper-list-side {
    align-items: flex-start;
  }
}
</style>
