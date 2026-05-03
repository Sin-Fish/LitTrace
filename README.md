# AIReader

AIReader 是一个面向课程项目和毕设预研的学术论文管理与辅助阅读系统。当前仓库围绕方案书中的 MVP 范围实现了三条主线：

- 批量 PDF 入库与异步解析：上传后自动生成论文主记录、解析任务、摘要、切片与参考文献。
- 显式引用图谱：只基于可验证的参考文献匹配建立 `CITES` 关系，不让 AI 猜关系。
- 证据驱动问答：支持当前论文、关联论文、全库三种范围的检索式问答，并返回证据片段。

## 项目结构

```text
.
├─ ai-service/     # FastAPI AI 服务：PDF 解析、摘要、RAG
├─ backend/        # Spring Boot 主后端：论文、任务、关系、管理接口
├─ frontend/       # Vue 3 前端：论文库、详情、图谱、问答、任务面板
├─ docs/           # 方案书与项目约定
└─ docker-compose.yml
```

## 当前 MVP 实现范围

### 已完成

- 批量 PDF 上传与本地文件存储
- 论文列表、详情页、解析状态展示
- 自动提取标题、作者、年份、摘要、参考文献
- 结构化阅读摘要
- 基于标题相似度和年份约束的显式引用匹配
- 单篇论文图谱视图
- 当前论文 / 关联论文 / 全库问答
- 管理端任务列表、失败重试、元数据人工修正

### 刻意留给后续迭代

- 真正的大模型摘要生成
- 向量数据库（当前使用本地 TF-IDF 检索保持接口稳定）
- 细粒度实体图谱
- 用户认证与权限体系
- 标签管理和多人协作

## 为什么这样实现

方案书要求 `Spring Boot 管业务，FastAPI 管 AI`。因此仓库没有把 AI 逻辑直接塞进 Java，而是保持清晰分工：

- `backend` 负责论文主数据、任务调度、文件路径、引用关系持久化、管理端接口。
- `ai-service` 负责 PDF 解析、摘要提炼、切片构建和问答检索。
- `frontend` 只围绕论文库、图谱、问答和任务看板组织页面，不再保留模板演示页、登录/聊天占位页。

## 本地启动

### 1. 启动 AI 服务

在 `ai-service` 目录中执行：

```powershell
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

说明：

- 本地 Python 需要有 `fastapi / uvicorn / scikit-learn`。
- `pypdf` 如果本地没有，当前代码会优先复用 Codex 自带运行时里的 `pypdf`。

### 2. 启动 Spring Boot 后端

在仓库根目录执行：

```powershell
$env:GRADLE_USER_HOME = "$PWD\\.gradle-home"
.\gradlew :backend:bootRun
```

默认使用本地 H2 文件数据库，数据会写入 `./data/aireader`。如果你要切回 PostgreSQL，只需要覆盖以下环境变量：

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/aireader"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "postgres"
$env:DB_DRIVER = "org.postgresql.Driver"
```

### 3. 启动前端

在 `frontend` 目录执行：

```powershell
npm install
npm run dev
```

默认访问地址：

- 前端：`http://localhost:3000`
- 后端：`http://localhost:8080`
- AI 服务：`http://localhost:8000`

## Docker 启动

```powershell
docker-compose up --build
```

容器编排包含：

- `postgres`
- `ai-service`
- `backend`
- `frontend`

## 关键实现说明

### 1. 为什么没有“假装上向量库”

当前环境里优先保证可运行和可验证，所以问答部分用本地 TF-IDF 检索来完成候选召回与证据排序，但接口层已经按 `AI 服务 -> 检索 -> 证据` 组织好。后续接 FAISS / Chroma 时，Spring Boot 的调用方式和前端展示结构都不用推翻。

### 2. 为什么引用匹配放在后端

引用匹配依赖库内现有论文数据和关系持久化。把它放在 Spring Boot 层可以让 AI 服务专注“抽取”，后端专注“库内校验与落库”，职责更稳定。

### 3. 为什么默认 H2

模板工程原来强依赖 PostgreSQL，但这会增加第一次启动成本。当前 MVP 默认 H2 文件库，便于本地演示；同时保留 PostgreSQL 驱动和 Docker 编排，后续切换数据库不会影响业务代码。
