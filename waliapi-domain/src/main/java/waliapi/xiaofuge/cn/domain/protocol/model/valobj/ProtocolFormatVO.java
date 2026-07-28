package waliapi.xiaofuge.cn.domain.protocol.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 协议格式枚举
 * 支持 OpenAI Chat Completions / Anthropic Messages / Responses API 三种格式
 */
@Getter
@AllArgsConstructor
public enum ProtocolFormatVO {
    OPENAI("openai"),
    ANTHROPIC("anthropic"),
    RESPONSES("responses");

    private final String value;
}
