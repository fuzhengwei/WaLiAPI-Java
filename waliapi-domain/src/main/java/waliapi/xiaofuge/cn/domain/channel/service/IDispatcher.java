package waliapi.xiaofuge.cn.domain.channel.service;

import waliapi.xiaofuge.cn.domain.channel.model.valobj.DispatchResultVO;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IDispatcher {
    DispatchResultVO dispatch(String model);
}
