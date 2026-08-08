package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.WikiPagePO;

import java.util.List;
import java.util.Map;

@Mapper
public interface IWikiPageDao {
    void insert(WikiPagePO po);
    WikiPagePO selectByProjectIdAndPath(@Param("projectId") String projectId, @Param("path") String path);
    List<WikiPagePO> selectByProjectId(String projectId);
    void upsertPage(WikiPagePO po);
    void deleteByProjectIdAndPath(@Param("projectId") String projectId, @Param("path") String path);
    List<WikiPagePO> searchByTitleOrPath(@Param("projectId") String projectId, @Param("pattern") String pattern, @Param("limit") int limit);
    List<WikiPagePO> selectActiveByProjectId(String projectId);
    int countByProjectId(String projectId);
    List<Map<String, Object>> countPageTypesByProjectId(String projectId);
    String selectPathByTitle(@Param("projectId") String projectId, @Param("title") String title);
    List<String> selectTagsByProjectId(String projectId);
}
