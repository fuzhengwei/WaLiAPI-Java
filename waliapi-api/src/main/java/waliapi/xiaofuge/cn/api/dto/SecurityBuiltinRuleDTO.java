package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityBuiltinRuleDTO {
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
