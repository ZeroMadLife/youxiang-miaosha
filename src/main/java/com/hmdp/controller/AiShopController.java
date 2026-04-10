package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.dto.ai.ShopAiChatRequest;
import com.hmdp.dto.ai.ShopReviewGenerateRequest;
import com.hmdp.dto.ai.ShopReviewPolishRequest;
import com.hmdp.service.IShopAiService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 商户智能客服控制器
 */
@RestController
@RequestMapping("/ai/shop")
public class AiShopController {

    @Resource
    private IShopAiService shopAiService;

    /**
     * 商户智能问答
     */
    @PostMapping("/chat")
    public Result chat(@RequestBody ShopAiChatRequest request) {
        return shopAiService.chat(request);
    }

    /**
     * 生成商户点评文案
     */
    @PostMapping("/review/generate")
    public Result generateReview(@RequestBody ShopReviewGenerateRequest request) {
        return shopAiService.generateReview(request);
    }

    /**
     * 润色商户点评文案
     */
    @PostMapping("/review/polish")
    public Result polishReview(@RequestBody ShopReviewPolishRequest request) {
        return shopAiService.polishReview(request);
    }
}
