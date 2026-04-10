package com.hmdp.dto.ai;

import lombok.Data;

import java.io.Serializable;

/**
 * 商户智能客服响应
 */
@Data
public class ShopAiChatResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long shopId;

    private String shopName;

    private String sessionId;

    private String question;

    private String answer;
}
