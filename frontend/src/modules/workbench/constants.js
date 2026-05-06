export const STORAGE_KEY = 'littrace-workbench-sessions-v3'
export const HANDOFF_STORAGE_KEY = 'littrace-workbench-handoff-v1'

export const promptSeeds = [
  '资料库里哪些论文适合作为 RAG 与引用图谱结合的基础？',
  '如果要补一篇综述，当前资料库最缺哪个方向？',
  '哪些论文最适合支撑引用图谱设计？',
  '对比 DKT、AKT、KTP 的核心建模思路和适用场景。',
]

export const scopeOptions = [
  { value: 'CURRENT_PAPER', label: '当前论文' },
  { value: 'RELATED_PAPERS', label: '关联资料' },
  { value: 'ENTIRE_LIBRARY', label: '全库问答' },
]
