package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import waliapi.xiaofuge.cn.infrastructure.dao.po.WikiSessionPO;

import java.util.List;

@Mapper
public interface IWikiSessionDao {
    void insert(WikiSessionPO po);
    List<WikiSessionPO> selectByProjectId(String projectId);
    int deleteByProjectId(String projectId);
}
