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
public class SecurityFindingDTO {
    private String id;
    private String logId;
    private String phase;
    private String category;
    private String ruleId;
    private String severity;
    private String title;
    private String description;
    private String location;
    private String evidenceMasked;
    private String evidenceHash;
    private String action;
    private String createdAt;
}
