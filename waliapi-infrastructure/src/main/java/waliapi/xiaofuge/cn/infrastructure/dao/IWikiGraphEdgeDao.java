package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.WikiGraphEdgePO;

import java.util.List;

@Mapper
public interface IWikiGraphEdgeDao {
    void insert(WikiGraphEdgePO po);
    void deleteByProjectId(String projectId);
    void deleteByProjectIdAndSourcePage(@Param("projectId") String projectId, @Param("sourcePage") String sourcePage);
    List<WikiGraphEdgePO> selectByProjectId(String projectId);

    /** 按边类型查询 */
    List<WikiGraphEdgePO> selectByProjectIdAndEdgeType(@Param("projectId") String projectId, @Param("edgeType") String edgeType);

    /** 查询以指定页面为源或目标的边（1-hop 子图） */
    List<WikiGraphEdgePO> selectNeighbors(@Param("projectId") String projectId, @Param("pagePath") String pagePath);

    /** 删除指定项目指定边类型的所有边 */
    void deleteByProjectIdAndEdgeType(@Param("projectId") String projectId, @Param("edgeType") String edgeType);

    /** 批量插入边 */
    void insertBatch(@Param("edges") List<WikiGraphEdgePO> edges);
}
