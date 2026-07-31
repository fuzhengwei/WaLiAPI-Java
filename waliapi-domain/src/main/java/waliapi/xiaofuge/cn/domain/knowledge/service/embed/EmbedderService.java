package waliapi.xiaofuge.cn.domain.knowledge.service.embed;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.IEmbedderService;
import waliapi.xiaofuge.cn.domain.channel.model.valobj.DispatchResultVO;
import waliapi.xiaofuge.cn.domain.channel.service.IDispatcher;
import waliapi.xiaofuge.cn.domain.knowledge.adapter.port.IEmbedder;
import waliapi.xiaofuge.cn.types.exception.AppException;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 向量嵌入服务
 * 对应 Rust 版 embedder 模块
 * <p>
 * 调用渠道的 /embeddings 接口获取向量，
 * 支持渠道轮转（通过 Dispatcher 选择支持该模型的渠道），
 * 应用 model mapping，并验证向量维度一致性。
 */
@Slf4j
@Component
public class EmbedderService implements IEmbedderService, IEmbedder {

    private final IDispatcher dispatcher;
    private final IChannelRepository channelRepository;

    public EmbedderService(IDispatcher dispatcher, IChannelRepository channelRepository) {
        this.dispatcher = dispatcher;
        this.channelRepository = channelRepository;
    }

    @Override
    public List<float[]> embed(List<String> texts, String model) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }

        log.info("嵌入请求: texts={}, model={}", texts.size(), model);

        // 通过 Dispatcher 选择支持该模型的渠道
        DispatchResultVO dispatchResult = dispatcher.dispatch(model);
        ChannelEntity channel = dispatchResult.getChannel();
        String upstreamModel = dispatchResult.getUpstreamModel();

        // 调用渠道的 embeddings 接口
        List<float[]> embeddings = callEmbeddingsApi(channel, upstreamModel, texts);

        // 验证向量维度一致性
        if (!embeddings.isEmpty()) {
            int dim = embeddings.get(0).length;
            for (int i = 1; i < embeddings.size(); i++) {
                if (embeddings.get(i).length != dim) {
                    log.warn("向量维度不一致: index={}, expected={}, actual={}", i, dim, embeddings.get(i).length);
                    throw new AppException(ResponseCode.UN_ERROR.getCode(),
                            "嵌入向量维度不一致: index=" + i);
                }
            }
            log.info("嵌入完成: count={}, dim={}", embeddings.size(), dim);
        }

        return embeddings;
    }

    @Override
    public float[] embed(String text, String model) {
        if (text == null || text.isBlank()) {
            return new float[0];
        }

        List<float[]> results = embed(List.of(text), model);
        return results.isEmpty() ? new float[0] : results.get(0);
    }

    /**
     * 调用渠道的 /embeddings 接口（OpenAI 兼容格式）
     *
     * @param channel       渠道实体
     * @param upstreamModel 映射后的上游模型名
     * @param texts         文本列表
     * @return 向量列表
     */
    private List<float[]> callEmbeddingsApi(ChannelEntity channel, String upstreamModel, List<String> texts) {
        log.info("调用嵌入API: channel={}, model={}, texts={}", channel.getName(), upstreamModel, texts.size());

        // 构建请求 URL
        String baseUrl = channel.getBaseUrl();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        String url = baseUrl + "/embeddings";

        // 构建请求体
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", upstreamModel);
        requestBody.put("input", texts);
        String bodyJson = requestBody.toJSONString();

        try {
            // 创建 HttpClient（可复用，但此处为简单实现）
            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(30))
                    .build();

            // 构建 HTTP 请求
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + channel.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson))
                    .timeout(Duration.ofSeconds(60))
                    .build();

            // 发送请求
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            // 检查 HTTP 状态码
            int statusCode = response.statusCode();
            if (statusCode < 200 || statusCode >= 300) {
                log.error("嵌入API调用失败: channel={}, statusCode={}, body={}",
                        channel.getName(), statusCode, response.body());
                throw new AppException(ResponseCode.UN_ERROR.getCode(),
                        "嵌入API调用失败: HTTP " + statusCode + ", channel=" + channel.getName());
            }

            // 解析响应
            String responseBody = response.body();
            JSONObject responseJson = JSON.parseObject(responseBody);
            JSONArray dataArray = responseJson.getJSONArray("data");
            if (dataArray == null || dataArray.isEmpty()) {
                log.warn("嵌入API返回空数据: channel={}", channel.getName());
                return List.of();
            }

            // 按 index 排序解析向量（确保顺序与输入一致）
            int n = texts.size();
            float[][] embeddings = new float[n][];
            for (int i = 0; i < dataArray.size(); i++) {
                JSONObject item = dataArray.getJSONObject(i);
                int index = item.getIntValue("index");
                JSONArray embeddingArray = item.getJSONArray("embedding");

                float[] vec = new float[embeddingArray.size()];
                for (int j = 0; j < embeddingArray.size(); j++) {
                    vec[j] = embeddingArray.getFloatValue(j);
                }

                if (index >= 0 && index < n) {
                    embeddings[index] = vec;
                } else {
                    log.warn("嵌入API返回的index超出范围: index={}, expected 0..{}", index, n - 1);
                }
            }

            // 组装结果
            List<float[]> result = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                if (embeddings[i] == null) {
                    log.error("嵌入API返回数据不完整: 缺少 index={}", i);
                    throw new AppException(ResponseCode.UN_ERROR.getCode(),
                            "嵌入API返回数据不完整: 缺少 index=" + i);
                }
                result.add(embeddings[i]);
            }

            log.info("嵌入API调用成功: channel={}, count={}", channel.getName(), result.size());
            return result;

        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("嵌入API调用异常: channel={}, url={}", channel.getName(), url, e);
            throw new AppException(ResponseCode.UN_ERROR.getCode(),
                    "嵌入API调用异常: " + e.getMessage(), e);
        }
    }
}
