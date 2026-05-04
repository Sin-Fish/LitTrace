<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>处理队列</h1>
        <p class="desc">独立页面展示排队中、处理中、成功、失败。失败任务可以重试，成功任务可以跳转详情。</p>
      </div>
      <span class="route-pill">/tasks</span>
    </header>

    <section class="workbench">
      <div class="workbench-title">
        <div>
          <h2>任务概览</h2>
          <p class="desc">上传之后，先在这里确认处理状态。资料库和阅读页就不用背着一整块管理台。</p>
        </div>

        <button class="app-btn secondary" type="button" @click="fetchTasks">刷新</button>
      </div>

      <div class="metric-row">
        <div class="metric">
          <div class="metric-value">{{ stats.total }}</div>
          <div class="metric-label">全部任务</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ stats.processing }}</div>
          <div class="metric-label">处理中</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ stats.success }}</div>
          <div class="metric-label">成功</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ stats.failed }}</div>
          <div class="metric-label">失败</div>
        </div>
      </div>
    </section>

    <div class="toolbar">
      <div class="segmented">
        <button
          v-for="filter in filters"
          :key="filter.value"
          type="button"
          :class="{ active: statusFilter === filter.value }"
          @click="statusFilter = filter.value"
        >
          {{ filter.label }}
        </button>
      </div>
    </div>

    <section class="panel pad">
      <table v-if="filteredTasks.length > 0" class="app-table">
        <thead>
          <tr>
            <th>资料</th>
            <th style="width: 110px;">状态</th>
            <th style="width: 160px;">进度</th>
            <th style="width: 180px;">更新时间</th>
            <th>备注</th>
            <th style="width: 120px;">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="task in filteredTasks" :key="task.id">
            <td>
              <button class="title-link" type="button" @click="goPaperDetail(task.paperId)">
                {{ task.paperTitle || '待创建资料记录' }}
              </button>
            </td>
            <td>
              <span class="status-chip" :class="getTaskStatusMeta(task.status).className">
                {{ getTaskStatusMeta(task.status).label }}
              </span>
            </td>
            <td>
              <div class="progress-bar"><span :style="{ width: `${taskProgress(task.status)}%` }"></span></div>
            </td>
            <td class="meta">{{ formatDateTime(task.finishedAt || task.updatedAt || task.createdAt) }}</td>
            <td class="meta">{{ task.errorMessage || '-' }}</td>
            <td>
              <button
                v-if="task.status === 'FAILED'"
                class="app-btn danger small"
                type="button"
                :disabled="retryingTaskId === task.id"
                @click="handleRetryTask(task.id)"
              >
                {{ retryingTaskId === task.id ? '重试中' : '重试' }}
              </button>
              <button v-else class="app-btn ghost small" type="button" @click="goPaperDetail(task.paperId)">
                详情
              </button>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-else class="empty-card">当前没有解析任务。</div>
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import { listTasks, retryTask } from '@/api/papers'
import { formatDateTime, getTaskStatusMeta, summarizeTaskCounts } from '@/utils/papers'

const router = useRouter()

const tasks = ref([])
const loading = ref(false)
const retryingTaskId = ref(null)
const statusFilter = ref('ALL')

const filters = [
  { value: 'ALL', label: '全部' },
  { value: 'PENDING', label: '排队中' },
  { value: 'PROCESSING', label: '处理中' },
  { value: 'SUCCESS', label: '成功' },
  { value: 'FAILED', label: '失败' },
]

const filteredTasks = computed(() =>
  statusFilter.value === 'ALL'
    ? tasks.value
    : tasks.value.filter((task) => task.status === statusFilter.value),
)

const stats = computed(() => summarizeTaskCounts(tasks.value))

let pollerId = null

onMounted(async () => {
  await fetchTasks()
  pollerId = window.setInterval(() => {
    if (stats.value.processing > 0) {
      fetchTasks()
    }
  }, 10000)
})

onBeforeUnmount(() => {
  if (pollerId) {
    window.clearInterval(pollerId)
  }
})

async function fetchTasks() {
  loading.value = true
  try {
    const response = await listTasks({ page: 0, size: 40 })
    tasks.value = response.items
  } finally {
    loading.value = false
  }
}

function goPaperDetail(paperId) {
  if (!paperId) {
    return
  }
  router.push({ name: 'paper-detail', params: { paperId } })
}

function taskProgress(status) {
  if (status === 'SUCCESS' || status === 'FAILED') {
    return 100
  }
  if (status === 'PROCESSING') {
    return 66
  }
  return 18
}

async function handleRetryTask(taskId) {
  retryingTaskId.value = taskId
  try {
    await retryTask(taskId)
    ElMessage.success('任务已重新入队')
    await fetchTasks()
  } finally {
    retryingTaskId.value = null
  }
}
</script>

<style scoped>
.title-link {
  padding: 0;
  border: 0;
  background: transparent;
  text-align: left;
  color: var(--text);
  font: inherit;
  font-weight: 700;
}

.title-link:hover {
  color: var(--primary);
}

.small {
  min-height: 30px;
  padding: 0 10px;
}
</style>
