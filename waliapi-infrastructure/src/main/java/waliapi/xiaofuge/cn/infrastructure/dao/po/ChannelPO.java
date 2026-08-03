package waliapi.xiaofuge.cn.infrastructure.dao.po;

import lombok.Data;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
public class ChannelPO {
    private String id;
    private String name;
    private String type;
    private String baseUrl;
    private String apiKey;
    private String models;        // JSON string
    private Integer status;
    private Integer priority;
    private Integer weight;
    private String config;        // JSON string
    private String modelMapping;  // JSON string
    private String lastTestAt;
    private Integer lastTestOk;
    private String createdAt;
    private String updatedAt;
}
