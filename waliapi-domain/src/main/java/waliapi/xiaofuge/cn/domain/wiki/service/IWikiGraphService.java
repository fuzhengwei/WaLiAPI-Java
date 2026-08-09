package waliapi.xiaofuge.cn.domain.wiki.service;

import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiGraphDataEntity;

import java.util.List;

/**
 * Wiki 图谱服务接口
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IWikiGraphService {

    /**
     * 构建项目 wiki 图谱
     *
     * @param projectId 项目ID
     * @return 图谱数据（节点 + 边）
     */
    WikiGraphDataEntity buildGraph(String projectId);

    /**
     * 构建项目 wiki 图谱（可按边类型筛选）
     *
     * @param projectId     项目ID
     * @param edgeTypeFilter 边类型筛选（null = 全部）
     * @return 图谱数据（节点 + 边）
     */
    WikiGraphDataEntity buildGraph(String projectId, String edgeTypeFilter);

    /**
     * 获取图谱洞察信息（惊喜连接、知识空白）
     *
     * @param projectId 项目ID
     * @return 洞察信息 Map
     */
    java.util.Map<String, Object> getGraphInsights(String projectId);

    /**
     * 从页面 wikilinks 重建图谱边
     *
     * @param projectId 项目ID
     */
    void rebuildGraph(String projectId);

    /**
     * 增量更新：单个页面变更后更新相关图谱边
     *
     * @param projectId 项目ID
     * @param pagePath  变更页面路径
     * @param wikilinks 该页面的所有 wikilink
     */
    void updateGraphForPage(String projectId, String pagePath, List<String> wikilinks);
}
