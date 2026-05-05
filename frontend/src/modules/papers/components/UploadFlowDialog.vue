<template>
  <el-dialog
    :model-value="modelValue"
    width="760px"
    top="6vh"
    :close-on-click-modal="!uploading"
    :close-on-press-escape="!uploading"
    @close="handleClose"
  >
    <template #header>
      <div class="dialog-header">
        <h2>上传 PDF</h2>
        <p class="desc">选择文件 -> 创建任务 -> 展示处理队列。</p>
      </div>
    </template>

    <div class="steps">
      <div class="step" :class="{ active: stage === 'select' }">1. 选择文件</div>
      <div class="step" :class="{ active: stage === 'queue' }">2. 创建任务</div>
      <div class="step" :class="{ active: stage === 'queue' }">3. 进入队列</div>
    </div>

    <div v-if="stage === 'select'" class="dialog-body">
      <div class="drop">
        <el-upload
          action="#"
          drag
          multiple
          accept=".pdf"
          :auto-upload="false"
          :file-list="fileList"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          class="upload-dragger"
        >
          <el-icon class="upload-icon"><UploadFilled /></el-icon>
          <div class="upload-title">拖拽 PDF 到这里</div>
          <p class="desc">或点击选择文件。这里前端只做文件校验，解析任务交给后端异步处理。</p>
        </el-upload>
      </div>

      <div v-if="fileList.length > 0" class="file-list">
        <div v-for="file in fileList" :key="file.uid" class="file-row">
          <div>
            <b>{{ file.name }}</b>
            <div class="meta">待创建解析任务</div>
          </div>
          <span class="status-chip info">ready</span>
        </div>
      </div>
    </div>

    <div v-else class="dialog-body">
      <div class="metric-row">
        <div class="metric">
          <div class="metric-value">{{ taskIds.length }}</div>
          <div class="metric-label">全部任务</div>
        </div>
        <div class="metric">
          <div class="metric-value">{{ queueStats.processing }}</div>
          <div class="metric-label">处理中</div>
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

      <div v-if="taskItems.length > 0" class="list">
        <div v-for="task in taskItems" :key="task.id" class="item">
          <div>
            <div class="title">{{ task.paperTitle || '待创建资料记录' }}</div>
            <div class="meta">{{ formatDateTime(task.createdAt) }}</div>
          </div>
          <span class="status-chip" :class="getTaskStatusMeta(task.status).className">
            {{ getTaskStatusMeta(task.status).label }}
          </span>
        </div>
      </div>

      <div v-else class="empty-card">正在等待任务状态返回。</div>
    </div>

    <template #footer>
      <div v-if="stage === 'select'" class="dialog-footer">
        <button class="app-btn secondary" type="button" @click="handleClose">取消</button>
        <button class="app-btn" type="button" :disabled="fileList.length === 0 || uploading" @click="submitFiles">
          {{ uploading ? '上传中' : '开始上传' }}
        </button>
      </div>

      <div v-else class="dialog-footer">
        <button class="app-btn secondary" type="button" @click="resetToSelect">继续上传</button>
        <button class="app-btn secondary" type="button" @click="goLibrary">返回资料库</button>
        <button class="app-btn secondary" type="button" @click="goHome">回到首页</button>
        <button class="app-btn" type="button" @click="goTasks">查看处理队列</button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'

import { listTasks, uploadPapers } from '@/modules/papers/api/papers'
import { formatDateTime, getTaskStatusMeta, summarizeTaskCounts } from '@/modules/papers/utils/papers'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['update:modelValue', 'uploaded'])

const router = useRouter()

const stage = ref('select')
const fileList = ref([])
const uploading = ref(false)
const taskItems = ref([])
const taskIds = ref([])
const uploadedPaperIds = ref([])

const queueStats = computed(() => summarizeTaskCounts(taskItems.value))

let pollerId = null

watch(
  () => props.modelValue,
  (visible) => {
    if (!visible) {
      clearPolling()
    }
  },
)

onBeforeUnmount(() => {
  clearPolling()
})

function handleFileChange(file, uploadFiles) {
  const normalizedFiles = uploadFiles.filter((entry) => entry.name.toLowerCase().endsWith('.pdf'))
  if (normalizedFiles.length !== uploadFiles.length) {
    ElMessage.warning('仅保留 PDF 文件')
  }
  fileList.value = normalizedFiles
}

function handleFileRemove(_, uploadFiles) {
  fileList.value = uploadFiles
}

async function submitFiles() {
  const rawFiles = fileList.value.map((file) => file.raw).filter(Boolean)
  if (rawFiles.length === 0) {
    ElMessage.warning('请先选择 PDF 文件')
    return
  }

  uploading.value = true
  try {
    const response = await uploadPapers(rawFiles)
    taskIds.value = response.taskIds || []
    uploadedPaperIds.value = response.paperIds || []
    stage.value = 'queue'
    emit('uploaded', uploadedPaperIds.value)
    await refreshTaskItems()
    startPolling()
  } finally {
    uploading.value = false
  }
}

async function refreshTaskItems() {
  const response = await listTasks({ page: 0, size: 50 })
  taskItems.value = response.items.filter((task) => taskIds.value.includes(task.id))
  if (taskItems.value.length > 0 && taskItems.value.every((task) => ['SUCCESS', 'FAILED'].includes(task.status))) {
    clearPolling()
  }
}

function startPolling() {
  clearPolling()
  pollerId = window.setInterval(refreshTaskItems, 5000)
}

function clearPolling() {
  if (pollerId) {
    window.clearInterval(pollerId)
    pollerId = null
  }
}

function resetToSelect() {
  clearPolling()
  stage.value = 'select'
  fileList.value = []
  taskItems.value = []
  taskIds.value = []
  uploadedPaperIds.value = []
}

function goTasks() {
  closeDialog()
  router.push({ name: 'tasks' })
}

function goHome() {
  closeDialog()
  router.push({ name: 'home' })
}

function goLibrary() {
  closeDialog()
  router.push({ name: 'library' })
}

function handleClose() {
  closeDialog()
}

function closeDialog() {
  resetToSelect()
  emit('update:modelValue', false)
}
</script>

<style scoped>
.dialog-header h2 {
  margin-bottom: 4px;
}

.steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  overflow: hidden;
  margin-bottom: 14px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
}

.step {
  padding: 10px;
  border-right: 1px solid var(--line);
  background: #fbfaf8;
  color: var(--muted);
  font-size: 12px;
  font-weight: 650;
}

.step:last-child {
  border-right: 0;
}

.step.active {
  background: var(--primary-soft);
  color: var(--primary);
}

.dialog-body {
  display: grid;
  gap: 14px;
}

.drop {
  border: 1px dashed var(--line-strong);
  border-radius: var(--radius);
  background: #fbfaf8;
}

.upload-dragger :deep(.el-upload),
.upload-dragger :deep(.el-upload-dragger) {
  width: 100%;
  border: 0;
  background: transparent;
}

.upload-dragger :deep(.el-upload-dragger) {
  padding: 22px;
}

.upload-icon {
  font-size: 36px;
  color: var(--primary);
}

.upload-title {
  margin-top: 10px;
  font-size: 17px;
  font-weight: 700;
}

.file-list {
  display: grid;
  gap: 8px;
}

.file-row {
  padding: 9px 10px;
  border: 1px solid var(--line);
  border-radius: 8px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
}

@media (max-width: 780px) {
  .steps {
    grid-template-columns: 1fr;
  }
}
</style>
