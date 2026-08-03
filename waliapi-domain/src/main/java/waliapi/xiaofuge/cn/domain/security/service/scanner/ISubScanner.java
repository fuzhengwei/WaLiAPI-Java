package waliapi.xiaofuge.cn.domain.security.service.scanner;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface ISubScanner {

    /**
     * 扫描给定文本，返回发现的安检结果列表。
     *
     * @param text     被扫描的文本
     * @param jsonPath 当前文本在 JSON 中的路径，如 "$.messages[0].content"
     * @param phase    "request" 或 "response"
     * @return 发现列表，无发现时返回空列表
     */
    List<SecurityFindingEntity> scan(String text, String jsonPath, String phase);
}
