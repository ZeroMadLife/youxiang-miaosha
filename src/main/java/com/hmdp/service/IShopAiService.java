package com.hmdp.service;

import com.hmdp.dto.Result;
import com.hmdp.dto.ai.ShopAiChatRequest;
import com.hmdp.dto.ai.ShopReviewGenerateRequest;
import com.hmdp.dto.ai.ShopReviewPolishRequest;

/**
 * 商户智能客服服务
 */
public interface IShopAiService {

    /**
     * 商户问答
     *
     * @param request 请求参数
     * @return AI 答复
     */
    Result chat(ShopAiChatRequest request);

    /**
     * 生成商户点评文案
     *
     * @param request 生成请求
     * @return 文案内容
     */
    Result generateReview(ShopReviewGenerateRequest request);

    /**
     * 润色商户点评文案
     *
     * @param request 润色请求
     * @return 文案内容
     */
    Result polishReview(ShopReviewPolishRequest request);
}
