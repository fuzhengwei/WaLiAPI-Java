package waliapi.xiaofuge.cn.domain.security.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SecurityActionVO {
    ALLOW("Allow"),
    WARN("Warn"),
    REDACT("Redact"),
    BLOCK("Block");

    private final String value;
}
