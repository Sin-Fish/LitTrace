<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>工作台</h1>
        <p class="desc">这里用于基于资料库发起集中提问。你可以按单篇、关联资料或全库范围组织一次问答。</p>
      </div>
      <span class="route-pill">/workbench</span>
    </header>

    <div class="workbench-grid">
      <aside class="panel pad">
        <h2>问答范围</h2>
        <div class="scope-stack">
          <label class="field-label">
            <span>范围</span>
            <select v-model="scope" class="toolbar-select">
              <option value="CURRENT_PAPER">当前资料</option>
              <option value="RELATED_PAPERS">当前资料 + 关联资料</option>
              <option value="ENTIRE_LIBRARY">全库问答</option>
            </select>
          </label>

          <label v-if="scope !== 'ENTIRE_LIBRARY'" class="field-label">
            <span>聚焦资料</span>
            <select v-model="selectedPaperId" class="toolbar-select">
              <option v-for="paper in papers" :key="paper.id" :value="paper.id">{{ paper.title }}</option>
            </select>
          </label>
        </div>

        <div class="seed-prompts">
          <button
            v-for="prompt in promptSeeds"
            :key="prompt"
            class="prompt-chip"
            type="button"
            @click="question = prompt"
          >
            {{ prompt }}
          </button>
        </div>
      </aside>

      <section class="panel pad qa-stage">
        <div class="qa-stage-head">
          <div>
            <h2>资料库问答</h2>
            <p class="desc">问题会交给后端检索链，答案尽量附带证据片段，方便回到资料核对。</p>
          </div>
          <button class="app-btn secondary" type="button" @click="goLibrary">浏览资料库</button>
        </div>

        <textarea
          v-model="question"
          class="toolbar-textarea question-box"
          placeholder="例如：资料库里哪篇论文更适合做 RAG 与引用图谱结合的系统基础？"
        ></textarea>

        <div class="toolbar qa-submit-row">
          <span class="meta">
            当前范围：{{ scopeLabel }}
            <span v-if="scope !== 'ENTIRE_LIBRARY' && activePaper"> · 聚焦：{{ activePaper.title }}</span>
          </span>
          <button class="app-btn" type="button" :disabled="loadingAsk" @click="submitQuestion">
            {{ loadingAsk ? '问答中' : '开始提问' }}
          </button>
        </div>

        <div v-if="answer" class="answer-block">
          <h2>回答</h2>
          <p>{{ answer.answer }}</p>
        </div>

        <div v-if="answer?.evidences?.length" class="panel evidence-panel">
          <div class="panel-head">
            <div>
              <h2>证据来源</h2>
              <small>{{ answer.evidences.length }} 条片段</small>
            </div>
          </div>
          <div class="list">
            <div
              v-for="evidence in answer.evidences"
              :key="`${evidence.paperId}-${evidence.pageNo}-${evidence.score}`"
              class="item evidence-item"
            >
              <div>
                <button class="title-link" type="button" @click="goPaperDetail(evidence.paperId)">
                  {{ evidence.paperTitle }}
                </button>
                <div class="meta">
                  {{ evidence.sectionTitle || '正文切片' }}
                  <span v-if="evidence.pageNo"> · 第 {{ evidence.pageNo }} 页</span>
                  · 相关度 {{ evidence.score.toFixed(2) }}
                </div>
                <p class="evidence-body">{{ evidence.excerpt }}</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      <aside class="panel">
        <div class="panel-head">
          <div>
            <h2>资料库快照</h2>
            <small>最近上传与高频资料</small>
          </div>
        </div>

        <div v-if="papers.length > 0" class="list">
          <button
            v-for="paper in papers.slice(0, 8)"
            :key="paper.id"
            class="item item-button"
            type="button"
            @click="selectPaper(paper.id)"
          >
            <div>
              <div class="title">{{ paper.title }}</div>
              <div class="meta">{{ paper.authors || '作者待补充' }}</div>
            </div>
            <span class="status-chip" :class="getParseStatusMeta(paper.parseStatus).className">
              {{ getParseStatusMeta(paper.parseStatus).label }}
            </span>
          </button>
        </div>

        <div v-else class="empty-card">还没有可用资料，先上传一批 PDF。</div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import { askQuestion, listPapers } from '@/api/papers'
import { getParseStatusMeta } from '@/utils/papers'

const route = useRoute()
const router = useRouter()

const papers = ref([])
const scope = ref('ENTIRE_LIBRARY')
const selectedPaperId = ref(null)
const question = ref('')
const answer = ref(null)
const loadingAsk = ref(false)

const promptSeeds = [
  '资料库里哪篇论文最适合作为系统设计的理论基础？',
  '如果要补一篇综述，当前资料库最缺哪个方向？',
  '从已有资料中，哪些论文最适合支撑引用图谱设计？',
]

const scopeLabel = computed(() => {
  if (scope.value === 'CURRENT_PAPER') {
    return '当前资料'
  }
  if (scope.value === 'RELATED_PAPERS') {
    return '当前资料 + 关联资料'
  }
  return '全库问答'
})

const activePaper = computed(() => papers.value.find((paper) => paper.id === selectedPaperId.value) || null)

watch(
  () => route.query.paperId,
  (paperId) => {
    if (paperId) {
      selectedPaperId.value = Number(paperId)
      scope.value = 'CURRENT_PAPER'
    }
  },
)

onMounted(async () => {
  const response = await listPapers({ page: 0, size: 24 })
  papers.value = response.items
  if (papers.value.length > 0 && selectedPaperId.value == null) {
    selectedPaperId.value = route.query.paperId ? Number(route.query.paperId) : papers.value[0].id
  }
  if (route.query.paperId) {
    scope.value = 'CURRENT_PAPER'
  }
})

function goLibrary() {
  router.push({ name: 'library' })
}

function goPaperDetail(paperId) {
  router.push({ name: 'paper-detail', params: { paperId } })
}

function selectPaper(paperId) {
  selectedPaperId.value = paperId
  if (scope.value === 'ENTIRE_LIBRARY') {
    scope.value = 'CURRENT_PAPER'
  }
}

async function submitQuestion() {
  if (!question.value.trim()) {
    ElMessage.warning('请先输入问题')
    return
  }
  if (scope.value !== 'ENTIRE_LIBRARY' && !selectedPaperId.value) {
    ElMessage.warning('请先选择一篇聚焦资料')
    return
  }

  loadingAsk.value = true
  try {
    answer.value = await askQuestion({
      paperId: scope.value === 'ENTIRE_LIBRARY' ? null : Number(selectedPaperId.value),
      scope: scope.value,
      question: question.value.trim(),
    })
  } finally {
    loadingAsk.value = false
  }
}
</script>

<style scoped>
.workbench-grid {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr) 320px;
  gap: 14px;
}

.scope-stack {
  display: grid;
  gap: 12px;
}

.field-label {
  display: grid;
  gap: 6px;
}

.field-label span {
  color: var(--muted);
  font-size: 12px;
  font-weight: 600;
}

.seed-prompts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.prompt-chip {
  padding: 8px 10px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--text-soft);
}

.prompt-chip:hover {
  background: #f3f2ef;
}

.qa-stage {
  display: grid;
  gap: 14px;
}

.qa-stage-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.question-box {
  min-height: 170px;
}

.qa-submit-row {
  justify-content: space-between;
}

.answer-block {
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
}

.answer-block p,
.evidence-body {
  margin: 0;
  line-height: 1.75;
  color: var(--text-soft);
}

.evidence-panel {
  overflow: hidden;
}

.evidence-item {
  grid-template-columns: 1fr;
}

.title-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--text);
  font: inherit;
  font-weight: 700;
  text-align: left;
}

.title-link:hover {
  color: var(--primary);
}

@media (max-width: 1280px) {
  .workbench-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .qa-stage-head,
  .qa-submit-row {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
