package waliapi.xiaofuge.cn.cases.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.IProxyService;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import waliapi.xiaofuge.cn.domain.gateway.service.ProxyService;
import waliapi.xiaofuge.cn.domain.protocol.model.valobj.ProtocolFormatVO;
import waliapi.xiaofuge.cn.domain.protocol.service.ProtocolDetector;
import waliapi.xiaofuge.cn.domain.security.model.valobj.SecuritySettings;
import waliapi.xiaofuge.cn.domain.security.service.SecurityScanner;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

/**
 * 网关代理用例服务 — 编排协议检测、安全扫描、调度转发、日志记录
 */
@Slf4j
@Service
public class ProxyServiceCase implements IProxyService {

    private final ProxyService proxyService;
    private final IChannelRepository channelRepository;
    private final SecurityScanner securityScanner;
    private final SecuritySettings securitySettings;

    public ProxyServiceCase(ProxyService proxyService,
                            IChannelRepository channelRepository,
                            SecurityScanner securityScanner,
                            SecuritySettings securitySettings) {
        this.proxyService = proxyService;
        this.channelRepository = channelRepository;
        this.securityScanner = securityScanner;
        this.securitySettings = securitySettings;
    }

    @Override
    public Object forward(String body, HttpServletRequest request, HttpServletResponse response) {
        long start = System.currentTimeMillis();

        // 1. Extract headers
        Map<String, String> headers = extractHeaders(request);

        // 2. Detect protocol
        ProtocolFormatVO protocol = ProtocolDetector.detect(headers, body);
        log.info("Forward request protocol={}", protocol.getValue());

        // 3. Parse body
        JSONObject bodyJson;
        try {
            bodyJson = JSON.parseObject(body);
        } catch (Exception e) {
            response.setStatus(400);
            return errorResponse("Invalid JSON body", "invalid_request_error");
        }

        String model = bodyJson.getString("model");
        if (model == null && protocol == ProtocolFormatVO.ANTHROPIC) {
            model = bodyJson.getString("model");
        }
        if (model == null) {
            response.setStatus(400);
            return errorResponse("Missing 'model' field", "invalid_request_error");
        }

        // 4. Security scan
        if (securitySettings.isEnabled()) {
            var scanResult = securityScanner.scan(body, "request", securitySettings);
            if (scanResult.isBlocked()) {
                response.setStatus(403);
                response.setContentType("application/json");
                return errorResponse("Request blocked by security policy: " + scanResult.getBlockedReason(),
                        "security_error");
            }
        }

        // 5. Build proxy request
        ProxyRequestEntity proxyRequest = ProxyRequestEntity.builder()
                .model(model)
                .body(bodyJson)
                .stream(false)
                .apiKey(ProtocolDetector.extractApiKey(headers))
                .protocolType(protocol.getValue())
                .headers(headers)
                .build();

        // 6. Forward
        ProxyResponseEntity proxyResponse = proxyService.forward(proxyRequest);

        // 7. Return response
        if (proxyResponse.isSuccess()) {
            response.setStatus(proxyResponse.getStatusCode());
            response.setContentType("application/json");
            return proxyResponse.getBody();
        } else {
            response.setStatus(proxyResponse.getStatusCode() > 0 ? proxyResponse.getStatusCode() : 502);
            response.setContentType("application/json");
            return errorResponse(proxyResponse.getErrorMessage(), "upstream_error");
        }
    }

    @Override
    public void forwardStream(String body, HttpServletRequest request, HttpServletResponse response) {
        // 1. Extract headers
        Map<String, String> headers = extractHeaders(request);

        // 2. Detect protocol
        ProtocolFormatVO protocol = ProtocolDetector.detect(headers, body);

        // 3. Parse body
        JSONObject bodyJson;
        try {
            bodyJson = JSON.parseObject(body);
        } catch (Exception e) {
            try {
                response.setStatus(400);
                response.getWriter().write(errorResponse("Invalid JSON body", "invalid_request_error"));
            } catch (IOException ignored) {}
            return;
        }

        String model = bodyJson.getString("model");
        if (model == null) {
            try {
                response.setStatus(400);
                response.getWriter().write(errorResponse("Missing 'model' field", "invalid_request_error"));
            } catch (IOException ignored) {}
            return;
        }

        // 4. Security scan
        if (securitySettings.isEnabled()) {
            var scanResult = securityScanner.scan(body, "request", securitySettings);
            if (scanResult.isBlocked()) {
                try {
                    response.setStatus(403);
                    response.getWriter().write(errorResponse(
                            "Request blocked by security policy: " + scanResult.getBlockedReason(),
                            "security_error"));
                } catch (IOException ignored) {}
                return;
            }
        }

        // 5. Build proxy request
        ProxyRequestEntity proxyRequest = ProxyRequestEntity.builder()
                .model(model)
                .body(bodyJson)
                .stream(true)
                .apiKey(ProtocolDetector.extractApiKey(headers))
                .protocolType(protocol.getValue())
                .headers(headers)
                .build();

        // 6. Forward stream
        try {
            response.setContentType("text/event-stream");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("Connection", "keep-alive");
            response.flushBuffer();

            PrintWriter writer = response.getWriter();
            proxyService.forwardStream(proxyRequest,
                    chunk -> {
                        writer.write("data: " + chunk + "\n\n");
                        writer.flush();
                    },
                    error -> {
                        log.error("Stream error", error);
                        try {
                            writer.write("data: [DONE]\n\n");
                            writer.flush();
                        } catch (Exception ignored) {}
                    },
                    () -> {
                        writer.write("data: [DONE]\n\n");
                        writer.flush();
                    }
            );
        } catch (IOException e) {
            log.error("Stream IO error", e);
        }
    }

    private Map<String, String> extractHeaders(HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        var headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            headers.put(name.toLowerCase(), request.getHeader(name));
        }
        return headers;
    }

    private String errorResponse(String message, String type) {
        JSONObject error = new JSONObject();
        JSONObject errorDetail = new JSONObject();
        errorDetail.put("message", message);
        errorDetail.put("type", type);
        error.put("error", errorDetail);
        return error.toJSONString();
    }
}
