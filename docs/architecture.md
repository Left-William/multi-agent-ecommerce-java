# 架构设计

## 1. 目标与边界

系统解决的是“在部分能力失败时仍返回可解释推荐结果”的问题，而不是单纯封装一次 LLM 调用。

核心目标：

1. Agent 之间使用强类型契约，编译期暴露数据边界问题；
2. 编排层表达依赖关系，执行层统一处理可靠性；
3. 任意非关键 Agent 失败时，主流程可以受控降级；
4. 离线模式可重复测试，外部 LLM 作为可替换适配器。

非目标：

- 当前版本不实现真实商品库、库存中心或用户特征平台；
- 不声称未经压测验证的吞吐、延迟或业务提升；
- 不把简单 Java 类包装成“微服务”或“生产级存储”。

## 2. 组件职责

| 组件 | 输入 | 输出 | 责任 |
|---|---|---|---|
| `UserProfileAgent` | 用户与请求上下文 | `UserProfile` | RFM 特征、偏好类目和用户分群 |
| `ProductRecommendationAgent` | 画像、数量、实验策略 | `List<Product>` | 加权排序与品牌多样性 |
| `InventoryAgent` | 候选商品 | `InventoryAssessment` | 可售校验、库存预警、限购建议 |
| `MarketingCopyAgent` | 画像与候选商品 | `List<MarketingCopy>` | 模板/LLM 文案和合规清洗 |
| `AgentRunner` | 任意 `Agent<I,O>` | `AgentExecution<O>` | 重试、Deadline、取消、Fallback、指标 |
| `RecommendationOrchestrator` | API 请求 | 聚合响应 | DAG 调度、结果一致性与状态判定 |

## 3. 请求时序

```mermaid
sequenceDiagram
    participant C as Client
    participant O as Orchestrator
    participant E as Experiment Service
    participant R as Agent Runner
    participant P as Profile Agent
    participant PR as Recommendation Agent
    participant I as Inventory Agent
    participant M as Marketing Agent

    C->>O: POST /recommendations
    O->>E: assign(userId)
    E-->>O: group + strategy
    O->>R: submit(Profile)
    R->>P: execute
    P-->>R: UserProfile
    R-->>O: AgentExecution<UserProfile>
    O->>R: submit(Recommendation)
    R->>PR: execute(profile, strategy)
    PR-->>O: ranked candidates
    par independent post-processing
        O->>R: submit(Inventory)
        R->>I: execute(candidates)
    and
        O->>R: submit(Marketing)
        R->>M: execute(profile, candidates)
    end
    O->>O: filter unavailable products and orphan copies
    O-->>C: COMPLETE or DEGRADED response
```

画像是排序的必要输入，因此两者串行。库存与文案只依赖候选结果，二者并行以缩短关键路径。营销 Agent 可能为随后被库存过滤的商品生成文案；聚合阶段会删除这些孤立文案。这是以少量冗余计算换取较低延迟的明确取舍。

## 4. 可靠性模型

`AgentRunner` 不允许各 Agent 自行复制重试逻辑。执行规则为：

1. 在专用有界线程池执行 Agent；
2. 可重试异常按配置进行指数退避；
3. 到达 Deadline 后先完成降级结果，再中断对应工作任务；
4. 首个完成结果获胜，迟到的成功或异常不能覆盖已返回结果；
5. 将结果统一转换为 `AgentExecution`，并记录 Counter 与 Timer。

降级不是成功。`successful=false`、`fallback_used=true`，编排器据此将总状态标记为 `DEGRADED`。调用方既能获得可用结果，也不会失去故障信号。

## 5. 一致性与实验

实验键由 `experimentId:userId` 组成，经 SHA-256 后映射到 0–99。`Math.floorMod` 避免整型最小值导致负桶。分桶结果直接选择 `BALANCED` 或 `PERSONALIZED` 排序权重，避免“接口返回实验组、业务逻辑却未使用”的伪实验。

聚合层维护两个一致性约束：

- 最终商品必须存在于库存 Agent 的可售集合；
- 最终文案必须引用最终商品集合中的 ID。

## 6. 可观测性

每个 Agent 记录以下 Micrometer 指标：

- `ecommerce.agent.executions{agent,outcome}`；
- `ecommerce.agent.duration{agent,outcome}`。

API 响应提供单次请求的 `agent_diagnostics`，Prometheus 端点提供聚合指标。日志只记录请求 ID、用户 ID、状态、商品数和延迟；异常响应不会暴露堆栈或内部消息。

## 7. 安全与配置

- 默认关闭外部模型，避免未配置密钥时启动失败；
- API Key 只从环境变量读取，`.env` 不进入 Git；
- 请求体使用 Bean Validation 限制字符串和集合大小；
- LLM 响应只接受其中的 JSON 数组，并通过合规策略二次清洗；
- Docker 镜像使用非 root 用户运行。
