package waliapi.xiaofuge.cn.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Getter
@AllArgsConstructor
public enum AgentTypeVO {
    LLM("llm"),
    SEQUENTIAL("sequential"),
    PARALLEL("parallel"),
    LOOP("loop");

    private final String value;
}
