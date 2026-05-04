<template>
  <div class="reader-layout">
    <section v-if="loading" class="reader-stage loading-stage">
      <el-skeleton animated :rows="10" />
    </section>

    <aside v-if="paper" class="reader-sidebar">
      <p class="eyebrow">Reader</p>
      <h3>{{ paper.title }}</h3>
      <p class="reader-meta">
        {{ paper.authors || '作者待补充' }}
        <span v-if="paper.publicationYear"> · {{ paper.publicationYear }}</span>
      </p>

      <div class="reader-actions">
        <el-button plain @click="goDetail">回到资料页</el-button>
        <el-button type="primary" @click="openFile">新窗口打开原文</el-button>
      </div>

      <div class="reader-panel">
        <h4>阅读梗概</h4>
        <p>{{ paper.aiSummary || paper.abstractText || '当前资料还没有结构化摘要。' }}</p>
      </div>

      <div class="reader-panel">
        <h4>研究问题</h4>
        <p>{{ paper.summaryProblem || '暂无' }}</p>
      </div>

      <div class="reader-panel">
        <h4>核心方法</h4>
        <p>{{ paper.summaryMethod || '暂无' }}</p>
      </div>

      <div class="reader-panel">
        <h4>关键词</h4>
        <div class="keyword-row">
          <span v-for="keyword in paper.keywords" :key="keyword" class="keyword-pill">{{ keyword }}</span>
          <span v-if="paper.keywords.length === 0" class="muted-inline">暂无关键词</span>
        </div>
      </div>
    </aside>

    <section class="reader-stage">
      <div class="reader-toolbar">
        <div>
          <strong>原文预览</strong>
          <p>如果浏览器内嵌 PDF 受限，可以直接点击右上角按钮在新窗口打开。</p>
        </div>
      </div>

      <iframe :src="`${fileUrl}#toolbar=1&navpanes=0`" title="论文原文预览" class="pdf-frame"></iframe>
    </section>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'

import { getPaperDetail, getPaperFileUrl } from '@/api/papers'

const props = defineProps({
  paperId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()
const paper = ref(null)
const loading = ref(false)

const fileUrl = computed(() => getPaperFileUrl(props.paperId))

watch(
  () => props.paperId,
  async () => {
    loading.value = true
    try {
      paper.value = await getPaperDetail(props.paperId)
    } finally {
      loading.value = false
    }
  },
  { immediate: true },
)

function goDetail() {
  router.push({ name: 'paper-detail', params: { paperId: props.paperId } })
}

function openFile() {
  window.open(fileUrl.value, '_blank', 'noopener')
}
</script>

<style scoped>
.reader-layout {
  display: grid;
  grid-template-columns: 360px minmax(0, 1fr);
  gap: 22px;
}

.loading-stage {
  grid-column: 1 / -1;
}

.reader-sidebar,
.reader-stage {
  padding: 24px;
  border-radius: 28px;
  background: rgba(255, 252, 246, 0.88);
  border: 1px solid rgba(44, 82, 65, 0.08);
  box-shadow: 0 18px 40px rgba(44, 82, 65, 0.08);
}

.reader-sidebar h3,
.reader-panel h4 {
  margin: 0;
}

.reader-meta {
  margin: 12px 0 0;
  color: var(--muted-text);
  line-height: 1.75;
}

.reader-actions {
  display: flex;
  gap: 12px;
  margin: 22px 0;
  flex-wrap: wrap;
}

.reader-panel + .reader-panel {
  margin-top: 14px;
}

.reader-panel p {
  margin: 10px 0 0;
  color: var(--muted-text);
  line-height: 1.75;
}

.reader-toolbar {
  margin-bottom: 16px;
}

.reader-toolbar p {
  margin: 8px 0 0;
  color: var(--muted-text);
}

.pdf-frame {
  width: 100%;
  min-height: 78vh;
  border: 0;
  border-radius: 18px;
  background: rgba(240, 240, 240, 0.8);
}

.keyword-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 12px;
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

@media (max-width: 1100px) {
  .reader-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .reader-sidebar,
  .reader-stage {
    padding: 20px;
  }
}
</style>
