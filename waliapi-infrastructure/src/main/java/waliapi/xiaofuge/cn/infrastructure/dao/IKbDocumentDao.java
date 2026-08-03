package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.KbDocumentPO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Mapper
public interface IKbDocumentDao {

    /** 插入文档 */
    int insert(KbDocumentPO po);

    /** 根据ID查询 */
    KbDocumentPO findById(@Param("id") String id);

    /** 根据知识库ID查询文档列表 */
    List<KbDocumentPO> findByKbId(@Param("kbId") String kbId);

    /** 更新文档 */
    int update(KbDocumentPO po);

    /** 更新文档状态 */
    int updateStatus(@Param("id") String id, @Param("status") String status, @Param("errorMessage") String errorMessage);

    /** 根据ID删除 */
    int deleteById(@Param("id") String id);

    /** 根据知识库ID删除所有文档 */
    int deleteByKbId(@Param("kbId") String kbId);
}
