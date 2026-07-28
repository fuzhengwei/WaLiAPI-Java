package waliapi.xiaofuge.cn.domain.gateway.model.valobj;

import lombok.Getter;

@Getter
public enum ProtocolTypeVO {
    OPENAI("openai"),
    ANTHROPIC("anthropic"),
    RESPONSES("responses");

    private final String value;

    ProtocolTypeVO(String value) {
        this.value = value;
    }
}
