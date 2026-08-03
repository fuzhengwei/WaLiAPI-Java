package waliapi.xiaofuge.cn.infrastructure.adapter.port;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelAdaptor;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
public abstract class BaseHttpAdaptor implements IChannelAdaptor {

    protected static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    protected abstract String buildUrl(ChannelEntity channel, ProxyRequestEntity request);
    protected abstract void customizeRequest(ChannelEntity channel, ProxyRequestEntity request, Request.Builder builder);

    @Override
    public ProxyResponseEntity forward(ChannelEntity channel, ProxyRequestEntity request) {
        long start = System.currentTimeMillis();
        try {
            String url = buildUrl(channel, request);
            String body = JSON.toJSONString(request.getBody());

            Request.Builder builder = new Request.Builder()
                    .url(url)
                    .post(RequestBody.create(body, MediaType.parse("application/json")));

            // Add auth header
            builder.addHeader("Authorization", "Bearer " + channel.getApiKey());

            customizeRequest(channel, request, builder);

            Request httpRequest = builder.build();
            try (Response response = client.newCall(httpRequest).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";

                long[] tokens = extractTokens(responseBody);

                return ProxyResponseEntity.builder()
                        .statusCode(response.code())
                        .body(responseBody)
                        .success(response.isSuccessful())
                        .errorMessage(response.isSuccessful() ? null : responseBody)
                        .promptTokens(tokens[0])
                        .completionTokens(tokens[1])
                        .totalTokens(tokens[2])
                        .durationMs(System.currentTimeMillis() - start)
                        .build();
            }
        } catch (Exception e) {
            log.error("Forward error for channel={}", channel.getName(), e);
            return ProxyResponseEntity.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }
    }

    @Override
    public void forwardStream(ChannelEntity channel, ProxyRequestEntity request,
                               Consumer<String> onChunk, Consumer<Throwable> onError, Runnable onComplete) {
        try {
            String url = buildUrl(channel, request);
            JSONObject bodyObj = JSON.parseObject(JSON.toJSONString(request.getBody()));
            bodyObj.put("stream", true);
            String body = bodyObj.toJSONString();

            Request.Builder builder = new Request.Builder()
                    .url(url)
                    .post(RequestBody.create(body, MediaType.parse("application/json")));

            builder.addHeader("Authorization", "Bearer " + channel.getApiKey());
            customizeRequest(channel, request, builder);

            Request httpRequest = builder.build();
            client.newCall(httpRequest).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    try { onError.accept(e); } catch (Exception ignored) {}
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        try { onError.accept(new RuntimeException("HTTP " + response.code())); } catch (Exception ignored) {}
                        return;
                    }
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(response.body().byteStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (line.startsWith("data: ")) {
                                String data = line.substring(6).trim();
                                if ("[DONE]".equals(data)) break;
                                try { onChunk.accept(data); } catch (Exception e) {
                                    log.warn("Stream onChunk error (client likely disconnected): {}", e.getMessage());
                                    return;
                                }
                            }
                        }
                    }
                    try { onComplete.run(); } catch (Exception e) {
                        log.warn("Stream onComplete error: {}", e.getMessage());
                    }
                }
            });
        } catch (Exception e) {
            onError.accept(e);
        }
    }

    @Override
    public boolean test(ChannelEntity channel) {
        try {
            ProxyRequestEntity testRequest = ProxyRequestEntity.builder()
                    .model("gpt-3.5-turbo")
                    .body(JSON.parseObject("{\"model\":\"gpt-3.5-turbo\",\"messages\":[{\"role\":\"user\",\"content\":\"hi\"}],\"max_tokens\":1}"))
                    .stream(false)
                    .build();
            ProxyResponseEntity response = forward(channel, testRequest);
            return response.isSuccess();
        } catch (Exception e) {
            return false;
        }
    }

    private long[] extractTokens(String responseBody) {
        try {
            JSONObject json = JSON.parseObject(responseBody);
            JSONObject usage = json.getJSONObject("usage");
            if (usage != null) {
                return new long[]{
                        usage.getLongValue("prompt_tokens"),
                        usage.getLongValue("completion_tokens"),
                        usage.getLongValue("total_tokens")
                };
            }
        } catch (Exception ignored) {}
        return new long[]{0, 0, 0};
    }
}
