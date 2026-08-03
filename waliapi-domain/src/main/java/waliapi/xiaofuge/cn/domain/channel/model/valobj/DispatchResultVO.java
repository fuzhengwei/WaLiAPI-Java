package waliapi.xiaofuge.cn.domain.channel.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DispatchResultVO {
    private ChannelEntity channel;
    private String upstreamModel;  // after model_mapping
    private boolean success;
    private String errorMessage;
}
