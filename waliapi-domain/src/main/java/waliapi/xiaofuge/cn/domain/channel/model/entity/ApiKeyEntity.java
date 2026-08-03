package waliapi.xiaofuge.cn.domain.channel.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiKeyEntity {
    private String id;
    private String name;
    private String key;
    private Integer status;
    private List<String> allowedModels;
    private List<String> allowedChannels;
    private Long quotaLimit;
    private Long quotaUsed;
    private String expiresAt;
    private String createdAt;
    private String updatedAt;
}
