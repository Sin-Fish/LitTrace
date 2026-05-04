<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>原文阅读</h1>
        <p class="desc">左侧是 PDF，右侧是辅助面板。阅读时可以切换梗概、问答、引用和元数据。</p>
      </div>
      <div class="reader-header-actions">
        <button class="app-btn secondary" type="button" @click="goDetail">返回详情</button>
        <button class="app-btn" type="button" @click="openFile">新窗口打开原文</button>
      </div>
    </header>

    <section v-if="loading" class="panel pad">
      <el-skeleton animated :rows="10" />
    </section>

    <div v-else-if="paper" class="reader-grid">
      <section class="pdf-view">
        <iframe
          v-if="previewUrl"
          :src="`${previewUrl}#toolbar=1&navpanes=0`"
          title="论文原文预览"
          class="pdf-frame"
        ></iframe>
        <div v-else class="pdf-empty">
          <h2>原文暂时无法预览</h2>
          <p>{{ fileError || '正在准备预览内容。' }}</p>
        </div>
      </section>

      <aside class="reader-side">
        <div class="mini-tabs">
          <button
            v-for="tab in miniTabs"
            :key="tab.value"
            type="button"
            :class="{ active: activeMiniTab === tab.value }"
            @click="activeMiniTab = tab.value"
          >
            {{ tab.label }}
          </button>
        </div>

        <div class="reader-body">
          <div v-if="activeMiniTab === 'summary'" class="reader-panel">
            <h2>当前论文梗概</h2>
            <p class="desc">{{ paper.aiSummary || paper.abstractText || '当前资料还没有结构化摘要。' }}</p>

            <section class="reader-block">
              <h3>研究问题</h3>
              <p>{{ paper.summaryProblem || '暂无' }}</p>
            </section>

            <section class="reader-block">
              <h3>核心方法</h3>
              <p>{{ paper.summaryMethod || '暂无' }}</p>
            </section>

            <section class="reader-block">
              <h3>主要结论</h3>
              <p>{{ paper.summaryConclusion || '暂无' }}</p>
            </section>
          </div>

          <div v-else-if="activeMiniTab === 'qa'" class="reader-panel">
            <h2>基于当前论文提问</h2>
            <textarea
              v-model="readerQuestion"
              class="toolbar-textarea"
              placeholder="例如：这篇论文的核心创新点是什么？"
            ></textarea>
            <button class="app-btn full-width" type="button" :disabled="asking" @click="submitReaderQuestion">
              {{ asking ? '正在问答...' : '基于当前论文回答' }}
            </button>

            <div v-if="readerAnswer" class="reader-answer">
              <h3>回答</h3>
              <p>{{ readerAnswer.answer }}</p>
              <div class="evidence-list">
                <div
                  v-for="evidence in readerAnswer.evidences"
                  :key="`${evidence.paperId}-${evidence.pageNo}-${evidence.score}`"
                  class="evidence-item"
                >
                  <strong>{{ evidence.paperTitle }}</strong>
                  <p class="meta">
                    {{ evidence.sectionTitle || '正文切片' }}
                    <span v-if="evidence.pageNo"> · 第 {{ evidence.pageNo }} 页</span>
                  </p>
                  <p>{{ evidence.excerpt }}</p>
                </div>
              </div>
            </div>
          </div>

          <div v-else-if="activeMiniTab === 'citation'" class="reader-panel">
            <h2>相关引用</h2>
            <div v-if="paper.references?.length" class="evidence-list">
              <div
                v-for="reference in paper.references.slice(0, 6)"
                :key="reference.id || reference.rawReference || reference.refTitle"
                class="evidence-item"
              >
                <strong>{{ reference.refTitle || reference.matchedPaperTitle || '未命名参考文献' }}</strong>
                <p class="meta">
                  {{ reference.refYear || '年份未知' }}
                  <span v-if="reference.matchedPaperTitle"> · 已匹配到库内资料</span>
                </p>
                <p>{{ reference.rawReference || '当前没有更长的引用原文。' }}</p>
              </div>
            </div>
            <div v-else class="empty-card">当前资料还没有提取到参考文献。</div>
          </div>

          <div v-else class="reader-panel">
            <h2>元数据</h2>
            <div class="metadata-list">
              <p><strong>标题：</strong>{{ paper.title }}</p>
              <p><strong>作者：</strong>{{ paper.authors || '待补充' }}</p>
              <p><strong>年份：</strong>{{ paper.publicationYear || '未知' }}</p>
              <p><strong>来源：</strong>{{ paper.venue || '未知' }}</p>
              <p><strong>状态：</strong>{{ getParseStatusMeta(paper.parseStatus).label }}</p>
              <p><strong>文件：</strong>{{ paper.originalFileName || '原始文件名缺失' }}</p>
            </div>
          </div>
        </div>
      </aside>
    </div>

    <div v-else class="empty-card">未找到对应资料，请返回资料库重新选择。</div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import { askQuestion, getPaperDetail, getPaperFileUrl } from '@/api/papers'
import { getParseStatusMeta } from '@/utils/papers'

const props = defineProps({
  paperId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()
const paper = ref(null)
const loading = ref(false)
const asking = ref(false)
const activeMiniTab = ref('summary')
const readerQuestion = ref('')
const readerAnswer = ref(null)
const previewUrl = ref('')
const fileError = ref('')

const miniTabs = [
  { value: 'summary', label: '梗概' },
  { value: 'qa', label: '问答' },
  { value: 'citation', label: '引用' },
  { value: 'metadata', label: '元数据' },
]

watch(
  () => props.paperId,
  async () => {
    loading.value = true
    activeMiniTab.value = 'summary'
    readerQuestion.value = ''
    readerAnswer.value = null
    revokePreviewUrl()
    fileError.value = ''
    try {
      paper.value = await getPaperDetail(props.paperId)
      await loadPreviewFile()
    } finally {
      loading.value = false
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  revokePreviewUrl()
})

function goDetail() {
  router.push({ name: 'paper-detail', params: { paperId: props.paperId } })
}

function openFile() {
  window.open(getPaperFileUrl(props.paperId), '_blank', 'noopener')
}

async function loadPreviewFile() {
  try {
    const response = await fetch(getPaperFileUrl(props.paperId))
    if (!response.ok) {
      fileError.value = await extractErrorMessage(response)
      return
    }
    const blob = await response.blob()
    previewUrl.value = URL.createObjectURL(blob)
  } catch (error) {
    fileError.value = error.message || '原文预览加载失败'
  }
}

async function extractErrorMessage(response) {
  try {
    const payload = await response.json()
    return payload?.message || '原文预览加载失败'
  } catch {
    return '原文预览加载失败'
  }
}

function revokePreviewUrl() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = ''
  }
}

async function submitReaderQuestion() {
  if (!readerQuestion.value.trim()) {
    ElMessage.warning('请先输入问题')
    return
  }

  asking.value = true
  try {
    readerAnswer.value = await askQuestion({
      paperId: Number(props.paperId),
      scope: 'CURRENT_PAPER',
      question: readerQuestion.value.trim(),
    })
  } finally {
    asking.value = false
  }
}
</script>

<style scoped>
.reader-header-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.reader-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 350px;
  gap: 12px;
  height: calc(100vh - 58px - 96px);
  min-height: 640px;
}

.pdf-view {
  overflow: hidden;
  border: 1px solid var(--line-strong);
  border-radius: var(--radius);
  background: #e7e4dd;
}

.pdf-frame {
  width: 100%;
  height: 100%;
  min-height: 640px;
  border: 0;
}

.pdf-empty {
  height: 100%;
  min-height: 640px;
  padding: 24px;
  background: #fff;
}

.pdf-empty h2 {
  margin-bottom: 8px;
}

.pdf-empty p {
  margin: 0;
  color: var(--muted);
  line-height: 1.7;
}

.reader-side {
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
}

.mini-tabs {
  display: flex;
  border-bottom: 1px solid var(--line);
}

.mini-tabs button {
  flex: 1;
  min-height: 38px;
  border: 0;
  background: transparent;
  color: var(--muted);
  font-size: 12px;
  font-weight: 650;
}

.mini-tabs button.active {
  color: var(--primary);
  background: var(--primary-soft);
}

.reader-body {
  overflow: auto;
  padding: 14px;
}

.reader-panel {
  display: grid;
  gap: 12px;
}

.reader-block {
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fbfaf8;
}

.reader-block h3,
.reader-answer h3 {
  margin-bottom: 8px;
}

.reader-block p,
.reader-answer p,
.evidence-item p {
  margin: 0;
  line-height: 1.7;
  color: var(--text-soft);
}

.full-width {
  width: 100%;
}

.reader-answer {
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
}

.evidence-list {
  display: grid;
  gap: 10px;
}

.evidence-item {
  padding: 10px;
  border-left: 3px solid #cbd5df;
  background: #fbfaf8;
}

.metadata-list p {
  margin: 0 0 8px;
  line-height: 1.6;
}

@media (max-width: 1160px) {
  .reader-grid {
    grid-template-columns: 1fr;
    height: auto;
  }

  .pdf-frame,
  .pdf-empty {
    min-height: 72vh;
  }
}
</style>
