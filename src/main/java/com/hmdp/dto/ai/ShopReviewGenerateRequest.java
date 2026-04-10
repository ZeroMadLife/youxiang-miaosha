package com.hmdp.dto.ai;

import lombok.Data;

import java.io.Serializable;

/**
 * 商户点评文案生成请求
 */
@Data
public class ShopReviewGenerateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户 ID
     */
    private Long shopId;

    /**
     * 用户想强调的关键词，例如“适合聚餐、环境好、性价比高”
     */
    private String highlights;

    /**
     * 期望风格，例如“真实简洁”“活泼种草”
     */
    private String tone;
}
