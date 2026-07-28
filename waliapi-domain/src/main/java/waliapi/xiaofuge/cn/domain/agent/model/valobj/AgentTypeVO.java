package waliapi.xiaofuge.cn.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AgentTypeVO {
    LLM("llm"),
    SEQUENTIAL("sequential"),
    PARALLEL("parallel"),
    LOOP("loop");

    private final String value;
}
