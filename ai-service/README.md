# AIReader AI Service

该服务负责：

- PDF 文本抽取与基础元数据提取
- 阅读摘要与结构化摘要生成
- 论文切片构建
- 证据驱动问答

当前实现是“本地可跑的 MVP 版本”：

- PDF 解析使用 `pypdf`
- 问答检索使用 `scikit-learn` 的 TF-IDF 相似度
- 摘要使用抽取式规则生成

后续如果要切换为真实大模型和向量库，只需要替换 `app/services` 下的实现，不需要改 Spring Boot 接口契约。
