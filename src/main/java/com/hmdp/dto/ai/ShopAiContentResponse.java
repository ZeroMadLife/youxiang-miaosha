package com.hmdp.dto.ai;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 文案生成响应
 */
@Data
public class ShopAiContentResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long shopId;

    private String shopName;

    private String content;
}
