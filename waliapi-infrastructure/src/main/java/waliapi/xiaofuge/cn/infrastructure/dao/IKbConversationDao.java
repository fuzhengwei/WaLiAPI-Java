package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.KbConversationPO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Mapper
public interface IKbConversationDao {

    /** 插入对话记录 */
    int insert(KbConversationPO po);

    /** 根据知识库ID查询对话历史 */
    List<KbConversationPO> findByKbId(@Param("kbId") String kbId);

    /** 根据知识库ID清空对话历史 */
    int deleteByKbId(@Param("kbId") String kbId);

    /** 根据知识库ID统计对话数量 */
    int countByKbId(@Param("kbId") String kbId);
}
