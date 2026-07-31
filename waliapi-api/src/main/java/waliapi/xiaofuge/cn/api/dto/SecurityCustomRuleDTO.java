package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityCustomRuleDTO {
    private String id;
    private String category;
    private String name;
    private String description;
    private String severity;
    private String pattern;
    private String action;
    private Integer enabled;
    private String createdAt;
    private String updatedAt;
}
