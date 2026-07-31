package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
public class SecurityBuiltinRulePO {
    private String id;
    private String category;
    private String ruleId;
    private String name;
    private String description;
    private String severity;
    private String pattern;
    private String action;
    private Integer enabled;
    private String createdAt;
    private String updatedAt;
}
