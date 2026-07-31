package waliapi.xiaofuge.cn.domain.knowledge.service;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IEmbedderService {
    List<float[]> embed(List<String> texts, String model);
    float[] embed(String text, String model);
}
