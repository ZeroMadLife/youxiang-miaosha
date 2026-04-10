# LangChain4j 智能客服接入说明

## 功能说明

当前项目已新增一个基于 `LangChain4j` 的轻量商户智能客服模块，支持：

- 根据 `shopId` 读取商户资料
- 将商户名称、商圈、地址、营业时间、价格、评分等信息注入 Prompt
- 接收用户问题并调用大模型生成客服答复
- 使用 Redis 保存最近几轮对话，形成轻量会话记忆
- 生成商户点评文案
- 润色用户已有点评文案

## 新增接口

### 1. 商户问答

`POST /ai/shop/chat`

请求体示例：

```json
{
  "shopId": 1,
  "sessionId": "test-session-001",
  "question": "这家店大概人均多少钱，晚上几点关门？"
}
```

### 2. 商户点评文案生成

`POST /ai/shop/review/generate`

请求体示例：

```json
{
  "shopId": 1,
  "highlights": "环境舒服，适合聚餐，性价比高",
  "tone": "真实自然"
}
```

### 3. 商户点评文案润色

`POST /ai/shop/review/polish`

请求体示例：

```json
{
  "shopId": 1,
  "draft": "这家店环境还不错，吃的也行，和朋友一起来感觉挺好。",
  "tone": "更适合发布到平台，表达更自然"
}
```

返回示例：

```json
{
  "success": true,
  "errorMsg": null,
  "data": {
    "shopId": 1,
    "shopName": "示例商户",
    "sessionId": "test-session-001",
    "question": "这家店大概人均多少钱，晚上几点关门？",
    "answer": "这家店当前人均价格大约是 85 元，营业时间是 10:00-22:00，建议您尽量在晚上 21:30 前到店。"
  },
  "total": null
}
```

## 配置说明

在 `src/main/resources/application.yaml` 中新增了如下配置：

```yaml
ai:
  customer-service:
    enabled: false
    api-key: ${AI_API_KEY:}
    base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
    model-name: qwen-plus
    temperature: 0.3
    timeout-seconds: 60
    max-history-messages: 10
    history-ttl-minutes: 60
```

使用前至少需要配置：

1. `enabled=true`
2. `api-key`
3. 可选修改 `base-url` 和 `model-name`

## 推荐配置方式

如果你用阿里云百炼 / DashScope 的 OpenAI 兼容接口，可以直接这样配：

```yaml
ai:
  customer-service:
    enabled: true
    api-key: 你的实际密钥
    base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
    model-name: qwen-plus
```

## 代码结构

新增的核心文件：

- `src/main/java/com/hmdp/controller/AiShopController.java`
- `src/main/java/com/hmdp/service/IShopAiService.java`
- `src/main/java/com/hmdp/service/impl/ShopAiServiceImpl.java`
- `src/main/java/com/hmdp/ai/ShopCustomerSupportAssistant.java`
- `src/main/java/com/hmdp/ai/ShopReviewCopywritingAssistant.java`
- `src/main/java/com/hmdp/config/AiCustomerServiceProperties.java`
- `src/main/java/com/hmdp/dto/ai/ShopAiChatRequest.java`
- `src/main/java/com/hmdp/dto/ai/ShopAiChatResponse.java`
- `src/main/java/com/hmdp/dto/ai/ShopReviewGenerateRequest.java`
- `src/main/java/com/hmdp/dto/ai/ShopReviewPolishRequest.java`
- `src/main/java/com/hmdp/dto/ai/ShopAiContentResponse.java`

## 实现思路

1. 前端传入 `shopId + question + sessionId`
2. 后端根据 `shopId` 查询商户资料
3. 从 Redis 读取当前会话最近几轮历史消息
4. 将商户资料、历史对话、用户问题一起交给 `LangChain4j`
5. 返回模型答复，并把本轮问答写回 Redis

点评生成 / 润色接口则会复用同一套商户资料上下文：

1. 根据 `shopId` 查询商户资料
2. 将商户资料和用户给出的亮点 / 原文 / 风格要求组合进 Prompt
3. 通过 `LangChain4j` 生成可直接发布的点评文案或润色结果

## 面试时可以怎么讲

你可以这样说：

我在原本地生活项目上补了一个基于 LangChain4j 的轻量智能服务模块。核心不是简单调模型，而是把商户资料、用户问题和最近几轮上下文一起组织进 Prompt，让模型输出更贴近具体商户场景。同时我用 Redis 保存最近几轮对话，形成轻量会话记忆，减少用户重复输入背景信息的成本。除此之外，我还扩展了点评文案生成和润色接口，让大模型能力能够直接服务于商户问答和内容生产这两个业务场景。
