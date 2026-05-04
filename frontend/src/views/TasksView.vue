<template>
  <div class="page-stack">
    <section class="queue-hero">
      <div>
        <p class="eyebrow">Task Queue</p>
        <h3>上传之后，先在这里确认处理状态。</h3>
        <p>任务页独立出来以后，资料库和阅读页就不用背着一整块管理台，主流程会轻很多。</p>
      </div>
      <div class="queue-metrics">
        <article class="metric-card">
          <span>全部任务</span>
          <strong>{{ stats.total }}</strong>
        </article>
        <article class="metric-card">
          <span>处理中</span>
          <strong>{{ stats.processing }}</strong>
        </article>
        <article class="metric-card">
          <span>成功</span>
          <strong>{{ stats.success }}</strong>
        </article>
        <article class="metric-card">
          <span>失败</span>
          <strong>{{ stats.failed }}</strong>
        </article>
      </div>
    </section>

    <section class="panel-card">
      <div class="queue-toolbar">
        <el-radio-group v-model="statusFilter" size="small">
          <el-radio-button label="ALL">全部</el-radio-button>
          <el-radio-button label="PENDING">排队中</el-radio-button>
          <el-radio-button label="PROCESSING">处理中</el-radio-button>
          <el-radio-button label="SUCCESS">成功</el-radio-button>
          <el-radio-button label="FAILED">失败</el-radio-button>
        </el-radio-group>
        <el-button plain @click="fetchTasks">刷新队列</el-button>
      </div>

      <el-table :data="filteredTasks" v-loading="loading" empty-text="当前没有解析任务。">
        <el-table-column label="资料标题" min-width="260">
          <template #default="{ row }">
            <button class="paper-link" @click="goPaperDetail(row.paperId)">{{ row.paperTitle }}</button>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getTaskStatusMeta(row.status).type" round>
              {{ getTaskStatusMeta(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="180">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="finishedAt" label="完成时间" min-width="180">
          <template #default="{ row }">{{ formatDateTime(row.finishedAt) }}</template>
        </el-table-column>
        <el-table-column prop="errorMessage" label="备注" min-width="220" show-overflow-tooltip />
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'FAILED'"
              link
              type="primary"
              :loading="retryingTaskId === row.id"
              @click="handleRetryTask(row.id)"
            >
              重新解析
            </el-button>
            <span v-else class="muted-inline">-</span>
          </template>
        </el-table-column>
      </el-table>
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
  router.push({ name: 'paper-detail', params: { paperId } })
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
.page-stack {
  display: grid;
  gap: 22px;
}

.queue-hero,
.panel-card {
  padding: 24px;
  border-radius: 28px;
  background: rgba(255, 252, 246, 0.86);
  border: 1px solid rgba(44, 82, 65, 0.08);
  box-shadow: 0 18px 38px rgba(44, 82, 65, 0.07);
}

.queue-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(320px, 0.9fr);
  gap: 22px;
}

.queue-hero h3 {
  margin: 0;
  font-size: 1.45rem;
}

.queue-hero p:last-of-type {
  margin: 12px 0 0;
  color: var(--muted-text);
  line-height: 1.75;
}

.queue-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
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

.queue-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  margin-bottom: 18px;
}

.paper-link {
  padding: 0;
  border: 0;
  background: none;
  color: var(--accent);
  font: inherit;
  cursor: pointer;
  text-align: left;
}

.paper-link:hover {
  text-decoration: underline;
}

.muted-inline {
  color: var(--muted-text);
}

@media (max-width: 960px) {
  .queue-hero {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .queue-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .queue-metrics {
    grid-template-columns: 1fr;
  }
}
</style>
