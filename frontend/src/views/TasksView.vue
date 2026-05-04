<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>处理队列</h1>
        <p class="desc">独立页面展示排队中、处理中、暂停、成功、失败。你可以在这里调整队列顺序和处理状态。</p>
      </div>
      <span class="route-pill">/tasks</span>
    </header>

    <section class="workbench">
      <div class="workbench-title">
        <div>
          <h2>任务概览</h2>
          <p class="desc">上传之后，先在这里确认处理状态。资料库和阅读页就不用背着整块管理台。</p>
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
          <div class="metric-value">{{ stats.paused }}</div>
          <div class="metric-label">已暂停</div>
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
            <th style="width: 120px;">进度</th>
            <th style="width: 190px;">更新时间</th>
            <th>备注</th>
            <th style="width: 260px;">操作</th>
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
            <td class="action-cell">
              <div class="action-row">
                <button class="row-action row-action-primary" type="button" @click="goPaperDetail(task.paperId)">详情</button>

                <button
                  v-if="task.status === 'PENDING'"
                  class="row-action"
                  type="button"
                  :disabled="busyTaskId === task.id"
                  @click="handleMoveFront(task.id)"
                >
                  前置
                </button>

                <button
                  v-if="task.status === 'PENDING'"
                  class="row-action"
                  type="button"
                  :disabled="busyTaskId === task.id"
                  @click="handlePause(task.id)"
                >
                  暂停
                </button>

                <button
                  v-if="task.status === 'PAUSED'"
                  class="row-action"
                  type="button"
                  :disabled="busyTaskId === task.id"
                  @click="handleResume(task.id)"
                >
                  恢复
                </button>

                <button
                  v-if="task.status === 'FAILED'"
                  class="row-action"
                  type="button"
                  :disabled="busyTaskId === task.id"
                  @click="handleRetry(task.id)"
                >
                  重试
                </button>

                <button
                  v-if="task.status !== 'PROCESSING'"
                  class="row-action-delete"
                  type="button"
                  aria-label="删除任务"
                  title="删除任务"
                  :disabled="busyTaskId === task.id"
                  @click="handleDelete(task.id)"
                >
                  ×
                </button>
              </div>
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
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  deleteTask,
  listTasks,
  moveTaskToFront,
  pauseTask,
  resumeTask,
  retryTask,
} from '@/api/papers'
import { formatDateTime, getTaskStatusMeta, summarizeTaskCounts } from '@/utils/papers'

const router = useRouter()

const tasks = ref([])
const loading = ref(false)
const busyTaskId = ref(null)
const statusFilter = ref('ALL')

const filters = [
  { value: 'ALL', label: '全部' },
  { value: 'PENDING', label: '排队中' },
  { value: 'PROCESSING', label: '处理中' },
  { value: 'PAUSED', label: '已暂停' },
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
    const response = await listTasks({ page: 0, size: 60 })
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
  if (status === 'PAUSED') {
    return 33
  }
  return 18
}

async function withTaskAction(taskId, action, successMessage) {
  busyTaskId.value = taskId
  try {
    await action()
    ElMessage.success(successMessage)
    await fetchTasks()
  } finally {
    busyTaskId.value = null
  }
}

async function handleMoveFront(taskId) {
  await withTaskAction(taskId, () => moveTaskToFront(taskId), '任务已前置')
}

async function handlePause(taskId) {
  await withTaskAction(taskId, () => pauseTask(taskId), '任务已暂停')
}

async function handleResume(taskId) {
  await withTaskAction(taskId, () => resumeTask(taskId), '任务已恢复')
}

async function handleRetry(taskId) {
  await withTaskAction(taskId, () => retryTask(taskId), '任务已重新入队')
}

async function handleDelete(taskId) {
  try {
    await ElMessageBox.confirm('删除后将无法在当前队列中恢复这条任务，是否继续？', '确认删除', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
    await withTaskAction(taskId, () => deleteTask(taskId), '任务已删除')
  } catch {
    // 用户取消删除时不需要额外提示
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

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  justify-content: flex-end;
}

.action-cell {
  text-align: right;
}

.row-action {
  min-height: 27px;
  padding: 0 9px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--text-soft);
  font-size: 12px;
  font-weight: 600;
  line-height: 1;
}

.row-action-primary {
  border-color: #d8e5ef;
  background: var(--primary-soft);
  color: var(--primary);
}

.row-action:hover:not(:disabled) {
  background: #f3f2ef;
  color: var(--text);
}

.row-action:disabled,
.row-action-delete:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.row-action-delete {
  width: 27px;
  height: 27px;
  border: 0;
  border-radius: 999px;
  background: var(--red);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  line-height: 1;
  font-weight: 700;
}

.row-action-delete:hover:not(:disabled) {
  background: #991b1b;
}
</style>
