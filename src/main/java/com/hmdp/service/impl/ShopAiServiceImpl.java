package com.hmdp.service.impl;

import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.StrUtil;
import com.hmdp.ai.ShopReviewCopywritingAssistant;
import com.hmdp.ai.ShopCustomerSupportAssistant;
import com.hmdp.config.AiCustomerServiceProperties;
import com.hmdp.dto.Result;
import com.hmdp.dto.ai.ShopAiChatRequest;
import com.hmdp.dto.ai.ShopAiChatResponse;
import com.hmdp.dto.ai.ShopAiContentResponse;
import com.hmdp.dto.ai.ShopReviewGenerateRequest;
import com.hmdp.dto.ai.ShopReviewPolishRequest;
import com.hmdp.entity.Shop;
import com.hmdp.service.IShopAiService;
import com.hmdp.service.IShopService;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 商户智能客服实现
 */
@Service
@Slf4j
public class ShopAiServiceImpl implements IShopAiService {

    private static final String SHOP_AI_HISTORY_KEY = "ai:shop:chat:history:";

    @Resource
    private IShopService shopService;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private AiCustomerServiceProperties aiCustomerServiceProperties;

    private volatile ShopCustomerSupportAssistant assistant;

    private volatile ShopReviewCopywritingAssistant reviewAssistant;

    @Override
    public Result chat(ShopAiChatRequest request) {
        if (request == null || request.getShopId() == null || request.getShopId() <= 0) {
            return Result.fail("商户 id 不能为空");
        }
        String question = StrUtil.trimToEmpty(request.getQuestion());
        if (StrUtil.isBlank(question)) {
            return Result.fail("问题不能为空");
        }
        if (question.length() > 500) {
            return Result.fail("问题长度不能超过 500 字");
        }
        if (!aiCustomerServiceProperties.isEnabled()) {
            return Result.fail("智能客服未开启，请先配置 ai.customer-service.enabled=true");
        }
        Shop shop = shopService.getById(request.getShopId());
        if (shop == null) {
            return Result.fail("商户不存在");
        }
        String sessionId = StrUtil.blankToDefault(request.getSessionId(), UUID.fastUUID().toString(true));
        String historyKey = buildHistoryKey(shop.getId(), sessionId);
        String history = loadChatHistory(historyKey);
        String shopContext = buildShopContext(shop);

        String answer;
        try {
            answer = getAssistant().chat(shopContext, history, question);
        } catch (Exception e) {
            log.error("调用智能客服失败, shopId={}, sessionId={}", shop.getId(), sessionId, e);
            return Result.fail("智能客服暂时不可用，请稍后再试");
        }
        saveChatHistory(historyKey, question, answer);

        ShopAiChatResponse response = new ShopAiChatResponse();
        response.setShopId(shop.getId());
        response.setShopName(shop.getName());
        response.setSessionId(sessionId);
        response.setQuestion(question);
        response.setAnswer(answer);
        return Result.ok(response);
    }

    @Override
    public Result generateReview(ShopReviewGenerateRequest request) {
        if (request == null || request.getShopId() == null || request.getShopId() <= 0) {
            return Result.fail("商户 id 不能为空");
        }
        if (!aiCustomerServiceProperties.isEnabled()) {
            return Result.fail("智能客服未开启，请先配置 ai.customer-service.enabled=true");
        }
        Shop shop = shopService.getById(request.getShopId());
        if (shop == null) {
            return Result.fail("商户不存在");
        }
        String highlights = StrUtil.blankToDefault(StrUtil.trimToEmpty(request.getHighlights()), "请围绕真实到店体验进行描述");
        String tone = StrUtil.blankToDefault(StrUtil.trimToEmpty(request.getTone()), "真实自然");
        String content;
        try {
            content = getReviewAssistant().generate(buildShopContext(shop), highlights, tone);
        } catch (Exception e) {
            log.error("生成商户点评文案失败, shopId={}", shop.getId(), e);
            return Result.fail("点评文案生成失败，请稍后再试");
        }
        return Result.ok(buildContentResponse(shop, content));
    }

    @Override
    public Result polishReview(ShopReviewPolishRequest request) {
        if (request == null || request.getShopId() == null || request.getShopId() <= 0) {
            return Result.fail("商户 id 不能为空");
        }
        String draft = StrUtil.trimToEmpty(request.getDraft());
        if (StrUtil.isBlank(draft)) {
            return Result.fail("待润色文案不能为空");
        }
        if (draft.length() > 1000) {
            return Result.fail("待润色文案长度不能超过 1000 字");
        }
        if (!aiCustomerServiceProperties.isEnabled()) {
            return Result.fail("智能客服未开启，请先配置 ai.customer-service.enabled=true");
        }
        Shop shop = shopService.getById(request.getShopId());
        if (shop == null) {
            return Result.fail("商户不存在");
        }
        String tone = StrUtil.blankToDefault(StrUtil.trimToEmpty(request.getTone()), "更自然、更适合平台发布");
        String content;
        try {
            content = getReviewAssistant().polish(buildShopContext(shop), draft, tone);
        } catch (Exception e) {
            log.error("润色商户点评文案失败, shopId={}", shop.getId(), e);
            return Result.fail("点评文案润色失败，请稍后再试");
        }
        return Result.ok(buildContentResponse(shop, content));
    }

    /**
     * 延迟初始化 LangChain4j 助手，避免配置缺失时应用启动直接失败
     */
    private ShopCustomerSupportAssistant getAssistant() {
        if (assistant == null) {
            synchronized (this) {
                if (assistant == null) {
                    validateAiConfig();
                    OpenAiChatModel chatModel = OpenAiChatModel.builder()
                            .baseUrl(aiCustomerServiceProperties.getBaseUrl())
                            .apiKey(aiCustomerServiceProperties.getApiKey())
                            .modelName(aiCustomerServiceProperties.getModelName())
                            .temperature(aiCustomerServiceProperties.getTemperature())
                            .timeout(Duration.ofSeconds(aiCustomerServiceProperties.getTimeoutSeconds()))
                            .build();
                    assistant = AiServices.create(ShopCustomerSupportAssistant.class, chatModel);
                }
            }
        }
        return assistant;
    }

    private ShopReviewCopywritingAssistant getReviewAssistant() {
        if (reviewAssistant == null) {
            synchronized (this) {
                if (reviewAssistant == null) {
                    validateAiConfig();
                    OpenAiChatModel chatModel = OpenAiChatModel.builder()
                            .baseUrl(aiCustomerServiceProperties.getBaseUrl())
                            .apiKey(aiCustomerServiceProperties.getApiKey())
                            .modelName(aiCustomerServiceProperties.getModelName())
                            .temperature(aiCustomerServiceProperties.getTemperature())
                            .timeout(Duration.ofSeconds(aiCustomerServiceProperties.getTimeoutSeconds()))
                            .build();
                    reviewAssistant = AiServices.create(ShopReviewCopywritingAssistant.class, chatModel);
                }
            }
        }
        return reviewAssistant;
    }

    private void validateAiConfig() {
        if (StrUtil.isBlank(aiCustomerServiceProperties.getApiKey())) {
            throw new IllegalStateException("未配置 AI API Key");
        }
        if (StrUtil.isBlank(aiCustomerServiceProperties.getBaseUrl())) {
            throw new IllegalStateException("未配置 AI baseUrl");
        }
        if (StrUtil.isBlank(aiCustomerServiceProperties.getModelName())) {
            throw new IllegalStateException("未配置 AI 模型名称");
        }
    }

    private String buildHistoryKey(Long shopId, String sessionId) {
        return SHOP_AI_HISTORY_KEY + shopId + ":" + sessionId;
    }

    private String loadChatHistory(String historyKey) {
        ListOperations<String, String> ops = stringRedisTemplate.opsForList();
        List<String> historyList = ops.range(historyKey, 0, -1);
        if (historyList == null || historyList.isEmpty()) {
            return "暂无历史对话";
        }
        return StrUtil.join("\n", historyList);
    }

    private void saveChatHistory(String historyKey, String question, String answer) {
        ListOperations<String, String> ops = stringRedisTemplate.opsForList();
        List<String> messages = new ArrayList<String>(2);
        messages.add("用户：" + question);
        messages.add("客服：" + StrUtil.blankToDefault(answer, "未生成答复"));
        ops.rightPushAll(historyKey, messages);
        Long size = ops.size(historyKey);
        int maxHistoryMessages = aiCustomerServiceProperties.getMaxHistoryMessages();
        if (size != null && size > maxHistoryMessages) {
            ops.trim(historyKey, size - maxHistoryMessages, size - 1);
        }
        stringRedisTemplate.expire(historyKey, aiCustomerServiceProperties.getHistoryTtlMinutes(), TimeUnit.MINUTES);
    }

    private String buildShopContext(Shop shop) {
        StringBuilder builder = new StringBuilder();
        builder.append("商户名称：").append(StrUtil.blankToDefault(shop.getName(), "未知")).append("\n");
        builder.append("所属商圈：").append(StrUtil.blankToDefault(shop.getArea(), "未知")).append("\n");
        builder.append("地址：").append(StrUtil.blankToDefault(shop.getAddress(), "未知")).append("\n");
        builder.append("营业时间：").append(StrUtil.blankToDefault(shop.getOpenHours(), "未知")).append("\n");
        builder.append("人均价格：").append(shop.getAvgPrice() == null ? "未知" : shop.getAvgPrice() + " 元").append("\n");
        builder.append("评分：").append(shop.getScore() == null ? "未知" : (shop.getScore() / 10.0)).append("\n");
        builder.append("销量：").append(shop.getSold() == null ? "未知" : shop.getSold()).append("\n");
        builder.append("评论数：").append(shop.getComments() == null ? "未知" : shop.getComments()).append("\n");
        return builder.toString();
    }

    private ShopAiContentResponse buildContentResponse(Shop shop, String content) {
        ShopAiContentResponse response = new ShopAiContentResponse();
        response.setShopId(shop.getId());
        response.setShopName(shop.getName());
        response.setContent(content);
        return response;
    }
}
