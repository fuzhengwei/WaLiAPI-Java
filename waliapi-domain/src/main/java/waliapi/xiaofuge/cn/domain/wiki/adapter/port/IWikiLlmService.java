package waliapi.xiaofuge.cn.domain.wiki.adapter.port;

import java.util.Map;

/**
 * Wiki LLM 调用接口，用于 ingest 生成页面和 Q&A 问答
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IWikiLlmService {

    /**
     * 调用 LLM 生成 wiki 页面
     *
     * @param model        模型名称
     * @param channelId    渠道ID
     * @param systemPrompt 系统提示词
     * @param userPrompt   用户提示词
     * @return LLM 返回的文本内容
     */
    String chat(String model, String channelId, String systemPrompt, String userPrompt);

    /**
     * 调用 LLM 生成 wiki 页面，返回包含 usage 信息的完整响应
     *
     * @param model        模型名称
     * @param channelId    渠道ID
     * @param systemPrompt 系统提示词
     * @param userPrompt   用户提示词
     * @return 包含 answer 和 usage 的 Map
     */
    Map<String, Object> chatWithUsage(String model, String channelId, String systemPrompt, String userPrompt);
}
