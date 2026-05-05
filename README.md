# 文脉 / LitTrace

文脉（LitTrace）是一个面向课程项目、毕设预研和学术阅读场景的论文管理与辅助阅读系统。当前仓库围绕方案书中的 MVP 范围，优先实现了三条主线：

- 批量 PDF 入库与异步解析
- 基于参考文献匹配的显式引用图谱
- 面向当前论文、关联论文和全库范围的证据驱动问答

## 项目结构

```text
.
├─ ai-service/      # FastAPI AI 服务：PDF 解析、摘要、RAG 问答
├─ backend/         # Spring Boot 后端：论文、任务、关系、管理接口
├─ frontend/        # Vue 3 前端：主页、资料库、工作台、队列、详情页
├─ docs/            # 方案书、施工文档、前端原型
└─ docker-compose.yml
```

## 当前实现

### 已完成

- PDF 上传、本地存储与解析任务队列
- 论文列表、详情页、原文预览
- 标题、作者、年份、摘要、参考文献、切片抽取
- 阅读摘要与结构化梗概
- 论文间显式引用关系匹配与图谱展示
- 管理端任务前置、暂停、恢复、重试、删除
- 资料库问答与工作台问答
- 问答会话与证据落库
- 推荐候选接口与关系管理接口
- PostgreSQL + pgvector + Flyway 数据底座

### 仍待迭代

- 真实大模型摘要与生成式问答
- `/ai/chunk-embed` 与真实向量检索接入
- `/ai/build-relations` 的 AI 侧关系构建能力
- 推荐候选的真实外部数据来源
- 用户体系、协作能力与权限控制

## 本地启动

### 1. 启动 AI 服务

在 `ai-service` 目录执行：

```powershell
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

### 2. 启动后端

在仓库根目录执行：

```powershell
$env:GRADLE_USER_HOME = "$PWD\.gradle-home"
$env:AI_SERVICE_BASE_URL = "http://127.0.0.1:8000"
.\gradlew :backend:bootRun --no-daemon --console=plain
```

当前默认配置仍沿用已有本地数据库名 `aireader`，这是为了兼容你已经跑起来的 PostgreSQL / H2 数据环境。

如果本机 PostgreSQL 已配置好，可直接使用默认值：

```text
jdbc:postgresql://localhost:5432/aireader
username: postgres
password: postgres
```

### 3. 启动前端

在 `frontend` 目录执行：

```powershell
npm install
npm run dev
```

默认访问地址：

- 前端：[http://localhost:3000](http://localhost:3000)
- 后端：[http://localhost:8080](http://localhost:8080)
- AI 服务：[http://localhost:8000](http://localhost:8000)

## Docker

如需使用容器编排：

```powershell
docker-compose up --build
```

## 命名说明

- 中文名：`文脉`
- 英文译名：`LitTrace`

当前这轮已经把对外品牌、页面标题和项目元信息切换到 `文脉 / LitTrace`。为了避免打断现有运行环境，数据库名、Java 包路径和部分历史内部标识暂时保留，后续可以再做一轮彻底的内部命名迁移。
