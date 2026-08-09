package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import waliapi.xiaofuge.cn.infrastructure.dao.po.WikiProjectPO;

import java.util.List;

@Mapper
public interface IWikiProjectDao {
    void insert(WikiProjectPO po);
    WikiProjectPO selectById(String id);
    List<WikiProjectPO> selectAll();
    void updateById(WikiProjectPO po);
    void deleteById(String id);
    void updateCounts(String id, int pageCount, int sourceCount, String lastIngestAt);
}
