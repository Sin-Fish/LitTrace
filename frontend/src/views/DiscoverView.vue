<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>推荐发现</h1>
      </div>
      <span class="route-pill">/discover</span>
    </header>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h2>可能相关</h2>
          <small>根据资料库主题整理</small>
        </div>
        <button class="app-btn ghost" type="button" @click="goLibrary">返回资料库</button>
      </div>

      <div class="recommendation-list">
        <article v-for="item in recommendationCards" :key="item.title" class="recommendation-card">
          <div class="recommendation-top">
            <span class="tag-chip primary">{{ item.kind }}</span>
            <span class="meta">{{ item.source }}</span>
          </div>
          <h3>{{ item.title }}</h3>
          <p>{{ item.reason }}</p>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import { listPapers } from '@/api/papers'

const router = useRouter()
const papers = ref([])

const themeSeeds = computed(() => {
  const seen = new Set()
  const seeds = []

  papers.value.forEach((paper) => {
    ;(paper.keywords || []).forEach((keyword) => {
      const normalized = (keyword || '').trim()
      if (!normalized || seen.has(normalized)) {
        return
      }
      seen.add(normalized)
      seeds.push(normalized)
    })
  })

  return seeds.slice(0, 6)
})

const recommendationCards = computed(() => {
  if (themeSeeds.value.length === 0) {
    return [
      {
        kind: '推荐',
        source: '资料库',
        title: '上传资料后生成推荐内容',
        reason: '这里会根据资料主题展示可能相关的论文与书目。',
      },
    ]
  }

  return themeSeeds.value.map((seed, index) => ({
    kind: index % 2 === 0 ? '推荐论文' : '推荐书目',
    source: `主题 · ${seed}`,
    title: index % 2 === 0 ? `围绕 ${seed} 的继续阅读` : `围绕 ${seed} 的补充书单`,
    reason: '可作为当前主题的延伸阅读入口。',
  }))
})

onMounted(async () => {
  const response = await listPapers({ page: 0, size: 24 })
  papers.value = response.items
})

function goLibrary() {
  router.push({ name: 'library' })
}
</script>

<style scoped>
.recommendation-list {
  display: grid;
  gap: 12px;
  padding: 14px;
}

.recommendation-card {
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
  display: grid;
  gap: 10px;
}

.recommendation-card h3 {
  margin: 0;
  font-size: 15px;
}

.recommendation-card p {
  margin: 0;
  color: var(--muted);
  line-height: 1.65;
}

.recommendation-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: center;
}
</style>
