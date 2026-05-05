<template>
  <section class="surface-card">
    <div class="panel-header">
      <div>
        <p class="eyebrow">Library</p>
        <h2>论文库</h2>
      </div>
      <div class="filter-bar">
        <el-input v-model="filters.keyword" placeholder="标题 / 作者 / 摘要关键词" clearable @keyup.enter="submitSearch" />
        <el-input-number v-model="filters.year" :min="1990" :max="2035" :controls="false" placeholder="年份" />
        <el-button type="primary" @click="submitSearch">检索</el-button>
      </div>
    </div>

    <el-table
      :data="papers"
      :loading="loading"
      height="520"
      empty-text="还没有论文，先上传一批 PDF 吧"
      @row-click="handleRowClick"
      :row-class-name="tableRowClassName"
    >
      <el-table-column prop="title" label="标题" min-width="260" show-overflow-tooltip />
      <el-table-column prop="authors" label="作者" min-width="170" show-overflow-tooltip />
      <el-table-column prop="publicationYear" label="年份" width="90" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusTypeMap[row.parseStatus] || 'info'" round>
            {{ statusLabelMap[row.parseStatus] || row.parseStatus }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="aiSummary" label="阅读摘要" min-width="280" show-overflow-tooltip />
    </el-table>

    <div class="pagination-bar">
      <span class="count-text">共 {{ totalItems }} 篇论文</span>
      <el-pagination
        layout="prev, pager, next"
        :total="totalItems"
        :page-size="pageSize"
        :current-page="pageNumber + 1"
        @current-change="handlePageChange"
      />
    </div>
  </section>
</template>

<script setup>
import { reactive } from 'vue'

const props = defineProps({
  papers: {
    type: Array,
    default: () => [],
  },
  loading: {
    type: Boolean,
    default: false,
  },
  selectedPaperId: {
    type: Number,
    default: null,
  },
  totalItems: {
    type: Number,
    default: 0,
  },
  pageNumber: {
    type: Number,
    default: 0,
  },
  pageSize: {
    type: Number,
    default: 12,
  },
})

const emit = defineEmits(['search', 'select-paper', 'change-page'])

const filters = reactive({
  keyword: '',
  year: null,
})

const statusTypeMap = {
  READY: 'success',
  PROCESSING: 'warning',
  PENDING: 'info',
  FAILED: 'danger',
}

const statusLabelMap = {
  READY: '已完成',
  PROCESSING: '解析中',
  PENDING: '待执行',
  FAILED: '失败',
}

function submitSearch() {
  emit('search', {
    keyword: filters.keyword?.trim() || undefined,
    year: filters.year || undefined,
  })
}

function handleRowClick(row) {
  emit('select-paper', row.id)
}

function handlePageChange(page) {
  emit('change-page', page - 1)
}

function tableRowClassName({ row }) {
  return row.id === props.selectedPaperId ? 'paper-row-selected' : ''
}
</script>

<style scoped>
.panel-header {
  display: grid;
  gap: 16px;
  margin-bottom: 18px;
}

.filter-bar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 120px auto;
  gap: 12px;
}

.pagination-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 18px;
  gap: 16px;
}

.count-text {
  color: var(--muted-text);
}

:deep(.paper-row-selected) {
  --el-table-tr-bg-color: rgba(53, 91, 70, 0.08);
}

@media (max-width: 900px) {
  .filter-bar {
    grid-template-columns: 1fr;
  }

  .pagination-bar {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
