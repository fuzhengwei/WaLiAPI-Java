package waliapi.xiaofuge.cn.domain.security.adapter.repository;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityBuiltinRuleEntity;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityCustomRuleEntity;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface ISecurityRepository {
    void saveFindings(List<SecurityFindingEntity> findings);
    List<SecurityFindingEntity> getFindingsByLogId(String logId);

    // ==================== Builtin Rules ====================

    /** 获取所有内置规则 */
    List<SecurityBuiltinRuleEntity> getAllBuiltinRules();

    /** 更新内置规则（启用/禁用、severity） */
    boolean updateBuiltinRule(String id, Integer enabled, String severity);

    // ==================== Custom Rules ====================

    /** 获取所有自定义规则 */
    List<SecurityCustomRuleEntity> getAllCustomRules();

    /** 创建自定义规则 */
    SecurityCustomRuleEntity createCustomRule(SecurityCustomRuleEntity rule);

    /** 更新自定义规则 */
    boolean updateCustomRule(SecurityCustomRuleEntity rule);

    /** 删除自定义规则 */
    boolean deleteCustomRule(String id);

    // ==================== Findings ====================

    /** 获取所有安全发现（带分页） */
    List<SecurityFindingEntity> getAllFindings(int offset, int limit);

    /** 获取安全发现总数 */
    int countFindings();
}
