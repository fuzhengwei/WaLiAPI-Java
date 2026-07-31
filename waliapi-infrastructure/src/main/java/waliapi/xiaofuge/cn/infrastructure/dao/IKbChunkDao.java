package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.KbChunkPO;

import java.util.List;

/**
 * 知识库分块 DAO 接口
 * 支持 FULLTEXT 关键词搜索（ngram 解析器）
 */
@Mapper
public interface IKbChunkDao {

    /** 插入分块 */
    int insert(KbChunkPO po);

    /** 批量插入分块 */
    int insertBatch(@Param("list") List<KbChunkPO> list);

    /** 根据知识库ID查询所有分块 */
    List<KbChunkPO> findByKbId(@Param("kbId") String kbId);

    /** 根据文档ID查询分块列表 */
    List<KbChunkPO> findByDocId(@Param("docId") String docId);

    /** 根据文档ID删除所有分块 */
    int deleteByDocId(@Param("docId") String docId);

    /** 根据知识库ID删除所有分块 */
    int deleteByKbId(@Param("kbId") String kbId);

    /** FULLTEXT 关键词搜索（ngram 解析器，BOOLEAN MODE） */
    List<KbChunkPO> fulltextSearch(@Param("kbId") String kbId, @Param("query") String query, @Param("limit") int limit);

    /** 随机采样分块内容（用于标签词频分析） */
    List<String> sampleContents(@Param("kbId") String kbId, @Param("limit") int limit);

    /** 更新分块的 embedding */
    int updateEmbedding(@Param("chunkId") String chunkId, @Param("embedding") byte[] embedding);
}
