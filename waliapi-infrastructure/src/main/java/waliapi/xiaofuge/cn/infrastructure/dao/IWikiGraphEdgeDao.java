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
}
