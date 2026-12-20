<template>
  <div class="detail-page">
    <section v-if="loading.detail" class="detail-pane detail-loading">
      <div class="detail-pane-body detail-pane-card">
        <el-skeleton animated :rows="8" />
      </div>
    </section>

    <template v-else-if="paper">
      <header class="detail-topbar">
        <div class="paper-top">
          <div class="paper-mark">PDF</div>
          <div class="paper-top-title">
            <strong>{{ paper.title }}</strong>
            <span>
              作者：{{ paper.authors || '待补充' }}
              <template v-if="paper.publicationYear"> · {{ paper.publicationYear }}</template>
              · {{ getParseStatusMeta(paper.parseStatus).label }}
            </span>
          </div>
        </div>

        <div class="top-actions">
          <button class="app-btn" type="button" @click="goReader">查看原文</button>
          <button class="app-btn secondary" type="button" @click="goLibrary">返回资料库</button>
          <button class="app-btn secondary" type="button" @click="openEditDialog">修正信息</button>
        </div>
      </header>

      <section v-if="activeTab === 'qa'" class="detail-stage">
        <PaperDetailWorkbenchPanel
          :paper="paper"
          :graph="graph"
          :tabs="tabs"
          :active-tab="activeTab"
          @select-tab="activeTab = $event"
          @transfer="handleTransferToWorkbench"
        />
      </section>

      <section v-else class="detail-pane">
        <nav class="detail-pane-tabs">
          <button
            v-for="tab in tabs"
            :key="tab.value"
            type="button"
            class="detail-pane-tab"
            :class="{ active: activeTab === tab.value }"
            @click="activeTab = tab.value"
          >
            {{ tab.label }}
          </button>
        </nav>

        <div v-if="activeTab === 'overview'" class="detail-pane-body detail-summary-grid">
          <article class="detail-pane-card detail-summary-main">
            <h2>概览</h2>
            <p>{{ paper.abstractText || paper.aiSummary || '当前资料还没有生成结构化概览。' }}</p>
          </article>

          <article class="detail-pane-card">
            <h2>资料信息</h2>
            <div class="detail-meta-list">
              <div><strong>作者</strong><span>{{ paper.authors || '待补充' }}</span></div>
              <div><strong>年份</strong><span>{{ paper.publicationYear || '未知' }}</span></div>
              <div><strong>来源</strong><span>{{ paper.venue || paper.originalFileName || '用户上传 PDF' }}</span></div>
              <div><strong>状态</strong><span>{{ getParseStatusMeta(paper.parseStatus).label }}</span></div>
            </div>
          </article>
        </div>

        <div v-else-if="activeTab === 'summary'" class="detail-pane-body detail-summary-grid">
          <article class="detail-pane-card detail-summary-main">
            <h2>阅读摘要</h2>
            <p>{{ paper.aiSummary || '当前资料还没有生成阅读摘要。' }}</p>
          </article>

          <article class="detail-pane-card">
            <h2>结构化提点</h2>
            <div class="detail-points">
              <div>
                <strong>研究问题</strong>
                <p>{{ paper.summaryProblem || '暂无' }}</p>
              </div>
              <div>
                <strong>核心方法</strong>
                <p>{{ paper.summaryMethod || '暂无' }}</p>
              </div>
              <div>
                <strong>主要结论</strong>
                <p>{{ paper.summaryConclusion || '暂无' }}</p>
              </div>
              <div>
                <strong>阅读价值</strong>
                <p>{{ paper.summaryValue || '暂无' }}</p>
              </div>
            </div>
          </article>
        </div>

        <div v-else-if="activeTab === 'graph'" class="detail-pane-body detail-pane-card detail-panel">
          <div class="detail-panel-head">
            <div>
              <h2>关系图谱</h2>
              <small>查看当前资料与库内资料的引用与关联关系。</small>
            </div>
          </div>
          <PaperGraphPanel :graph="graph" />
        </div>

        <div v-else class="detail-pane-body detail-pane-card detail-panel">
          <div class="detail-panel-head">
            <div>
              <h2>参考文献与匹配结果</h2>
              <small>查看原始参考文献与匹配结果。</small>
            </div>
            <button class="app-btn secondary" type="button" @click="activeTab = 'graph'">查看图谱</button>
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
        </div>
      </section>
    </template>

    <div v-else class="detail-pane">
      <div class="detail-pane-body empty-card">未找到对应资料，请返回资料库重新选择。</div>
    </div>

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
        <el-form-item label="阅读概览">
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

import { getPaperDetail, getPaperGraph, updatePaper } from '@/modules/papers/api/papers'
import PaperDetailWorkbenchPanel from '@/modules/papers/components/PaperDetailWorkbenchPanel.vue'
import PaperGraphPanel from '@/modules/papers/components/PaperGraphPanel.vue'
import { getParseStatusMeta } from '@/modules/papers/utils/papers'
import { writeWorkbenchHandoff } from '@/modules/workbench/utils/workbenchHandoff.js'

const props = defineProps({
  paperId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()

const tabs = [
  { value: 'overview', label: '概览' },
  { value: 'summary', label: '阅读摘要' },
  { value: 'graph', label: '关系图谱' },
  { value: 'qa', label: '问答' },
  { value: 'references', label: '参考文献' },
]

const paper = ref(null)
const graph = ref(null)
const activeTab = ref('overview')
const editDialogVisible = ref(false)

const loading = reactive({
  detail: false,
  save: false,
})

const formState = reactive(createFormState())

watch(
  () => props.paperId,
  async () => {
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
    const [detail, graphPayload] = await Promise.all([getPaperDetail(props.paperId), getPaperGraph(props.paperId)])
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

function handleTransferToWorkbench(payload) {
  writeWorkbenchHandoff({
    ...payload,
    transferredAt: new Date().toISOString(),
  })

  router.push({
    name: 'workbench',
    query: {
      paperId: String(payload.paperId || props.paperId),
      handoff: String(Date.now()),
    },
  })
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
.detail-page {
  height: 100vh;
  min-height: 0;
  display: grid;
  grid-template-rows: 64px minmax(0, 1fr);
  background: var(--bg);
}

.detail-topbar {
  min-height: 64px;
  padding: 0 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  border-bottom: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(10px);
}

.paper-top {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 12px;
}

.paper-mark {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  background: var(--primary-soft);
  color: var(--primary);
  display: grid;
  place-items: center;
  font-size: 14px;
  font-weight: 850;
}

.paper-top-title {
  min-width: 0;
}

.paper-top-title strong {
  display: block;
  max-width: 760px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text);
  font-size: 15px;
  font-weight: 760;
}

.paper-top-title span {
  display: block;
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 9px;
  white-space: nowrap;
}

.detail-stage {
  min-height: 0;
  overflow: hidden;
}

.detail-pane {
  min-height: 0;
  display: grid;
  grid-template-rows: 46px minmax(0, 1fr);
}

.detail-pane-tabs {
  display: flex;
  align-items: end;
  gap: 24px;
  padding: 0 26px;
  background: #fff;
  border-bottom: 1px solid var(--line-soft);
}

.detail-pane-tab {
  height: 46px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--muted);
  font-size: 14px;
  font-weight: 800;
  position: relative;
}

.detail-pane-tab.active {
  color: var(--primary);
}

.detail-pane-tab.active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2px;
  border-radius: 999px;
  background: var(--primary);
}

.detail-pane-body {
  min-height: 0;
  overflow: auto;
  padding: 18px 22px 20px;
}

.detail-loading {
  min-height: 0;
}

.detail-summary-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(320px, 0.8fr);
  gap: 16px;
}

.detail-pane-card {
  padding: 18px;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: #fff;
}

.detail-card h2,
.detail-pane-card h2 {
  margin: 0 0 12px;
  font-size: 18px;
}

.detail-summary-main p,
.detail-points p {
  margin: 0;
  color: var(--text-soft);
  line-height: 1.75;
}

.detail-meta-list,
.detail-points {
  display: grid;
  gap: 12px;
}

.detail-meta-list div,
.detail-points div {
  display: grid;
  gap: 4px;
}

.detail-meta-list strong,
.detail-points strong {
  font-size: 13px;
  color: var(--text);
}

.detail-meta-list span {
  color: var(--muted);
  line-height: 1.55;
}

.detail-panel {
  display: grid;
  gap: 16px;
}

.detail-panel-head {
  min-height: 52px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.detail-panel-head h2 {
  margin: 0;
  font-size: 18px;
}

.detail-panel-head small {
  color: var(--muted);
}

.reference-item {
  align-items: flex-start;
}

.raw-reference {
  margin-top: 8px;
}

@media (max-width: 1180px) {
  .detail-summary-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 960px) {
  .detail-topbar {
    align-items: flex-start;
    flex-direction: column;
    padding: 12px 16px;
  }

  .detail-page {
    grid-template-rows: auto minmax(0, 1fr);
  }

  .detail-pane-tabs {
    gap: 18px;
    overflow-x: auto;
  }
}
</style>
