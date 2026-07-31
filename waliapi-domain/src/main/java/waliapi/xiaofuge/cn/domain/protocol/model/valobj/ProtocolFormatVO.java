package waliapi.xiaofuge.cn.domain.protocol.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Getter
@AllArgsConstructor
public enum ProtocolFormatVO {
    OPENAI("openai"),
    ANTHROPIC("anthropic"),
    RESPONSES("responses");

    private final String value;
}
