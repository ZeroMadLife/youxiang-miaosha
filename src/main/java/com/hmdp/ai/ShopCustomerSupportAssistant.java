package com.hmdp.ai;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * 商户智能客服助手
 */
public interface ShopCustomerSupportAssistant {

    @SystemMessage("你是本地生活平台的商户智能客服助手。"
            + "你的职责是基于给定的商户资料和历史对话，为用户提供简洁、准确、友好的回答。"
            + "如果问题无法从商户资料中明确得出，就要明确说明你不知道，不要编造。"
            + "回答要优先围绕营业时间、地址、价格、评分、销量、商圈、适合人群、到店建议等商户相关信息展开。")
    @UserMessage("商户信息如下：\n{{shopContext}}\n\n"
            + "最近对话如下：\n{{history}}\n\n"
            + "用户问题：\n{{question}}\n\n"
            + "请直接给出中文客服答复，回答尽量自然、简洁、有帮助。")
    String chat(@V("shopContext") String shopContext,
                @V("history") String history,
                @V("question") String question);
}
