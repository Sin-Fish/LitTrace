<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>资料详情</h1>
        <p class="desc">
          详情页承载结构化信息。概览、图谱、问答、参考文献分开，避免把所有模块纵向堆满。
        </p>
      </div>
      <span class="route-pill">/library/:id</span>
    </header>

    <section v-if="loading.detail" class="panel pad">
      <el-skeleton animated :rows="8" />
    </section>

    <template v-else-if="paper">
      <section class="detail-top">
        <div>
          <div class="detail-title">{{ paper.title }}</div>
          <div class="meta">
            {{ paper.authors || '作者待补充' }}
            <span v-if="paper.publicationYear"> · {{ paper.publicationYear }}</span>
            <span v-if="paper.venue"> · {{ paper.venue }}</span>
            · 来源：{{ paper.originalFileName || '用户上传 PDF' }}
            · 解析状态：{{ getParseStatusMeta(paper.parseStatus).label }}
          </div>
          <div class="tags">
            <span
              v-for="keyword in (paper.keywords || []).slice(0, 5)"
              :key="keyword"
              class="tag-chip primary"
            >
              {{ keyword }}
            </span>
            <span class="tag-chip" :class="getParseStatusMeta(paper.parseStatus).className">
              {{ getParseStatusMeta(paper.parseStatus).label }}
            </span>
          </div>
        </div>

        <div class="quick-actions">
          <button class="app-btn" type="button" @click="goReader">查看原文</button>
          <button class="app-btn secondary" type="button" @click="goWorkbench">去工作台提问</button>
          <button class="app-btn secondary" type="button" @click="goLibrary">返回资料库</button>
          <button class="app-btn secondary" type="button" @click="openEditDialog">修正信息</button>
        </div>
      </section>

      <div class="tabs">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          class="tab"
          :class="{ active: activeTab === tab.value }"
          @click="activeTab = tab.value"
        >
          {{ tab.label }}
        </button>
      </div>

      <section v-if="activeTab === 'overview'" class="summary-grid">
        <article class="summary-box">
          <h2>梗概</h2>
          <p>{{ paper.aiSummary || '当前资料还没有生成结构化阅读梗概。' }}</p>
        </article>
        <article class="summary-box">
          <h2>关键词</h2>
          <div class="tags">
            <span v-for="keyword in paper.keywords || []" :key="keyword" class="tag-chip primary">{{ keyword }}</span>
            <span v-if="(paper.keywords || []).length === 0" class="meta">暂无关键词</span>
          </div>
        </article>
        <article class="summary-box">
          <h2>研究问题</h2>
          <p>{{ paper.summaryProblem || '暂无' }}</p>
        </article>
        <article class="summary-box">
          <h2>方法</h2>
          <p>{{ paper.summaryMethod || '暂无' }}</p>
        </article>
        <article class="summary-box">
          <h2>结论</h2>
          <p>{{ paper.summaryConclusion || '暂无' }}</p>
        </article>
        <article class="summary-box">
          <h2>阅读价值</h2>
          <p>{{ paper.summaryValue || '暂无' }}</p>
        </article>
      </section>

      <section v-else-if="activeTab === 'graph'" class="panel pad">
        <PaperGraphPanel :graph="graph" />
      </section>

      <section v-else-if="activeTab === 'qa'" class="panel pad">
        <PaperQaPanel :paper="paper" :answer="qaResult" :loading="loading.qa" @submit="handleAskQuestion" />
      </section>

      <section v-else class="panel">
        <div class="panel-head">
          <div>
            <h2>参考文献与匹配结果</h2>
            <small>显式匹配成功后，会生成图谱中的引用边。</small>
          </div>
          <button class="app-btn ghost" type="button" @click="activeTab = 'graph'">查看图谱</button>
        </div>

        <div v-if="paper.references?.length" class="list">
          <div
            v-for="reference in paper.references"
            :key="reference.id || reference.rawReference || reference.refTitle"
            class="item reference-item"
          >
            <div>
              <div class="title">{{ reference.refTitle || '未命名参考文献' }}</div>
              <div class="meta">
                {{ reference.refYear || '年份未知' }}
                <span v-if="reference.matchedPaperTitle"> · 已匹配到：{{ reference.matchedPaperTitle }}</span>
                <span v-else-if="reference.matchScore"> · 候选相似度：{{ reference.matchScore.toFixed(2) }}</span>
              </div>
              <div v-if="reference.rawReference" class="meta raw-reference">{{ reference.rawReference }}</div>
            </div>
            <span
              class="status-chip"
              :class="reference.matchedPaperTitle ? 'success' : reference.matchScore ? 'warning' : 'info'"
            >
              {{ reference.matchedPaperTitle ? 'matched' : reference.matchScore ? 'candidate' : 'raw' }}
            </span>
          </div>
        </div>

        <div v-else class="empty-card">当前资料还没有提取到参考文献。</div>
      </section>
    </template>

    <div v-else class="empty-card">未找到对应资料，请返回资料库重新选择。</div>

    <el-dialog v-model="editDialogVisible" title="修正资料元数据" width="720px">
      <el-form :model="formState" label-position="top">
        <el-form-item label="标题">
          <el-input v-model="formState.title" />
        </el-form-item>
        <el-form-item label="作者">
          <el-input v-model="formState.authors" />
        </el-form-item>
        <el-form-item label="年份">
          <el-input-number v-model="formState.publicationYear" :min="1900" :max="2035" :controls="false" />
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
import { getParseStatusMeta } from '@/utils/papers'

const props = defineProps({
  paperId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()

const tabs = [
  { value: 'overview', label: '概览' },
  { value: 'graph', label: '图谱' },
  { value: 'qa', label: '问答' },
  { value: 'references', label: '参考文献' },
]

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
    activeTab.value = 'overview'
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

function goWorkbench() {
  router.push({ name: 'workbench', query: { paperId: props.paperId } })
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
      paperId: Number(props.paperId),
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
.detail-top {
  padding: 16px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--panel);
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 16px;
}

.detail-title {
  margin-bottom: 8px;
  font-size: 22px;
  line-height: 1.3;
  font-weight: 760;
}

.quick-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  align-content: flex-start;
  gap: 8px;
}

.tabs {
  display: flex;
  gap: 18px;
  border-bottom: 1px solid var(--line);
}

.tab {
  padding: 10px 0;
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--muted);
  font-weight: 650;
}

.tab.active {
  color: var(--primary);
  border-bottom-color: var(--primary);
}

.summary-grid {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  gap: 12px;
}

.summary-box {
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
}

.summary-box p {
  margin-bottom: 0;
  color: var(--text-soft);
  line-height: 1.75;
}

.reference-item {
  align-items: flex-start;
}

.raw-reference {
  margin-top: 8px;
}

@media (max-width: 1160px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 960px) {
  .detail-top {
    grid-template-columns: 1fr;
  }

  .quick-actions {
    justify-content: flex-start;
  }
}
</style>
