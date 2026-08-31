# Multi-Agent E-Commerce Java

[![CI](https://github.com/Left-William/multi-agent-ecommerce-java/actions/workflows/ci.yml/badge.svg)](https://github.com/Left-William/multi-agent-ecommerce-java/actions/workflows/ci.yml)

一个可降级、可观测、可测试的电商推荐 Agent 编排服务。项目使用 Java 17、Spring Boot 和 Spring AI，将用户画像、商品排序、库存校验、营销文案拆成边界清晰的 Agent，并由统一执行层处理超时、重试、任务取消和降级。

项目默认使用确定性模板生成文案，不需要 API Key 即可完整运行；配置 OpenAI 兼容接口后，可无侵入切换到 LLM 文案生成。

## 设计亮点

- **强类型 Agent 边界**：每个 Agent 使用明确的输入、输出类型，避免 `Map<String, Object>` 和运行时强转。
- **统一可靠性策略**：`AgentRunner` 集中实现指数退避、硬超时、任务取消、Fallback 与 Micrometer 指标。
- **并行 DAG 编排**：画像和排序串行保证数据依赖；库存与文案并行执行，聚合阶段统一过滤不可售商品及无效文案。
- **稳定实验分桶**：SHA-256 一致性哈希保证同一用户稳定进入同一实验组，并让实验策略真正参与排序。
- **诚实的离线模式**：无外部服务时仍能运行完整流程；未实现的数据库、向量检索不写进技术栈。
- **可验证工程质量**：单元测试、全链路集成测试、参数校验、结构化错误、Actuator、Prometheus 和 GitHub Actions 均已配置。

## 架构

```mermaid
flowchart LR
    API[REST API] --> EXP[Experiment Service]
    API --> ORCH[Recommendation Orchestrator]
    EXP --> ORCH
    ORCH --> RUNNER[Agent Runner]
    RUNNER --> PROFILE[User Profile Agent]
    PROFILE --> RANK[Product Recommendation Agent]
    RANK --> INVENTORY[Inventory Agent]
    RANK --> COPY[Marketing Copy Agent]
    INVENTORY --> AGG[Result Aggregation]
    COPY --> AGG
    AGG --> API
    RUNNER -. retry / timeout / fallback .-> METRICS[Micrometer]
```

详细设计、失败语义和并发取舍见 [架构文档](docs/architecture.md) 与 [设计决策](docs/design-decisions.md)。

## 快速开始

要求：JDK 17+。项目自带 Maven Wrapper，无需单独安装 Maven。

```bash
git clone https://github.com/Left-William/multi-agent-ecommerce-java.git
cd multi-agent-ecommerce-java

# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

服务启动后：

- 推荐接口：`POST http://localhost:8080/api/v1/recommendations`
- 实验分桶：`GET http://localhost:8080/api/v1/experiments/recommendation-ranking/{userId}`
- 健康检查：`GET http://localhost:8080/actuator/health`
- Prometheus：`GET http://localhost:8080/actuator/prometheus`

## API 示例

```bash
curl -X POST http://localhost:8080/api/v1/recommendations \
  -H "Content-Type: application/json" \
  -d '{
    "user_id": "interview-demo",
    "scene": "homepage",
    "num_items": 3,
    "context": {
      "recent_views": ["手机", "耳机"],
      "average_order_amount": 1200,
      "purchase_count_last30_days": 4,
      "last_purchase_days": 7
    }
  }'
```

响应中除了商品和文案，还会返回：

- `status`：`COMPLETE` 或 `DEGRADED`；
- `experiment`：实验组、桶号和实际排序策略；
- `agent_diagnostics`：每个 Agent 的尝试次数、延迟、置信度及是否使用降级结果。

## 启用 LLM 文案

默认 `SPRING_AI_MODEL_CHAT=none`，使用本地模板。启用 OpenAI 或兼容接口时：

```powershell
Copy-Item .env.example .env
# 编辑 .env：将 SPRING_AI_MODEL_CHAT 改为 openai，并填写 API Key、Base URL 和模型名
docker compose up --build
```

密钥只放在本地 `.env`，该文件已被 Git 忽略。LLM 输出会经过 JSON 边界解析和广告敏感词清洗；调用失败时自动回退到中性文案。

## 测试

```bash
./mvnw --batch-mode --no-transfer-progress verify
```

当前测试覆盖：

- 重试耗尽后的 Fallback；
- Agent 超时和工作线程取消；
- 用户画像特征计算；
- 个性化排序与品牌多样性；
- 营销敏感词清洗；
- A/B 分桶稳定性；
- REST 参数校验与完整 Agent 流程。

## 失败处理

| 故障 | 处理方式 | 对外结果 |
|---|---|---|
| 短暂依赖异常 | 指数退避重试 | 成功则正常返回 |
| 超过 Agent Deadline | 取消工作任务并执行 Fallback | `DEGRADED` |
| LLM 响应为空或 JSON 非法 | 文案 Agent Fallback | 商品推荐仍可用 |
| 库存 Agent 不可用 | 保留候选商品并降低置信度 | `DEGRADED` |
| 请求参数非法 | Bean Validation + 统一异常处理 | HTTP 400 结构化错误 |

## 项目结构

```text
src/main/java/io/github/leftwilliam/ecommerce
├── agent          # Agent 契约、执行器与四个领域 Agent
├── api            # REST 接口与统一异常模型
├── catalog        # 商品目录端口及内存适配器
├── config         # 线程池和可靠性参数
├── copy           # 模板/LLM 文案策略与合规策略
├── domain         # 不可变领域记录
├── experiment     # 稳定分桶与策略选择
└── orchestration  # Agent DAG 与结果聚合
```

## 已知边界

- 商品目录目前是内存适配器，重点展示领域边界和编排，不伪装成生产数据库实现。
- 实验分桶已影响排序策略，但指标回流与显著性分析尚未实现。
- 生产环境还应补充鉴权、分布式追踪、限流，以及基于真实库存源的 Fail-Closed 策略。

## 来源与改造

本项目由公开的[三语言原型](https://github.com/bcefghj/multi-agent-ecommerce-system)演进而来。本仓库仅保留 Java 方向，并重写了类型模型、Agent 执行层、编排流程、测试、部署和文档；原型中不可验证的性能与业务指标未沿用。
