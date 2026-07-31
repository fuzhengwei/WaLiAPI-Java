package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
public class SecurityFindingPO {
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
