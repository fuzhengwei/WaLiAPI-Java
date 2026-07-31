package waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy;

import java.util.List;

/**
 * 导入策略接口
 * <p>
 * 每种导入源（Git/URL/本地目录）实现此接口，由 ImporterService 根据 sourceType 分发。
 */
public interface ImportStrategy {

    /**
     * 获取此策略处理的来源类型（如 "git" / "url" / "local_dir"）
     */
    String getSourceType();

    /**
     * 执行导入
     *
     * @param kbId        知识库 ID
     * @param sourceId    来源 ID
     * @param context     导入上下文（提供分块/embedding/持久化等共享操作）
     * @param params      导入参数（从 DTO 传入，各策略按需读取）
     * @return 导入的分块总数
     */
    int importSource(String kbId, String sourceId, ImportContext context, ImportParams params);
}
