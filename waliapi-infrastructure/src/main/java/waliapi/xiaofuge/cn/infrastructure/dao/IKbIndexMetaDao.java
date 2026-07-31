package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.KbIndexMetaPO;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Mapper
public interface IKbIndexMetaDao {

    /** 插入或更新索引元数据（根据 kbId） */
    int upsert(KbIndexMetaPO po);

    /** 根据知识库ID查询索引元数据 */
    KbIndexMetaPO findByKbId(@Param("kbId") String kbId);
}
