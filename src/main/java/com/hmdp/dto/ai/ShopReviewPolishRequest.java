package com.hmdp.dto.ai;

import lombok.Data;

import java.io.Serializable;

/**
 * 商户点评文案润色请求
 */
@Data
public class ShopReviewPolishRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户 ID
     */
    private Long shopId;

    /**
     * 待润色原文
     */
    private String draft;

    /**
     * 期望风格，例如“更口语化”“更适合发布到平台”
     */
    private String tone;
}
