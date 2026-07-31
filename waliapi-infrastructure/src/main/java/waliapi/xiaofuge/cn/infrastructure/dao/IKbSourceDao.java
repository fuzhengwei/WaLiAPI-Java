package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.KbSourcePO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Mapper
public interface IKbSourceDao {

    /** 插入来源记录 */
    int insert(KbSourcePO po);

    /** 根据知识库ID查询来源列表 */
    List<KbSourcePO> findByKbId(@Param("kbId") String kbId);
}
