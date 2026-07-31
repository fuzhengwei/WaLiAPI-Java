package waliapi.xiaofuge.cn.domain.knowledge.adapter.port;

import java.util.List;

/**
 * 向量嵌入接口
 * 定义文本向量化的端口，由 Infrastructure 层实现
 * 对应 Rust 版的 embedder 模块
 */
public interface IEmbedder {

    /**
     * 批量嵌入
     * 将多段文本转换为向量
     *
     * @param texts 文本列表
     * @param model 嵌入模型名称
     * @return 向量列表，与输入文本一一对应
     */
    List<float[]> embed(List<String> texts, String model);

    /**
     * 单条嵌入
     * 将单段文本转换为向量
     *
     * @param text  文本
     * @param model 嵌入模型名称
     * @return 向量
     */
    float[] embed(String text, String model);
}
