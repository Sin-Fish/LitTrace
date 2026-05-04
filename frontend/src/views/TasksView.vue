<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>处理队列</h1>
        <p class="desc">查看上传后的解析状态与处理结果。</p>
      </div>
      <span class="route-pill">/tasks</span>
    </header>

    <section class="queue-summary">
      <div class="metric-row queue-metrics">
        <div class="metric">
          <div class="metric-value">{{ queueStats.total }}</div>
          <div class="metric-label">全部任务</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ queueStats.processing }}</div>
          <div class="metric-label">处理中</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ queueStats.pending }}</div>
          <div class="metric-label">排队中</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ queueStats.success }}</div>
          <div class="metric-label">成功</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ queueStats.failed }}</div>
          <div class="metric-label">失败</div>
        </div>
      </div>
    </section>

    <div class="queue-toolbar">
      <div class="queue-tabs">
        <button
          v-for="filter in filters"
          :key="filter.value"
          type="button"
          class="queue-tab"
          :class="{ active: statusFilter === filter.value }"
          @click="statusFilter = filter.value"
        >
          <span>{{ filter.label }}</span>
          <span class="queue-tab-count">{{ filter.count }}</span>
        </button>
      </div>

      <div class="queue-filters">
        <input
          v-model="keyword"
          class="toolbar-input queue-search"
          type="search"
          placeholder="搜索任务、论文标题、错误信息"
        />
        <button class="app-btn secondary" type="button" :disabled="loading" @click="fetchTasks">刷新</button>
      </div>
    </div>

    <section class="panel queue-table-panel">
      <table v-if="filteredTasks.length > 0" class="queue-table">
        <thead>
          <tr>
            <th class="title-head-cell" style="width: 38%;">资料</th>
            <th class="status-head-cell" style="width: 26%;">阶段与状态</th>
            <th class="time-head-cell" style="width: 16%;">更新时间</th>
            <th style="width: 20%;"></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="task in filteredTasks" :key="task.id">
            <td class="title-cell">
              <button class="title-link" type="button" @click="goPaperDetail(task.paperId)">
                {{ task.paperTitle || '未命名资料' }}
              </button>
              <div class="task-sub">{{ task.paperOriginalFileName || `任务 ID ${task.id}` }}</div>
            </td>

            <td>
              <div class="status-block">
                <div class="status-head">
                  <div class="stage-title">{{ stageLabel(task) }}</div>
                  <span class="status-chip" :class="getTaskStatusMeta(task.status).className">
                    {{ getTaskStatusMeta(task.status).label }}
                  </span>
                </div>
                <div class="progress-line">
                  <div class="progress-bar queue-progress">
                    <span :style="{ width: `${taskProgress(task.status)}%` }"></span>
                  </div>
                  <span class="progress-text">{{ taskProgressText(task) }}</span>
                </div>
                <div class="stage-steps">
                  <span
                    v-for="(stepState, index) in taskSteps(task)"
                    :key="`${task.id}-${index}`"
                    class="stage-dot"
                    :class="stepState"
                    :title="taskStepLabels[index]"
                  ></span>
                  <span>{{ taskStepLabels.join(' / ') }}</span>
                </div>
                <div class="task-sub">
                  {{ task.errorMessage || taskSubtext(task) }}
                </div>
              </div>
            </td>

            <td class="meta time-cell">{{ formatDateTime(task.finishedAt || task.updatedAt || task.createdAt) }}</td>

            <td class="action-cell">
              <div class="action-layout">
                <div class="action-main">
                  <button
                    v-if="task.status === 'SUCCESS'"
                    class="row-action row-action-primary"
                    type="button"
                    @click="goPaperDetail(task.paperId)"
                  >
                    打开
                  </button>

                  <button
                    v-else
                    class="row-action row-action-primary"
                    type="button"
                    @click="goPaperDetail(task.paperId)"
                  >
                    详情
                  </button>

                  <button
                    v-if="task.status === 'PENDING'"
                    class="row-action"
                    type="button"
                    :disabled="busyTaskId === task.id"
                    @click="handleMoveFront(task.id)"
                  >
                    置顶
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
                    class="row-action row-action-accent"
                    type="button"
                    :disabled="busyTaskId === task.id"
                    @click="handleRetry(task.id)"
                  >
                    重试
                  </button>
                </div>

                <el-dropdown
                  v-if="task.status !== 'PROCESSING'"
                  trigger="click"
                  placement="bottom-end"
                  @command="(command) => handleMoreCommand(task, command)"
                >
                  <button class="more-trigger" type="button" :disabled="busyTaskId === task.id">
                    ···
                  </button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="delete">
                        <span class="more-menu-item danger">删除任务</span>
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-else class="empty-card">没有符合条件的任务。</div>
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
import { formatDateTime, getTaskStatusMeta } from '@/utils/papers'

const router = useRouter()
const taskStepLabels = ['解析', '摘要', '向量', '引用']

const tasks = ref([])
const loading = ref(false)
const busyTaskId = ref(null)
const statusFilter = ref('ALL')
const keyword = ref('')

const queueStats = computed(() => ({
  total: tasks.value.length,
  pending: tasks.value.filter((task) => task.status === 'PENDING').length,
  processing: tasks.value.filter((task) => task.status === 'PROCESSING').length,
  paused: tasks.value.filter((task) => task.status === 'PAUSED').length,
  success: tasks.value.filter((task) => task.status === 'SUCCESS').length,
  failed: tasks.value.filter((task) => task.status === 'FAILED').length,
}))

const filters = computed(() => [
  { value: 'ALL', label: '全部', count: queueStats.value.total },
  { value: 'PENDING', label: '排队中', count: queueStats.value.pending },
  { value: 'PROCESSING', label: '处理中', count: queueStats.value.processing },
  { value: 'PAUSED', label: '已暂停', count: queueStats.value.paused },
  { value: 'SUCCESS', label: '成功', count: queueStats.value.success },
  { value: 'FAILED', label: '失败', count: queueStats.value.failed },
])

const filteredTasks = computed(() =>
  tasks.value.filter((task) => {
    const matchStatus = statusFilter.value === 'ALL' || task.status === statusFilter.value
    const matchKeyword = taskMatchesKeyword(task, keyword.value)
    return matchStatus && matchKeyword
  }),
)

let pollerId = null

onMounted(async () => {
  await fetchTasks()
  pollerId = window.setInterval(() => {
    if (queueStats.value.processing > 0 || queueStats.value.pending > 0) {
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

function taskMatchesKeyword(task, value) {
  const query = value.trim().toLowerCase()
  if (!query) {
    return true
  }

  const haystack = [
    task.paperTitle,
    task.errorMessage,
    taskTypeLabel(task.taskType),
    getTaskStatusMeta(task.status).label,
    stageLabel(task),
  ]
    .filter(Boolean)
    .join(' ')
    .toLowerCase()

  return haystack.includes(query)
}

function goPaperDetail(paperId) {
  if (!paperId) {
    return
  }
  router.push({ name: 'paper-detail', params: { paperId } })
}

function taskTypeLabel(taskType) {
  return taskType === 'PAPER_PARSE' ? '论文解析' : taskType || '任务'
}

function stageLabel(task) {
  if (task.status === 'SUCCESS') {
    return '处理完成'
  }
  if (task.status === 'FAILED') {
    return '处理失败'
  }
  if (task.status === 'PAUSED') {
    return '队列暂停'
  }
  if (task.status === 'PROCESSING') {
    return '正在解析'
  }
  return '等待执行'
}

function taskSubtext(task) {
  if (task.status === 'SUCCESS') {
    return '任务已完成，可进入资料详情继续查看。'
  }
  if (task.status === 'FAILED') {
    return '任务执行失败。'
  }
  if (task.status === 'PAUSED') {
    return '任务已暂停，等待恢复。'
  }
  if (task.status === 'PROCESSING') {
    return '任务正在执行。'
  }
  return '任务正在等待处理。'
}

function taskProgress(status) {
  if (status === 'SUCCESS') {
    return 100
  }
  if (status === 'PROCESSING') {
    return 68
  }
  if (status === 'FAILED') {
    return 42
  }
  if (status === 'PAUSED') {
    return 28
  }
  return 10
}

function taskProgressText(task) {
  if (task.status === 'SUCCESS') {
    return '已完成 · 100%'
  }
  if (task.status === 'FAILED') {
    return '处理中断'
  }
  if (task.status === 'PROCESSING') {
    return '处理中'
  }
  if (task.status === 'PAUSED') {
    return '已暂停'
  }
  return '等待 worker'
}

function taskSteps(task) {
  if (task.status === 'SUCCESS') {
    return ['done', 'done', 'done', 'done']
  }

  if (task.status === 'FAILED') {
    return ['fail', '', '', '']
  }

  if (task.status === 'PROCESSING') {
    return ['active', '', '', '']
  }

  return ['', '', '', '']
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
  await withTaskAction(taskId, () => moveTaskToFront(taskId), '任务已置顶')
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

async function handleMoreCommand(task, command) {
  if (command === 'delete') {
    await handleDelete(task.id)
  }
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
    // 用户取消时不提示
  }
}
</script>

<style scoped>
.queue-summary {
  padding: 18px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--panel);
}

.queue-metrics {
  grid-template-columns: repeat(5, minmax(0, 1fr));
}

.queue-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: center;
  flex-wrap: wrap;
}

.queue-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.queue-tab {
  min-height: 34px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--text-soft);
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.queue-tab.active {
  border-color: #d8e5ef;
  background: var(--primary-soft);
  color: var(--primary);
}

.queue-tab-count {
  color: var(--muted);
  font-size: 12px;
}

.queue-filters {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.queue-search {
  width: 280px;
}

.queue-table-panel {
  padding: 0;
}

.queue-table {
  width: 100%;
  border-collapse: collapse;
  background: #fff;
}

.queue-table th,
.queue-table td {
  padding: 12px 14px;
  border-bottom: 1px solid var(--line);
  text-align: left;
  vertical-align: middle;
}

.queue-table th {
  background: #fbfaf8;
  color: var(--muted);
  font-size: 12px;
  font-weight: 650;
  text-align: center;
}

.title-head-cell {
  text-align: left !important;
  padding-left: 26px !important;
}

.status-head-cell {
  text-align: left !important;
  padding-left: 26px !important;
}

.time-head-cell {
  text-align: left !important;
  padding-left: 26px !important;
}

.queue-table tr:last-child td {
  border-bottom: 0;
}

.queue-table tbody tr:hover {
  background: #faf9f6;
}

.title-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--text);
  text-align: left;
  font: inherit;
  font-weight: 700;
  line-height: 1.45;
}

.title-link:hover {
  color: var(--primary);
}

.title-cell {
  vertical-align: middle;
}

.task-sub {
  margin-top: 6px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.status-block {
  display: grid;
  gap: 8px;
}

.status-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.stage-title {
  color: var(--text);
  font-weight: 650;
}

.progress-line {
  display: flex;
  align-items: center;
  gap: 10px;
}

.queue-progress {
  width: 136px;
}

.progress-text {
  color: var(--muted);
  font-size: 12px;
}

.stage-steps {
  display: flex;
  align-items: center;
  gap: 5px;
  color: var(--muted);
  font-size: 12px;
  white-space: nowrap;
}

.stage-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c9c5bc;
}

.stage-dot.done {
  background: var(--green);
}

.stage-dot.active {
  background: var(--yellow);
}

.stage-dot.fail {
  background: var(--red);
}

.action-cell {
  text-align: right;
  vertical-align: middle;
}

.action-layout {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
}

.action-main {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  justify-content: flex-end;
}

.row-action {
  min-height: 30px;
  padding: 0 10px;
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

.row-action-accent {
  border-color: #ffd5ce;
  background: var(--red-soft);
  color: var(--red);
}

.row-action:hover:not(:disabled) {
  background: #f3f2ef;
  color: var(--text);
}

.row-action-primary:hover:not(:disabled) {
  background: #e3edf5;
  color: var(--primary);
}

.row-action-accent:hover:not(:disabled) {
  background: #fde3dc;
  color: var(--red);
}

.row-action:disabled,
.more-trigger:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.more-trigger {
  min-width: 30px;
  min-height: 30px;
  padding: 0 8px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: var(--muted);
  font-weight: 700;
  letter-spacing: 0.1em;
}

.more-trigger:hover:not(:disabled) {
  background: #f0efeb;
  color: var(--text);
}

.more-menu-item.danger {
  color: var(--red);
}

.time-cell {
  text-align: left;
  padding-left: 26px !important;
  white-space: nowrap;
}

@media (max-width: 1160px) {
  .queue-search {
    width: 220px;
  }
}

@media (max-width: 960px) {
  .action-layout {
    flex-direction: column;
    align-items: stretch;
  }

  .action-cell {
    text-align: left;
  }
}

@media (max-width: 720px) {
  .queue-toolbar,
  .queue-filters {
    align-items: stretch;
  }

  .queue-search {
    width: 100%;
  }
}
</style>
