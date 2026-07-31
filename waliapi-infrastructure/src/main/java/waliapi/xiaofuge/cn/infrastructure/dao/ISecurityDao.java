package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.SecurityFindingPO;
import waliapi.xiaofuge.cn.infrastructure.dao.po.SecurityBuiltinRulePO;
import waliapi.xiaofuge.cn.infrastructure.dao.po.SecurityCustomRulePO;

import java.util.List;
import java.util.Map;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Mapper
public interface ISecurityDao {
    // Findings
    int insertFindings(@Param("findings") List<SecurityFindingPO> findings);

    List<SecurityFindingPO> getFindingsByLogId(@Param("logId") String logId);

    List<SecurityFindingPO> getAllFindings(@Param("offset") int offset, @Param("limit") int limit);

    int countFindings();

    // Builtin rules
    List<SecurityBuiltinRulePO> getAllBuiltinRules();

    List<SecurityBuiltinRulePO> getEnabledBuiltinRules();

    int insertBuiltinRule(SecurityBuiltinRulePO rule);

    int updateBuiltinRuleToggle(@Param("id") String id, @Param("enabled") Integer enabled);

    int updateBuiltinRule(@Param("id") String id, @Param("enabled") Integer enabled, @Param("severity") String severity);

    // Custom rules
    List<SecurityCustomRulePO> getAllCustomRules();

    int insertCustomRule(SecurityCustomRulePO rule);

    int updateCustomRule(SecurityCustomRulePO rule);

    int deleteCustomRule(@Param("id") String id);
}
