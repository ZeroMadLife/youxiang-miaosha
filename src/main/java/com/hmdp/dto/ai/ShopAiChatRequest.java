package com.hmdp.dto.ai;

import lombok.Data;

import java.io.Serializable;

/**
 * 商户智能客服请求
 */
@Data
public class ShopAiChatRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户 ID
     */
    private Long shopId;

    /**
     * 对话会话 ID，可为空；为空时系统自动生成
     */
    private String sessionId;

    /**
     * 用户问题
     */
    private String question;
}
