package waliapi.xiaofuge.cn.domain.knowledge.service;

import java.util.List;

/**
 * 文本嵌入服务接口
 */
public interface IEmbedderService {
    List<float[]> embed(List<String> texts, String model);
    float[] embed(String text, String model);
}
