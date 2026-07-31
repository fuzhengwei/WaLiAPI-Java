package waliapi.xiaofuge.cn.domain.channel.service;

import waliapi.xiaofuge.cn.domain.channel.model.valobj.DispatchResultVO;

/**
 * 渠道分发服务接口
 */
public interface IDispatcher {
    DispatchResultVO dispatch(String model);
}
