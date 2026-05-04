<template>
  <div class="page-stack">
    <section v-if="loading.detail" class="panel-card loading-card">
      <el-skeleton animated :rows="8" />
    </section>

    <section v-if="paper" class="detail-hero">
      <div class="hero-main">
        <p class="eyebrow">Paper Detail</p>
        <h3>{{ paper.title }}</h3>
        <p class="hero-meta">
          {{ paper.authors || '作者待补充' }}
          <span v-if="paper.publicationYear"> · {{ paper.publicationYear }}</span>
          <span v-if="paper.venue"> · {{ paper.venue }}</span>
        </p>
        <p class="hero-summary">{{ safeExcerpt(paper.aiSummary || paper.abstractText, 180) }}</p>
        <div class="hero-actions">
          <el-button plain @click="goLibrary">返回资料库</el-button>
          <el-button plain @click="openEditDialog">修正信息</el-button>
          <el-button type="primary" @click="goReader">查看原文</el-button>
        </div>
      </div>

      <div class="hero-side">
        <div class="meta-stat">
          <span>解析状态</span>
          <el-tag :type="getParseStatusMeta(paper.parseStatus).type" round>
            {{ getParseStatusMeta(paper.parseStatus).label }}
          </el-tag>
        </div>
        <div class="meta-stat">
          <span>切片数</span>
          <strong>{{ paper.chunkCount }}</strong>
        </div>
        <div class="meta-stat">
          <span>出边 / 入边</span>
          <strong>{{ paper.outboundCitationCount }} / {{ paper.inboundCitationCount }}</strong>
        </div>
        <div class="meta-stat">
          <span>最近更新</span>
          <strong class="small">{{ formatDateTime(paper.updatedAt) }}</strong>
        </div>
      </div>
    </section>

    <section v-if="paper" class="panel-card">
      <el-tabs v-model="activeTab" class="detail-tabs">
        <el-tab-pane label="概览" name="overview">
          <div class="overview-grid">
            <article class="summary-card">
              <h4>阅读梗概</h4>
              <p>{{ paper.aiSummary || '当前资料还没有生成结构化阅读梗概。' }}</p>
            </article>
            <article class="summary-card">
              <h4>研究问题</h4>
              <p>{{ paper.summaryProblem || '暂无' }}</p>
            </article>
            <article class="summary-card">
              <h4>核心方法</h4>
              <p>{{ paper.summaryMethod || '暂无' }}</p>
            </article>
            <article class="summary-card">
              <h4>主要结论</h4>
              <p>{{ paper.summaryConclusion || '暂无' }}</p>
            </article>
            <article class="summary-card overview-wide">
              <h4>阅读价值</h4>
              <p>{{ paper.summaryValue || '暂无' }}</p>
            </article>
            <article class="summary-card overview-wide">
              <h4>基础元数据</h4>
              <div class="metadata-grid">
                <div>
                  <span>原始文件</span>
                  <strong>{{ paper.originalFileName }}</strong>
                </div>
                <div>
                  <span>关键词</span>
                  <div class="keyword-row">
                    <span v-for="keyword in paper.keywords" :key="keyword" class="keyword-pill">{{ keyword }}</span>
                    <span v-if="paper.keywords.length === 0" class="muted-inline">暂无关键词</span>
                  </div>
                </div>
                <div class="metadata-full">
                  <span>原始摘要</span>
                  <p>{{ paper.abstractText || '未提取到原始摘要。' }}</p>
                </div>
                <div v-if="paper.latestTask" class="metadata-full">
                  <span>最近任务</span>
                  <p>
                    {{ getTaskStatusMeta(paper.latestTask.status).label }}
                    · {{ formatDateTime(paper.latestTask.createdAt) }}
                  </p>
                </div>
              </div>
            </article>
          </div>
        </el-tab-pane>

        <el-tab-pane label="图谱" name="graph">
          <PaperGraphPanel :graph="graph" />
        </el-tab-pane>

        <el-tab-pane label="问答" name="qa">
          <PaperQaPanel :paper="paper" :answer="qaResult" :loading="loading.qa" @submit="handleAskQuestion" />
        </el-tab-pane>

        <el-tab-pane label="参考文献" name="references">
          <div class="reference-head">
            <div>
              <h4>参考文献与匹配结果</h4>
              <p>显式匹配成功后，会生成图谱中的引用边。</p>
            </div>
            <el-button plain @click="activeTab = 'graph'">查看图谱</el-button>
          </div>

          <el-table :data="paper.references" empty-text="当前资料还没有提取到参考文献。">
            <el-table-column prop="refTitle" label="标题" min-width="240" show-overflow-tooltip />
            <el-table-column prop="refYear" label="年份" width="90" />
            <el-table-column label="匹配结果" min-width="220">
              <template #default="{ row }">
                <div class="match-cell">
                  <strong>{{ row.matchedPaperTitle || '未匹配' }}</strong>
                  <span v-if="row.matchScore">相似度 {{ row.matchScore.toFixed(2) }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="rawReference" label="原始引用" min-width="260" show-overflow-tooltip />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </section>

    <el-empty v-else description="未找到对应资料，请返回资料库重新选择。" />

    <el-dialog v-model="editDialogVisible" title="修正资料元数据" width="720px">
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
        <el-form-item label="来源">
          <el-input v-model="formState.venue" />
        </el-form-item>
        <el-form-item label="关键词（逗号分隔）">
          <el-input v-model="formState.keywordsText" />
        </el-form-item>
        <el-form-item label="原始摘要">
          <el-input v-model="formState.abstractText" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="阅读梗概">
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
        <el-button type="primary" :loading="loading.save" @click="handleSavePaper">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import PaperGraphPanel from '@/components/papers/PaperGraphPanel.vue'
import PaperQaPanel from '@/components/papers/PaperQaPanel.vue'
import { askQuestion, getPaperDetail, getPaperGraph, updatePaper } from '@/api/papers'
import {
  formatDateTime,
  getParseStatusMeta,
  getTaskStatusMeta,
  safeExcerpt,
} from '@/utils/papers'

const props = defineProps({
  paperId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()

const paper = ref(null)
const graph = ref(null)
const qaResult = ref(null)
const activeTab = ref('overview')
const editDialogVisible = ref(false)

const loading = reactive({
  detail: false,
  qa: false,
  save: false,
})

const formState = reactive(createFormState())

watch(
  () => props.paperId,
  async () => {
    qaResult.value = null
    await refreshPage()
  },
  { immediate: true },
)

watch(
  () => paper.value,
  (value) => {
    Object.assign(formState, createFormState(value))
  },
)

async function refreshPage() {
  loading.detail = true
  try {
    const [detail, graphPayload] = await Promise.all([
      getPaperDetail(props.paperId),
      getPaperGraph(props.paperId),
    ])
    paper.value = detail
    graph.value = graphPayload
  } finally {
    loading.detail = false
  }
}

function goLibrary() {
  router.push({ name: 'library' })
}

function goReader() {
  router.push({ name: 'paper-reader', params: { paperId: props.paperId } })
}

function openEditDialog() {
  editDialogVisible.value = true
}

async function handleSavePaper() {
  loading.save = true
  try {
    paper.value = await updatePaper(props.paperId, {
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
    graph.value = await getPaperGraph(props.paperId)
    editDialogVisible.value = false
    ElMessage.success('资料信息已更新')
  } finally {
    loading.save = false
  }
}

async function handleAskQuestion(payload) {
  loading.qa = true
  try {
    qaResult.value = await askQuestion({
      paperId: payload.scope === 'ENTIRE_LIBRARY' ? Number(props.paperId) : Number(props.paperId),
      scope: payload.scope,
      question: payload.question,
    })
  } finally {
    loading.qa = false
  }
}

function createFormState(currentPaper = null) {
  return {
    title: currentPaper?.title || '',
    authors: currentPaper?.authors || '',
    publicationYear: currentPaper?.publicationYear || null,
    venue: currentPaper?.venue || '',
    abstractText: currentPaper?.abstractText || '',
    aiSummary: currentPaper?.aiSummary || '',
    summaryProblem: currentPaper?.summaryProblem || '',
    summaryMethod: currentPaper?.summaryMethod || '',
    summaryConclusion: currentPaper?.summaryConclusion || '',
    summaryValue: currentPaper?.summaryValue || '',
    keywordsText: currentPaper?.keywords?.join(', ') || '',
  }
}
</script>

<style scoped>
.page-stack {
  display: grid;
  gap: 22px;
}

.loading-card {
  padding: 28px;
}

.detail-hero,
.panel-card {
  padding: 26px;
  border-radius: 30px;
  background: rgba(255, 252, 246, 0.86);
  border: 1px solid rgba(44, 82, 65, 0.08);
  box-shadow: 0 18px 40px rgba(44, 82, 65, 0.08);
}

.detail-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) 300px;
  gap: 22px;
}

.hero-main h3 {
  margin: 0;
  font-size: clamp(1.8rem, 2.1vw, 2.5rem);
  line-height: 1.18;
}

.hero-meta,
.hero-summary {
  color: var(--muted-text);
  line-height: 1.8;
}

.hero-meta {
  margin: 12px 0 0;
}

.hero-summary {
  margin: 16px 0 0;
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 22px;
  flex-wrap: wrap;
}

.hero-side {
  display: grid;
  gap: 12px;
}

.meta-stat {
  padding: 18px;
  border-radius: 22px;
  background: linear-gradient(180deg, rgba(246, 242, 232, 0.92), rgba(234, 241, 231, 0.9));
}

.meta-stat span {
  display: block;
  margin-bottom: 8px;
  color: var(--muted-text);
}

.meta-stat strong {
  font-size: 30px;
}

.meta-stat strong.small {
  font-size: 16px;
  line-height: 1.5;
}

.detail-tabs :deep(.el-tabs__header) {
  margin-bottom: 18px;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.summary-card {
  padding: 20px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.75);
  border: 1px solid rgba(44, 82, 65, 0.08);
}

.summary-card h4,
.reference-head h4 {
  margin: 0 0 10px;
}

.summary-card p,
.reference-head p,
.metadata-grid p {
  margin: 0;
  color: var(--muted-text);
  line-height: 1.75;
}

.overview-wide {
  grid-column: 1 / -1;
}

.metadata-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.metadata-grid span {
  display: block;
  margin-bottom: 6px;
  color: var(--muted-text);
}

.metadata-grid strong {
  line-height: 1.6;
}

.metadata-full {
  grid-column: 1 / -1;
}

.keyword-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.keyword-pill {
  padding: 7px 10px;
  border-radius: 999px;
  background: rgba(53, 91, 70, 0.08);
  color: var(--accent);
  font-size: 12px;
}

.muted-inline {
  color: var(--muted-text);
}

.reference-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  margin-bottom: 18px;
}

.match-cell strong {
  display: block;
  margin-bottom: 6px;
}

.match-cell span {
  color: var(--muted-text);
}

@media (max-width: 1020px) {
  .detail-hero,
  .overview-grid,
  .metadata-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .detail-hero,
  .panel-card {
    padding: 20px;
  }

  .reference-head {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
