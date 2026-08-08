package waliapi.xiaofuge.cn.domain.wiki.service;

import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiIngestTaskEntity;

import java.util.List;
import java.util.Map;

/**
 * Wiki Ingest 服务接口
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IWikiIngestService {

    /**
     * 对单个来源执行 ingest 流水线：
     * 1. 读取源内容
     * 2. 调用 LLM 生成 wiki 页面
     * 3. 解析 frontmatter / wikilinks
     * 4. 写入 wiki_pages
     * 5. 更新图谱边
     * 6. 更新 source 状态
     *
     * @param projectId 项目ID
     * @param sourceId  来源ID
     * @return 任务ID
     */
    String ingestSource(String projectId, String sourceId);

    /**
     * 查询任务状态
     */
    WikiIngestTaskEntity getTask(String projectId, String taskId);

    /**
     * 查询项目下所有任务
     */
    List<WikiIngestTaskEntity> listTasks(String projectId);

    /**
     * 批量重新摄入项目所有来源文件
     * <p>
     * 对项目下所有 source 重新执行 ingest 流水线，更新 wiki 页面和图谱
     *
     * @param projectId 项目ID
     * @return 任务ID列表
     */
    List<String> rescanSources(String projectId);

    /**
     * 获取摄入队列状态（待处理/运行中/已完成/失败的任务数）
     *
     * @param projectId 项目ID
     * @return 队列状态信息
     */
    Map<String, Object> getQueueStatus(String projectId);
}
