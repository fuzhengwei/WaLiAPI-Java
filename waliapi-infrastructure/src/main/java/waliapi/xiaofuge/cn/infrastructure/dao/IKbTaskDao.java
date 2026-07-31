package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.KbTaskPO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Mapper
public interface IKbTaskDao {

    /** 插入任务 */
    int insert(KbTaskPO po);

    /** 根据ID查询 */
    KbTaskPO findById(@Param("id") String id);

    /** 根据知识库ID查询任务列表 */
    List<KbTaskPO> findByKbId(@Param("kbId") String kbId);

    /** 更新任务进度 */
    int updateProgress(@Param("id") String id, @Param("doneItems") int doneItems, @Param("progress") int progress);

    /** 更新任务状态 */
    int updateStatus(@Param("id") String id, @Param("status") String status, @Param("errorMessage") String errorMessage);

    /** 更新任务（全字段） */
    int update(KbTaskPO po);
}
