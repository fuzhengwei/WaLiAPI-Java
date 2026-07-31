package waliapi.xiaofuge.cn.domain.security.service;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityScanResultEntity;
import waliapi.xiaofuge.cn.domain.security.model.valobj.SecuritySettings;

/**
 * 安全扫描服务接口
 */
public interface ISecurityScanner {
    SecurityScanResultEntity scan(String body, String phase, SecuritySettings settings);
}
