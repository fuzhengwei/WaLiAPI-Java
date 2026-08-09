package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.WikiIngestTaskPO;

import java.util.List;

@Mapper
public interface IWikiIngestTaskDao {
    void insert(WikiIngestTaskPO po);
    void updateStatus(@Param("id") String id, @Param("status") String status,
                      @Param("progress") Integer progress,
                      @Param("doneSteps") Integer doneSteps, @Param("totalSteps") Integer totalSteps,
                      @Param("resultJson") String resultJson, @Param("errorMessage") String errorMessage,
                      @Param("startedAt") String startedAt, @Param("completedAt") String completedAt);
    WikiIngestTaskPO selectById(String id);
    List<WikiIngestTaskPO> selectByProjectId(String projectId);
}
