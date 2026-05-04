<template>
  <div class="page-stack">
    <section class="discover-hero">
      <div>
        <p class="eyebrow">Discover</p>
        <h3>推荐先做成一个独立页面，占位也要像产品功能。</h3>
        <p>
          当前推荐栏还不接真实外部检索，只根据你已有资料的关键词和标题主题生成占位建议。这样主页和资料库结构可以先稳定下来，后续再替换为真实推荐。
        </p>
      </div>
      <el-alert title="当前是占位推荐页，后续可接外部论文检索、图书推荐或主题订阅。" type="info" :closable="false" show-icon />
    </section>

    <section class="panel-card">
      <div class="section-heading">
        <div>
          <p class="eyebrow">Theme Seeds</p>
          <h3>资料库主题种子</h3>
        </div>
      </div>
      <div class="seed-grid">
        <article v-for="seed in themeSeeds" :key="seed.keyword" class="seed-card">
          <span>{{ seed.kind }}</span>
          <strong>{{ seed.keyword }}</strong>
          <p>该主题已经出现在你当前资料库中，可作为推荐入口继续扩展。</p>
        </article>
      </div>
    </section>

    <section class="recommendation-grid">
      <article v-for="item in recommendationCards" :key="item.title" class="panel-card recommendation-card">
        <div class="recommendation-top">
          <el-tag size="small" effect="plain" round>{{ item.kind }}</el-tag>
          <span>{{ item.source }}</span>
        </div>
        <h4>{{ item.title }}</h4>
        <p>{{ item.reason }}</p>
        <el-button text @click="goLibrary">回到资料库继续查看资料</el-button>
      </article>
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
      seeds.push({
        keyword: normalized,
        kind: seeds.length % 2 === 0 ? '论文方向' : '图书方向',
      })
    })
  })

  return seeds.slice(0, 6)
})

const recommendationCards = computed(() => {
  if (themeSeeds.value.length === 0) {
    return [
      {
        kind: '占位推荐',
        source: '等待资料库内容',
        title: '先上传几篇论文，再生成更贴近主题的推荐列表',
        reason: '后续这里可以按关键词、作者、研究方向或引用网络生成真实推荐结果。',
      },
    ]
  }

  return themeSeeds.value.map((seed, index) => ({
    kind: seed.kind,
    source: `资料库主题 · ${seed.keyword}`,
    title: index % 2 === 0 ? `围绕 "${seed.keyword}" 继续扩展相关论文` : `为 "${seed.keyword}" 补一条图书或综述阅读线`,
    reason: `当前资料库已经出现 "${seed.keyword}" 主题，后续可接外部检索、推荐算法或规则引擎，把占位推荐替换成真实结果。`,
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
.page-stack {
  display: grid;
  gap: 22px;
}

.discover-hero,
.panel-card {
  padding: 24px;
  border-radius: 28px;
  background: rgba(255, 252, 246, 0.86);
  border: 1px solid rgba(44, 82, 65, 0.08);
  box-shadow: 0 18px 38px rgba(44, 82, 65, 0.07);
}

.discover-hero {
  display: grid;
  gap: 18px;
}

.discover-hero h3,
.section-heading h3,
.recommendation-card h4 {
  margin: 0;
}

.discover-hero p:last-of-type,
.seed-card p,
.recommendation-card p {
  margin: 12px 0 0;
  color: var(--muted-text);
  line-height: 1.75;
}

.seed-grid,
.recommendation-grid {
  display: grid;
  gap: 16px;
}

.seed-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.seed-card,
.recommendation-card {
  background: rgba(255, 255, 255, 0.74);
}

.seed-card span,
.recommendation-top span {
  color: var(--muted-text);
  font-size: 13px;
}

.seed-card strong {
  display: block;
  margin-top: 10px;
  font-size: 1.1rem;
}

.recommendation-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.recommendation-top {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-bottom: 14px;
}

@media (max-width: 960px) {
  .seed-grid,
  .recommendation-grid {
    grid-template-columns: 1fr;
  }
}
</style>
