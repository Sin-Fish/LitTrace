<template>
  <section class="qa-panel">
    <div class="qa-header">
      <div>
        <p class="eyebrow">RAG QA</p>
        <h3>证据问答</h3>
      </div>
      <el-select v-model="scope" class="scope-select">
        <el-option label="当前资料" value="CURRENT_PAPER" />
        <el-option label="关联资料" value="RELATED_PAPERS" />
        <el-option label="全库问答" value="ENTIRE_LIBRARY" />
      </el-select>
    </div>

    <el-input
      v-model="question"
      type="textarea"
      :rows="4"
      resize="none"
      placeholder="例如：这篇资料的核心方法是什么？它与被引用论文相比有什么差异？"
    />

    <div class="qa-actions">
      <span class="qa-note">回答会尽量附带证据片段，方便你回到原文核对。</span>
      <el-button type="primary" :loading="loading" @click="submitQuestion">提交问题</el-button>
    </div>

    <template v-if="answer">
      <article class="answer-card">
        <h4>回答</h4>
        <pre>{{ answer.answer }}</pre>
      </article>

      <article class="evidence-card">
        <div class="evidence-header">
          <h4>证据来源</h4>
          <span>{{ answer.evidences.length }} 条</span>
        </div>
        <div class="evidence-list">
          <div
            v-for="evidence in answer.evidences"
            :key="`${evidence.paperId}-${evidence.pageNo}-${evidence.score}`"
            class="evidence-item"
          >
            <div class="evidence-title">
              <strong>{{ evidence.paperTitle }}</strong>
              <el-tag size="small" round>{{ evidence.score.toFixed(2) }}</el-tag>
            </div>
            <p class="evidence-meta">
              {{ evidence.sectionTitle || '正文切片' }}
              <span v-if="evidence.pageNo"> · 第 {{ evidence.pageNo }} 页</span>
            </p>
            <p class="evidence-body">{{ evidence.excerpt }}</p>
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
    scope.value = 'CURRENT_PAPER'
    question.value = ''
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

.qa-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.qa-header h3,
.answer-card h4,
.evidence-card h4 {
  margin: 0;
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

.qa-note,
.evidence-meta,
.evidence-header span {
  color: var(--muted-text);
}

.answer-card,
.evidence-card {
  padding: 20px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(44, 82, 65, 0.1);
}

.answer-card pre {
  margin: 14px 0 0;
  white-space: pre-wrap;
  font-family: inherit;
  line-height: 1.85;
}

.evidence-header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
}

.evidence-list {
  display: grid;
  gap: 12px;
}

.evidence-item {
  padding: 16px;
  border-radius: 18px;
  background: rgba(242, 246, 238, 0.88);
}

.evidence-title {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: center;
}

.evidence-body {
  margin: 8px 0 0;
  line-height: 1.75;
}

@media (max-width: 720px) {
  .qa-header,
  .qa-actions,
  .evidence-header,
  .evidence-title {
    flex-direction: column;
    align-items: flex-start;
  }

  .scope-select {
    width: 100%;
  }
}
</style>
