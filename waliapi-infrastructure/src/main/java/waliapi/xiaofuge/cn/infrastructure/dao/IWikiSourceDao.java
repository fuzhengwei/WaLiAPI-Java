package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.WikiSourcePO;

import java.util.List;

@Mapper
public interface IWikiSourceDao {
    void insert(WikiSourcePO po);
    List<WikiSourcePO> selectByProjectId(String projectId);
    WikiSourcePO selectById(String id);
    void updateStatus(@Param("id") String id, @Param("status") String status,
                      @Param("pageCount") Integer pageCount, @Param("errorMessage") String errorMessage);
    void deleteById(String id);
    int countByProjectIdAndStatus(@Param("projectId") String projectId, @Param("status") String status);
}
