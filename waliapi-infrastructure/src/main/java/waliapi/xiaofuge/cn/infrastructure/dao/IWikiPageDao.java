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

    // ==================== FTS Full-text Search ====================

    /** FULLTEXT 搜索（BM25 排序） */
    List<WikiPagePO> ftsSearch(@Param("projectId") String projectId, @Param("query") String query, @Param("limit") int limit);

    /** 同步单个页面到 FTS 表 */
    void upsertFts(@Param("pageId") String pageId, @Param("projectId") String projectId,
                   @Param("title") String title, @Param("path") String path,
                   @Param("content") String content, @Param("tags") String tags);

    /** 删除 FTS 表中指定项目的所有记录 */
    void deleteFtsByProjectId(@Param("projectId") String projectId);

    /** 删除 FTS 表中指定页面的记录 */
    void deleteFtsByPageId(@Param("pageId") String pageId);

    // ==================== Embedding Status ====================

    /** 更新页面 embedding 状态 */
    void updateEmbeddingStatus(@Param("pageId") String pageId, @Param("status") String status, @Param("model") String model);

    /** 更新页面 embedding 向量 */
    void updateEmbedding(@Param("pageId") String pageId, @Param("embedding") byte[] embedding, @Param("status") String status, @Param("model") String model);

    /** 查询待 embedding 的页面 */
    List<WikiPagePO> selectPendingEmbeddingPages(@Param("projectId") String projectId, @Param("limit") int limit);

    /** 查询页面内容（仅用于 embedding 生成，不含 content_hash 等元数据） */
    List<WikiPagePO> selectContentForEmbedding(@Param("projectId") String projectId, @Param("paths") List<String> paths);
}
