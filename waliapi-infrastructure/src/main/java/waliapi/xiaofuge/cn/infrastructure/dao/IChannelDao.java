package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.ChannelPO;

import java.util.List;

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
}
