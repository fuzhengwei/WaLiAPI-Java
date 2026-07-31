package waliapi.xiaofuge.cn.domain.channel.model.valobj;

import lombok.Getter;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Getter
public enum ChannelTypeVO {
    OPENAI("openai", "OpenAI", "international", "https://api.openai.com/v1"),
    DEEPSEEK("deepseek", "DeepSeek", "domestic", "https://api.deepseek.com/v1"),
    CLAUDE("claude", "Claude (Anthropic)", "international", "https://api.anthropic.com"),
    GEMINI("gemini", "Gemini (Google)", "international", "https://generativelanguage.googleapis.com/v1beta"),
    QWEN("qwen", "通义千问 (Qwen)", "domestic", "https://dashscope.aliyuncs.com/compatible-mode/v1"),
    ZHIPU("zhipu", "智谱 (GLM)", "domestic", "https://open.bigmodel.cn/api/paas/v4"),
    MOONSHOT("moonshot", "Moonshot (Kimi)", "domestic", "https://api.moonshot.cn/v1"),
    DOUBAO("doubao", "豆包 (Doubao)", "domestic", "https://ark.cn-beijing.volces.com/api/v3"),
    OLLAMA("ollama", "Ollama (Local)", "local", "http://localhost:11434/v1"),
    CUSTOM("custom", "自定义", "custom", "");

    private final String value;
    private final String label;
    private final String category;
    private final String defaultBaseUrl;

    ChannelTypeVO(String value, String label, String category, String defaultBaseUrl) {
        this.value = value;
        this.label = label;
        this.category = category;
        this.defaultBaseUrl = defaultBaseUrl;
    }

    public static ChannelTypeVO fromValue(String value) {
        for (ChannelTypeVO t : values()) {
            if (t.value.equals(value)) return t;
        }
        return CUSTOM;
    }
}
