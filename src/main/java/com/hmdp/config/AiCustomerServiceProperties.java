package com.hmdp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 智能客服配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai.customer-service")
public class AiCustomerServiceProperties {

    /**
     * 是否开启智能客服
     */
    private boolean enabled;

    /**
     * 模型 API Key
     */
    private String apiKey;

    /**
     * OpenAI 兼容接口地址
     */
    private String baseUrl;

    /**
     * 模型名称，例如 qwen-plus
     */
    private String modelName;

    /**
     * 采样温度
     */
    private Double temperature = 0.3D;

    /**
     * 超时时间（秒）
     */
    private Long timeoutSeconds = 60L;

    /**
     * 最多保留多少条历史消息
     */
    private Integer maxHistoryMessages = 10;

    /**
     * 历史对话缓存时长（分钟）
     */
    private Long historyTtlMinutes = 60L;
}
