<template>
  <section class="surface-card qa-panel">
    <div class="section-heading">
      <div>
        <p class="eyebrow">RAG QA</p>
        <h2>证据驱动问答</h2>
      </div>
      <el-select v-model="scope" class="scope-select">
        <el-option label="当前论文" value="CURRENT_PAPER" />
        <el-option label="关联论文" value="RELATED_PAPERS" />
        <el-option label="全库问答" value="ENTIRE_LIBRARY" />
      </el-select>
    </div>

    <el-input
      v-model="question"
      type="textarea"
      :rows="4"
      resize="none"
      placeholder="例如：这篇论文的核心贡献是什么？与它引用的方法相比有什么不同？"
    />

    <div class="qa-actions">
      <span class="muted-text">
        回答会尽量附带原文片段；当前本地 MVP 采用证据检索与抽取式总结，后续可直接接入大模型生成。
      </span>
      <el-button type="primary" :loading="loading" :disabled="!paper" @click="submitQuestion">
        提交问题
      </el-button>
    </div>

    <template v-if="answer">
      <article class="answer-card">
        <h3>回答</h3>
        <pre>{{ answer.answer }}</pre>
      </article>

      <article class="evidence-card">
        <div class="evidence-heading">
          <h3>证据来源</h3>
          <span class="muted-text">{{ answer.evidences.length }} 条</span>
        </div>
        <div class="evidence-list">
          <div v-for="evidence in answer.evidences" :key="`${evidence.paperId}-${evidence.pageNo}-${evidence.score}`" class="evidence-item">
            <div class="evidence-title">
              <strong>{{ evidence.paperTitle }}</strong>
              <el-tag size="small" round>{{ evidence.score.toFixed(2) }}</el-tag>
            </div>
            <p class="muted-text">
              {{ evidence.sectionTitle || '正文切片' }}
              <span v-if="evidence.pageNo"> · 第 {{ evidence.pageNo }} 页</span>
            </p>
            <p>{{ evidence.excerpt }}</p>
          </div>
        </div>
      </article>
    </template>
  </section>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  paper: {
    type: Object,
    default: null,
  },
  answer: {
    type: Object,
    default: null,
  },
  loading: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['submit'])

const scope = ref('CURRENT_PAPER')
const question = ref('')

watch(
  () => props.paper?.id,
  () => {
    if (!props.paper) {
      scope.value = 'CURRENT_PAPER'
    }
  },
)

function submitQuestion() {
  if (!question.value.trim()) {
    ElMessage.warning('请输入问题')
    return
  }
  emit('submit', {
    scope: scope.value,
    question: question.value.trim(),
  })
}
</script>

<style scoped>
.qa-panel {
  display: grid;
  gap: 18px;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.scope-select {
  width: 180px;
}

.qa-actions {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.answer-card,
.evidence-card {
  padding: 20px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(44, 82, 65, 0.12);
}

.answer-card pre {
  white-space: pre-wrap;
  font-family: inherit;
  line-height: 1.8;
  color: var(--primary-text);
}

.evidence-heading {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.evidence-list {
  display: grid;
  gap: 12px;
}

.evidence-item {
  padding: 16px;
  border-radius: 16px;
  background: rgba(239, 244, 235, 0.76);
}

.evidence-title {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: center;
  margin-bottom: 6px;
}

.muted-text {
  color: var(--muted-text);
}

@media (max-width: 720px) {
  .section-heading,
  .qa-actions,
  .evidence-title {
    flex-direction: column;
    align-items: flex-start;
  }

  .scope-select {
    width: 100%;
  }
}
</style>
