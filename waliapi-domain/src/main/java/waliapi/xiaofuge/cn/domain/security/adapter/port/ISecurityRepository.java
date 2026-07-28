package waliapi.xiaofuge.cn.domain.security.adapter.port;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import java.util.List;

public interface ISecurityRepository {
    void saveFindings(List<SecurityFindingEntity> findings);
    List<SecurityFindingEntity> getFindingsByLogId(String logId);
}
