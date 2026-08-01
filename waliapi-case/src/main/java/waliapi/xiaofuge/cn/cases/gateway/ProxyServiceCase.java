package waliapi.xiaofuge.cn.cases.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.cases.gateway.IProxyService;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyRequestEntity;
import waliapi.xiaofuge.cn.domain.gateway.model.entity.ProxyResponseEntity;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.log.adapter.port.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.model.entity.RequestLogEntity;
import waliapi.xiaofuge.cn.domain.protocol.model.valobj.ProtocolFormatVO;
import waliapi.xiaofuge.cn.domain.protocol.service.protocol.ProtocolDetector;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityScanResultEntity;
import waliapi.xiaofuge.cn.domain.security.model.valobj.RiskLevelVO;
import waliapi.xiaofuge.cn.domain.security.model.valobj.SecuritySettings;
import waliapi.xiaofuge.cn.domain.security.service.ISecurityScanner;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Service
public class ProxyServiceCase implements IProxyService {

    private final IGatewayService proxyService;
    private final IChannelRepository channelRepository;
    private final ISecurityScanner securityScanner;
    private final SecuritySettings securitySettings;
    private final ILogRepository logRepository;

    public ProxyServiceCase(IGatewayService proxyService,
                            IChannelRepository channelRepository,
                            ISecurityScanner securityScanner,
                            SecuritySettings securitySettings,
                            ILogRepository logRepository) {
        this.proxyService = proxyService;
        this.channelRepository = channelRepository;
        this.securityScanner = securityScanner;
        this.securitySettings = securitySettings;
        this.logRepository = logRepository;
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
        SecurityScanResultEntity scanResult = null;
        if (securitySettings.isEnabled()) {
            scanResult = securityScanner.scan(body, "request", securitySettings);
            if (scanResult.isBlocked()) {
                // Record blocked request log
                recordLog(buildLogEntry(
                        java.util.UUID.randomUUID().toString().replace("-", ""),
                        ProtocolDetector.extractApiKey(headers), null, null,
                        model, null, protocol, bodyJson.getBooleanValue("stream"),
                        403, 0, 0, 0, System.currentTimeMillis() - start,
                        scanResult, request.getRemoteAddr(), body, null,
                        "Request blocked: " + scanResult.getBlockedReason()
                ));
                response.setStatus(403);
                response.setContentType("application/json");
                return errorResponse("Request blocked by security policy: " + scanResult.getBlockedReason(),
                        "security_error");
            }
        }

        // 5. Build proxy request
        boolean isStream = bodyJson.getBooleanValue("stream");
        ProxyRequestEntity proxyRequest = ProxyRequestEntity.builder()
                .model(model)
                .body(bodyJson)
                .stream(isStream)
                .apiKey(ProtocolDetector.extractApiKey(headers))
                .protocolType(protocol.getValue())
                .headers(headers)
                .build();

        // 6. Forward
        ProxyResponseEntity proxyResponse = proxyService.forward(proxyRequest);

        // 7. Determine mode
        String mode = "chat";
        if (bodyJson.containsKey("messages")) mode = "chat";
        else if (bodyJson.containsKey("input")) mode = "completion";
        else if (bodyJson.containsKey("input_text") || bodyJson.containsKey("input")) mode = "embedding";

        // 8. Extract response choices (first choice content)
        String responseChoices = null;
        if (proxyResponse.isSuccess() && proxyResponse.getBody() != null) {
            try {
                JSONObject respJson = JSON.parseObject(proxyResponse.getBody());
                if (respJson.containsKey("choices")) {
                    responseChoices = respJson.getJSONArray("choices").toJSONString();
                } else if (respJson.containsKey("content")) {
                    responseChoices = respJson.getJSONArray("content").toJSONString();
                }
            } catch (Exception ignored) {}
        }

        // 9. Log request
        long duration = System.currentTimeMillis() - start;
        try {
            recordLog(buildLogEntry(
                    java.util.UUID.randomUUID().toString().replace("-", ""),
                    ProtocolDetector.extractApiKey(headers),
                    proxyResponse.getChannelId(), proxyResponse.getChannelName(),
                    model, proxyResponse.getUpstreamModel(), protocol, isStream,
                    proxyResponse.getStatusCode(),
                    proxyResponse.getPromptTokens(), proxyResponse.getCompletionTokens(), proxyResponse.getTotalTokens(),
                    duration, scanResult, request.getRemoteAddr(),
                    body, responseChoices,
                    proxyResponse.isSuccess() ? null : proxyResponse.getErrorMessage()
            ));
        } catch (Exception e) {
            log.warn("Failed to insert request log", e);
        }

        // 10. Return response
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

        long start = System.currentTimeMillis();

        // 4. Security scan
        SecurityScanResultEntity scanResult = null;
        if (securitySettings.isEnabled()) {
            scanResult = securityScanner.scan(body, "request", securitySettings);
            if (scanResult.isBlocked()) {
                recordLog(buildLogEntry(
                        java.util.UUID.randomUUID().toString().replace("-", ""),
                        ProtocolDetector.extractApiKey(headers), null, null,
                        model, null, protocol, true,
                        403, 0, 0, 0, System.currentTimeMillis() - start,
                        scanResult, request.getRemoteAddr(), body, null,
                        "Request blocked: " + scanResult.getBlockedReason()
                ));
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
        final SecurityScanResultEntity finalScanResult = scanResult;
        final String finalApiKey = ProtocolDetector.extractApiKey(headers);
        final String finalModel = model;
        final ProtocolFormatVO finalProtocol = protocol;
        final String finalBody = body;
        final String finalClientIp = request.getRemoteAddr();

        try {
            response.setContentType("text/event-stream");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("Connection", "keep-alive");
            response.flushBuffer();

            StringBuilder responseBuffer = new StringBuilder();
            PrintWriter writer = response.getWriter();

            proxyService.forwardStream(proxyRequest,
                    chunk -> {
                        if (writer.checkError()) return;
                        writer.write("data: " + chunk + "\n\n");
                        writer.flush();
                        if (responseBuffer.length() < 65536) {
                            responseBuffer.append(chunk);
                        }
                    },
                    error -> {
                        log.error("Stream error", error);
                        long dur = System.currentTimeMillis() - start;
                        recordLog(buildLogEntry(
                                java.util.UUID.randomUUID().toString().replace("-", ""),
                                finalApiKey, null, null,
                                finalModel, null, finalProtocol, true,
                                502, 0, 0, 0, dur,
                                finalScanResult, finalClientIp, finalBody,
                                responseBuffer.length() > 0 ? responseBuffer.toString() : null,
                                error.getMessage()
                        ));
                        try {
                            if (!writer.checkError()) {
                                writer.write("data: [DONE]\n\n");
                                writer.flush();
                            }
                        } catch (Exception ignored) {}
                    },
                    () -> {
                        if (!writer.checkError()) {
                            writer.write("data: [DONE]\n\n");
                            writer.flush();
                        }
                        long dur = System.currentTimeMillis() - start;
                        recordLog(buildLogEntry(
                                java.util.UUID.randomUUID().toString().replace("-", ""),
                                finalApiKey, null, null,
                                finalModel, null, finalProtocol, true,
                                200, 0, 0, 0, dur,
                                finalScanResult, finalClientIp, finalBody,
                                responseBuffer.length() > 0 ? responseBuffer.toString() : null,
                                null
                        ));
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

    private void recordLog(RequestLogEntity entry) {
        try {
            logRepository.insertLog(entry);
        } catch (Exception e) {
            log.warn("Failed to insert request log", e);
        }
    }

    private RequestLogEntity buildLogEntry(
            String id, String apiKeyId,
            String channelId, String channelName,
            String model, String upstreamModel,
            ProtocolFormatVO protocol, boolean isStream,
            int statusCode, long promptTokens, long completionTokens, long totalTokens,
            long durationMs, SecurityScanResultEntity scanResult,
            String clientIp, String requestBody, String responseChoices,
            String errorMessage) {
        String traceId = id; // use log id as trace id
        String riskLevel = "Clean";
        int riskScore = 0;
        String riskSummary = null;
        String securityAction = "Allow";
        boolean sanitized = false;
        String blockedReason = null;
        if (scanResult != null) {
            riskLevel = scanResult.getRiskLevel() != null ? scanResult.getRiskLevel().getLabel() : RiskLevelVO.CLEAN.getLabel();
            riskScore = scanResult.getRiskScore();
            riskSummary = scanResult.getSummary();
            if (scanResult.isBlocked()) {
                securityAction = "Block";
                blockedReason = scanResult.getBlockedReason();
            } else if (scanResult.isSanitized()) {
                securityAction = "Sanitize";
                sanitized = true;
            }
        }
        // Truncate request_body to avoid overly large logs (max 64KB)
        String truncatedBody = requestBody;
        if (truncatedBody != null && truncatedBody.length() > 65536) {
            truncatedBody = truncatedBody.substring(0, 65536);
        }
        // Truncate response_choices (max 64KB)
        String truncatedChoices = responseChoices;
        if (truncatedChoices != null && truncatedChoices.length() > 65536) {
            truncatedChoices = truncatedChoices.substring(0, 65536);
        }
        return RequestLogEntity.builder()
                .id(id)
                .apiKeyId(apiKeyId)
                .channelId(channelId)
                .channelName(channelName)
                .model(model)
                .upstreamModel(upstreamModel)
                .mode("chat")
                .protocolType(protocol != null ? protocol.getValue() : null)
                .stream(isStream)
                .retry(false)
                .statusCode(statusCode)
                .promptTokens(promptTokens)
                .completionTokens(completionTokens)
                .totalTokens(totalTokens)
                .durationMs(durationMs)
                .riskLevel(riskLevel)
                .riskScore(riskScore)
                .riskSummary(riskSummary)
                .securityAction(securityAction)
                .sanitized(sanitized)
                .blockedReason(blockedReason)
                .clientIp(clientIp)
                .errorMessage(errorMessage)
                .requestBody(truncatedBody)
                .responseChoices(truncatedChoices)
                .traceId(traceId)
                .createdAt(java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .build();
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
