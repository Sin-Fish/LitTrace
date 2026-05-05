<template>
  <section class="surface-card detail-panel">
    <template v-if="paper">
      <div class="detail-header">
        <div>
          <p class="eyebrow">Paper Detail</p>
          <h2>{{ paper.title }}</h2>
          <p class="meta-line">
            {{ paper.authors || '作者待补充' }}
            <span v-if="paper.publicationYear"> · {{ paper.publicationYear }}</span>
            <span v-if="paper.venue"> · {{ paper.venue }}</span>
          </p>
        </div>
        <div class="detail-actions">
          <el-tag :type="statusTypeMap[paper.parseStatus] || 'info'" round>
            {{ statusLabelMap[paper.parseStatus] || paper.parseStatus }}
          </el-tag>
          <el-button plain @click="openEditDialog">修正元数据</el-button>
        </div>
      </div>

      <div class="metric-row">
        <div class="mini-metric">
          <span class="metric-label">切片数</span>
          <strong>{{ paper.chunkCount }}</strong>
        </div>
        <div class="mini-metric">
          <span class="metric-label">出边</span>
          <strong>{{ paper.outboundCitationCount }}</strong>
        </div>
        <div class="mini-metric">
          <span class="metric-label">入边</span>
          <strong>{{ paper.inboundCitationCount }}</strong>
        </div>
      </div>

      <el-descriptions :column="2" border class="detail-descriptions">
        <el-descriptions-item label="原始文件">{{ paper.originalFileName }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ formatDateTime(paper.updatedAt) }}</el-descriptions-item>
        <el-descriptions-item label="关键字" :span="2">
          <div class="keyword-row">
            <el-tag v-for="keyword in paper.keywords" :key="keyword" effect="plain" round>{{ keyword }}</el-tag>
            <span v-if="paper.keywords.length === 0" class="muted-text">暂无关键字</span>
          </div>
        </el-descriptions-item>
        <el-descriptions-item label="原始摘要" :span="2">
          {{ paper.abstractText || '原始摘要未提取到，当前依赖正文切片进行问答。' }}
        </el-descriptions-item>
      </el-descriptions>

      <div class="summary-grid">
        <article class="summary-card">
          <h3>阅读摘要</h3>
          <p>{{ paper.aiSummary || '解析尚未产出阅读摘要。' }}</p>
        </article>
        <article class="summary-card">
          <h3>研究问题</h3>
          <p>{{ paper.summaryProblem || '暂无' }}</p>
        </article>
        <article class="summary-card">
          <h3>核心方法</h3>
          <p>{{ paper.summaryMethod || '暂无' }}</p>
        </article>
        <article class="summary-card">
          <h3>主要结论</h3>
          <p>{{ paper.summaryConclusion || '暂无' }}</p>
        </article>
        <article class="summary-card summary-card-wide">
          <h3>阅读价值</h3>
          <p>{{ paper.summaryValue || '暂无' }}</p>
        </article>
      </div>

      <div class="reference-section">
        <div class="section-heading">
          <h3>参考文献与匹配结果</h3>
          <span class="muted-text">显式匹配成功后会生成 CITES 边</span>
        </div>
        <el-table :data="paper.references" max-height="320" empty-text="当前论文还没有提取到参考文献">
          <el-table-column prop="refTitle" label="标题" min-width="220" show-overflow-tooltip />
          <el-table-column prop="refYear" label="年份" width="90" />
          <el-table-column label="匹配结果" min-width="180">
            <template #default="{ row }">
              <div class="reference-match">
                <span>{{ row.matchedPaperTitle || '未匹配' }}</span>
                <el-tag v-if="row.matchScore" size="small" round>{{ row.matchScore.toFixed(2) }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="rawReference" label="原始引用" min-width="260" show-overflow-tooltip />
        </el-table>
      </div>
    </template>

    <el-empty v-else description="从左侧论文库中选择一篇论文，开始查看摘要、图谱和问答能力。" />

    <el-dialog v-model="editDialogVisible" title="修正论文元数据" width="720px">
      <el-form :model="formState" label-position="top">
        <el-form-item label="标题">
          <el-input v-model="formState.title" />
        </el-form-item>
        <el-form-item label="作者">
          <el-input v-model="formState.authors" />
        </el-form-item>
        <el-form-item label="年份">
          <el-input-number v-model="formState.publicationYear" :min="1990" :max="2035" :controls="false" />
        </el-form-item>
        <el-form-item label="载体">
          <el-input v-model="formState.venue" />
        </el-form-item>
        <el-form-item label="关键字（逗号分隔）">
          <el-input v-model="formState.keywordsText" />
        </el-form-item>
        <el-form-item label="原始摘要">
          <el-input v-model="formState.abstractText" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="阅读摘要">
          <el-input v-model="formState.aiSummary" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="研究问题">
          <el-input v-model="formState.summaryProblem" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="核心方法">
          <el-input v-model="formState.summaryMethod" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="主要结论">
          <el-input v-model="formState.summaryConclusion" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="阅读价值">
          <el-input v-model="formState.summaryValue" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { reactive, watch, ref } from 'vue'

const props = defineProps({
  paper: {
    type: Object,
    default: null,
  },
  saving: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['save'])

const editDialogVisible = ref(false)
const formState = reactive(createFormState())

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

watch(
  () => props.paper,
  (paper) => {
    Object.assign(formState, createFormState(paper))
  },
  { immediate: true },
)

function openEditDialog() {
  editDialogVisible.value = true
}

function submitEdit() {
  emit('save', {
    title: formState.title,
    authors: formState.authors,
    publicationYear: formState.publicationYear,
    venue: formState.venue,
    abstractText: formState.abstractText,
    aiSummary: formState.aiSummary,
    summaryProblem: formState.summaryProblem,
    summaryMethod: formState.summaryMethod,
    summaryConclusion: formState.summaryConclusion,
    summaryValue: formState.summaryValue,
    keywords: formState.keywordsText
      .split(/[，,]/)
      .map((item) => item.trim())
      .filter(Boolean),
  })
  editDialogVisible.value = false
}

function createFormState(paper = null) {
  return {
    title: paper?.title || '',
    authors: paper?.authors || '',
    publicationYear: paper?.publicationYear || null,
    venue: paper?.venue || '',
    abstractText: paper?.abstractText || '',
    aiSummary: paper?.aiSummary || '',
    summaryProblem: paper?.summaryProblem || '',
    summaryMethod: paper?.summaryMethod || '',
    summaryConclusion: paper?.summaryConclusion || '',
    summaryValue: paper?.summaryValue || '',
    keywordsText: paper?.keywords?.join(', ') || '',
  }
}

function formatDateTime(value) {
  if (!value) {
    return '暂无'
  }
  return new Date(value).toLocaleString()
}
</script>

<style scoped>
.detail-panel {
  display: grid;
  gap: 22px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
}

.meta-line {
  margin-top: 10px;
  color: var(--muted-text);
  line-height: 1.7;
}

.detail-actions {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.metric-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.mini-metric {
  padding: 18px;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(249, 246, 238, 0.92), rgba(230, 237, 222, 0.9));
  border: 1px solid rgba(44, 82, 65, 0.12);
}

.metric-label {
  display: block;
  color: var(--muted-text);
  margin-bottom: 6px;
}

.mini-metric strong {
  font-size: 28px;
}

.detail-descriptions {
  --el-descriptions-table-border: rgba(44, 82, 65, 0.14);
}

.keyword-row {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.summary-card {
  padding: 20px;
  border-radius: 20px;
  border: 1px solid rgba(44, 82, 65, 0.12);
  background: rgba(255, 255, 255, 0.74);
}

.summary-card h3 {
  margin-bottom: 10px;
}

.summary-card p {
  color: var(--muted-text);
  line-height: 1.75;
}

.summary-card-wide {
  grid-column: 1 / -1;
}

.reference-section {
  display: grid;
  gap: 12px;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.reference-match {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.muted-text {
  color: var(--muted-text);
}

@media (max-width: 900px) {
  .detail-header {
    flex-direction: column;
  }

  .metric-row {
    grid-template-columns: 1fr;
  }

  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
