package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.ChannelPO;

import java.util.List;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Mapper
public interface IChannelDao {
    List<ChannelPO> getAllChannels();

    ChannelPO getChannel(@Param("id") String id);

    List<ChannelPO> getEnabledChannels();

    int insertChannel(ChannelPO channel);

    int updateChannel(ChannelPO channel);

    int deleteChannel(@Param("id") String id);

    int updateTestResult(@Param("id") String id,
                         @Param("lastTestAt") String lastTestAt,
                         @Param("lastTestOk") Integer lastTestOk);

    /** 切换渠道状态 */
    int toggleStatus(@Param("id") String id, @Param("status") Integer status);

    /** 渠道使用统计 */
    List<java.util.Map<String, Object>> getChannelStats();

    /** API Key 使用统计 */
    List<java.util.Map<String, Object>> getApiKeyStats();
}
