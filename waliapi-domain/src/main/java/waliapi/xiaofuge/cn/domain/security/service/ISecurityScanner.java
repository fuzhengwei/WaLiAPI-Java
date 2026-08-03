package waliapi.xiaofuge.cn.domain.security.service;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityScanResultEntity;
import waliapi.xiaofuge.cn.domain.security.model.valobj.SecuritySettings;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface ISecurityScanner {
    SecurityScanResultEntity scan(String body, String phase, SecuritySettings settings);
}
