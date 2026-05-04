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
        <p class="eyebrow">Upload Flow</p>
        <h3>上传资料并查看处理队列</h3>
      </div>
    </template>

    <div v-if="stage === 'select'" class="dialog-body">
      <p class="dialog-lead">
        先把 PDF 放进资料库。创建任务后，你可以继续上传、查看处理队列，或者回到首页继续浏览。
      </p>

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
        <div class="upload-text">拖拽 PDF 到这里，或点击选择文件</div>
        <p class="upload-hint">当前支持批量上传，系统会自动创建解析任务。</p>
      </el-upload>

      <div class="file-pills" v-if="fileList.length > 0">
        <span v-for="file in fileList" :key="file.uid" class="file-pill">{{ file.name }}</span>
      </div>
    </div>

    <div v-else class="dialog-body">
      <el-alert
        :title="`已创建 ${taskIds.length} 个解析任务，下面是当前处理进度。`"
        type="success"
        :closable="false"
        show-icon
      />

      <div class="queue-summary">
        <article class="summary-card">
          <span>全部任务</span>
          <strong>{{ taskIds.length }}</strong>
        </article>
        <article class="summary-card">
          <span>处理中</span>
          <strong>{{ queueStats.processing }}</strong>
        </article>
        <article class="summary-card">
          <span>成功</span>
          <strong>{{ queueStats.success }}</strong>
        </article>
        <article class="summary-card">
          <span>失败</span>
          <strong>{{ queueStats.failed }}</strong>
        </article>
      </div>

      <el-table :data="taskItems" max-height="320" empty-text="正在等待任务状态返回">
        <el-table-column prop="paperTitle" label="资料标题" min-width="220" show-overflow-tooltip />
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
        <el-table-column prop="errorMessage" label="备注" min-width="220" show-overflow-tooltip />
      </el-table>
    </div>

    <template #footer>
      <div class="dialog-footer" v-if="stage === 'select'">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="uploading" :disabled="fileList.length === 0" @click="submitFiles">
          开始上传
        </el-button>
      </div>

      <div class="dialog-footer" v-else>
        <el-button @click="resetToSelect">继续上传</el-button>
        <el-button plain @click="goLibrary">返回资料库</el-button>
        <el-button plain @click="goHome">回到首页</el-button>
        <el-button type="primary" @click="goTasks">查看处理队列</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'

import { listTasks, uploadPapers } from '@/api/papers'
import { formatDateTime, getTaskStatusMeta, summarizeTaskCounts } from '@/utils/papers'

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
.dialog-header h3 {
  margin: 6px 0 0;
  font-size: 1.35rem;
}

.dialog-body {
  display: grid;
  gap: 18px;
}

.dialog-lead {
  margin: 0;
  color: var(--muted-text);
  line-height: 1.75;
}

.upload-dragger :deep(.el-upload-dragger) {
  padding: 28px 20px;
  border-radius: 24px;
  border: 1px dashed rgba(44, 82, 65, 0.22);
  background: rgba(250, 247, 240, 0.82);
}

.upload-icon {
  font-size: 36px;
  color: var(--accent);
}

.upload-text {
  margin-top: 10px;
  font-size: 1rem;
}

.upload-hint {
  margin: 8px 0 0;
  color: var(--muted-text);
}

.file-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.file-pill {
  padding: 8px 12px;
  border-radius: 999px;
  background: rgba(53, 91, 70, 0.1);
  color: var(--accent);
  font-size: 13px;
}

.queue-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.summary-card {
  padding: 16px;
  border-radius: 18px;
  background: rgba(247, 244, 236, 0.82);
  border: 1px solid rgba(44, 82, 65, 0.1);
}

.summary-card span {
  display: block;
  margin-bottom: 8px;
  color: var(--muted-text);
}

.summary-card strong {
  font-size: 28px;
}

.dialog-footer {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  flex-wrap: wrap;
}

@media (max-width: 780px) {
  .queue-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dialog-footer {
    justify-content: stretch;
  }
}
</style>
