<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>资料库</h1>
      </div>
      <span class="route-pill">/library</span>
    </header>

    <div class="toolbar library-toolbar">
      <div class="field grow">
        <input
          v-model="filters.keyword"
          class="toolbar-input"
          type="search"
          placeholder="搜索标题、作者、年份、关键词"
          @keyup.enter="applyFilters"
        />
      </div>

      <div class="field year-field">
        <input
          v-model="yearInput"
          class="toolbar-input"
          type="number"
          min="1900"
          max="2035"
          placeholder="年份"
          @keyup.enter="applyFilters"
        />
      </div>

      <div class="segmented">
        <button type="button" :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'">列表</button>
        <button type="button" :class="{ active: viewMode === 'grid' }" @click="viewMode = 'grid'">卡片</button>
      </div>

      <button class="app-btn secondary" type="button" @click="resetFilters">重置</button>
      <button class="app-btn secondary" type="button" @click="applyFilters">检索</button>
      <button class="app-btn" type="button" @click="openUploadDialog">上传</button>
    </div>

    <template v-if="viewMode === 'list'">
      <table v-if="papers.items.length > 0" class="app-table">
        <thead>
          <tr>
            <th class="title-head-cell" style="width: 34%;">标题</th>
            <th class="author-head-cell">作者</th>
            <th class="year-head-cell" style="width: 90px;">年份</th>
            <th class="keyword-head-cell">关键词</th>
            <th class="status-head-cell" style="width: 110px;">状态</th>
            <th class="action-head-cell" style="width: 170px;">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="paper in papers.items" :key="paper.id">
            <td class="title-cell">
              <button class="title-link" type="button" @click="goDetail(paper.id)">{{ paper.title }}</button>
              <div class="meta">{{ safeExcerpt(paper.aiSummary || paper.abstractText, 92) }}</div>
            </td>
            <td class="author-cell">{{ paper.authors || '作者待补充' }}</td>
            <td class="year-cell">{{ paper.publicationYear || '-' }}</td>
            <td class="keyword-cell">
              <div class="tags compact">
                <span v-for="keyword in (paper.keywords || []).slice(0, 3)" :key="keyword" class="tag-chip">
                  {{ keyword }}
                </span>
                <span v-if="(paper.keywords || []).length === 0" class="meta">暂无</span>
              </div>
            </td>
            <td class="status-cell">
              <span class="status-chip" :class="getParseStatusMeta(paper.parseStatus).className">
                {{ getParseStatusMeta(paper.parseStatus).label }}
              </span>
            </td>
            <td class="action-cell">
              <div class="row-actions">
                <button class="app-btn ghost" type="button" @click="goDetail(paper.id)">详情</button>
                <button class="app-btn ghost" type="button" @click="goReader(paper.id)">原文</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-else class="empty-card">还没有匹配到资料，试试换个关键词或者先上传 PDF。</div>
    </template>

    <div v-else-if="papers.items.length > 0" class="card-grid">
      <article v-for="paper in papers.items" :key="paper.id" class="paper-card">
        <div class="card-top">
          <span class="status-chip" :class="getParseStatusMeta(paper.parseStatus).className">
            {{ getParseStatusMeta(paper.parseStatus).label }}
          </span>
          <span class="meta">{{ paper.publicationYear || '年份未知' }}</span>
        </div>

        <h3>{{ paper.title }}</h3>
        <p class="meta">{{ paper.authors || '作者待补充' }}</p>
        <p class="card-summary">{{ safeExcerpt(paper.aiSummary || paper.abstractText, 110) }}</p>

        <div class="tags">
          <span v-for="keyword in (paper.keywords || []).slice(0, 4)" :key="keyword" class="tag-chip">{{ keyword }}</span>
        </div>

        <div class="card-foot">
          <button class="app-btn ghost" type="button" @click="goDetail(paper.id)">详情</button>
          <button class="app-btn ghost" type="button" @click="goReader(paper.id)">原文</button>
        </div>
      </article>
    </div>

    <div v-else class="empty-card">还没有匹配到资料，试试换个关键词或者先上传 PDF。</div>

    <div class="pagination-row">
      <span class="meta">共 {{ papers.totalItems }} 条资料</span>
      <el-pagination
        layout="prev, pager, next"
        :total="papers.totalItems"
        :page-size="papers.pageSize"
        :current-page="pageNumber"
        @current-change="handlePageChange"
      />
    </div>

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

const yearInput = ref(filters.year || '')
const viewMode = ref(route.query.view === 'grid' ? 'grid' : 'list')
const uploadDialogVisible = ref(route.query.upload === '1')

const pageNumber = computed(() => Number(route.query.page || 1))

watch(
  () => route.query,
  async (query) => {
    filters.keyword = typeof query.keyword === 'string' ? query.keyword : ''
    filters.year = query.year ? Number(query.year) : null
    yearInput.value = filters.year || ''
    viewMode.value = query.view === 'grid' ? 'grid' : 'list'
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
  filters.year = yearInput.value ? Number(yearInput.value) : null
  router.push({
    name: 'library',
    query: {
      keyword: filters.keyword.trim() || undefined,
      year: filters.year || undefined,
      page: 1,
      view: viewMode.value,
    },
  })
}

function resetFilters() {
  filters.keyword = ''
  filters.year = null
  yearInput.value = ''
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

function goReader(paperId) {
  router.push({ name: 'paper-reader', params: { paperId } })
}

function openUploadDialog() {
  uploadDialogVisible.value = true
  router.replace({
    name: 'library',
    query: {
      ...route.query,
      view: viewMode.value,
      upload: '1',
    },
  })
}

async function handleUploaded() {
  await fetchPapers()
}
</script>

<style scoped>
.library-toolbar {
  margin-bottom: 0;
}

.field {
  min-width: 180px;
}

.field.grow {
  flex: 1;
  min-width: 260px;
}

.year-field {
  max-width: 120px;
}

.title-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--text);
  text-align: left;
  font: inherit;
  font-weight: 700;
}

.title-link:hover {
  color: var(--primary);
}

.title-head-cell,
.title-cell {
  text-align: left;
  padding-left: 18px;
}

.author-head-cell,
.author-cell {
  text-align: left;
}

.year-head-cell,
.year-cell {
  text-align: left;
}

.keyword-head-cell,
.keyword-cell {
  text-align: left;
}

.status-head-cell,
.status-cell {
  text-align: center;
}

.action-head-cell,
.action-cell {
  text-align: center;
}

.author-cell,
.year-cell,
.status-cell,
.action-cell {
  vertical-align: middle;
}

.row-actions {
  display: flex;
  justify-content: center;
  gap: 6px;
}

.tags.compact {
  margin-top: 0;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.paper-card {
  min-height: 220px;
  padding: 13px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
  display: grid;
  gap: 8px;
}

.card-top,
.card-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.paper-card h3 {
  margin: 0;
  font-size: 15px;
  line-height: 1.45;
}

.card-summary {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
  font-size: 13px;
}

.card-foot {
  margin-top: auto;
  padding-top: 10px;
  border-top: 1px solid var(--line);
}

.pagination-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

@media (max-width: 1160px) {
  .card-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 840px) {
  .pagination-row {
    flex-direction: column;
    align-items: stretch;
  }

  .card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
