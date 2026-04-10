package com.hmdp.ai;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * 商户点评文案助手
 */
public interface ShopReviewCopywritingAssistant {

    @SystemMessage("你是本地生活平台的点评文案助手。"
            + "请根据给定的商户资料和用户关注点，生成自然、真实、可直接发布的中文点评文案。"
            + "不要编造不存在的商户信息，不要使用过度夸张或虚假的表达。")
    @UserMessage("商户资料如下：\n{{shopContext}}\n\n"
            + "用户想强调的亮点：\n{{highlights}}\n\n"
            + "文案风格要求：\n{{tone}}\n\n"
            + "请生成 1 段中文点评文案，长度控制在 80 到 150 字之间。")
    String generate(@V("shopContext") String shopContext,
                    @V("highlights") String highlights,
                    @V("tone") String tone);

    @SystemMessage("你是本地生活平台的点评文案润色助手。"
            + "请在不改变原意的前提下，对用户原文进行优化，让表达更自然、清晰、适合平台发布。"
            + "不要编造原文没有提到的事实，不要夸大宣传。")
    @UserMessage("商户资料如下：\n{{shopContext}}\n\n"
            + "用户原文：\n{{draft}}\n\n"
            + "风格要求：\n{{tone}}\n\n"
            + "请输出润色后的中文文案。")
    String polish(@V("shopContext") String shopContext,
                  @V("draft") String draft,
                  @V("tone") String tone);
}
