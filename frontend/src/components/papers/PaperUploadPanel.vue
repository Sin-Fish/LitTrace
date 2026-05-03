<template>
  <section class="surface-card upload-panel">
    <div class="panel-heading">
      <div>
        <p class="eyebrow">Ingestion</p>
        <h2>批量论文入库</h2>
      </div>
      <div class="panel-actions">
        <el-button :disabled="fileList.length === 0" @click="clearFiles">清空</el-button>
        <el-button type="primary" :loading="uploading" :disabled="fileList.length === 0" @click="submitFiles">
          开始入库
        </el-button>
      </div>
    </div>

    <el-upload
      action="#"
      accept=".pdf"
      multiple
      :auto-upload="false"
      :file-list="fileList"
      :on-change="handleFileChange"
      :on-remove="handleFileRemove"
      class="upload-widget"
    >
      <template #trigger>
        <el-button plain>选择 PDF 文件</el-button>
      </template>
      <template #tip>
        <div class="upload-tip">
          MVP 当前会为每篇论文创建解析任务，完成标题/摘要/引用关系/切片的基础构建。
        </div>
      </template>
    </el-upload>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  uploading: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['submit'])

const fileList = ref([])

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

function submitFiles() {
  const rawFiles = fileList.value.map((entry) => entry.raw).filter(Boolean)
  if (rawFiles.length === 0) {
    ElMessage.warning('请先选择要上传的 PDF 文件')
    return
  }
  emit('submit', rawFiles)
}

function clearFiles() {
  fileList.value = []
}

defineExpose({
  clearFiles,
})
</script>

<style scoped>
.upload-panel {
  display: grid;
  gap: 18px;
}

.panel-heading {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.panel-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.upload-widget {
  padding: 20px;
  border-radius: 24px;
  border: 1px dashed rgba(44, 82, 65, 0.24);
  background: rgba(247, 244, 233, 0.85);
}

.upload-tip {
  margin-top: 12px;
  color: var(--muted-text);
  line-height: 1.6;
}

@media (max-width: 720px) {
  .panel-heading {
    flex-direction: column;
  }
}
</style>
