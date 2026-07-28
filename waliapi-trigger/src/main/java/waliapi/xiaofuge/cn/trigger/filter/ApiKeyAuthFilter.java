package waliapi.xiaofuge.cn.trigger.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;

/**
 * API Key Authentication Filter
 *
 * Intercepts protected API endpoints and validates the API key from:
 * - Authorization: Bearer <key>
 * - x-api-key: <key>
 *
 * Whitelisted paths (health, admin API, MCP) bypass authentication.
 */
@Slf4j
@Component
@Order(1)
public class ApiKeyAuthFilter implements Filter {

    // Paths that require API key authentication
    private static final Set<String> PROTECTED_PREFIXES = Set.of(
            "/v1/chat/completions",
            "/v1/completions",
            "/v1/responses",
            "/v1/embeddings",
            "/v1/images/generations",
            "/v1/audio/transcriptions",
            "/v1/audio/speech",
            "/v1/messages"
    );

    // Paths that bypass authentication entirely
    private static final Set<String> WHITELIST = Set.of(
            "/health",
            "/api/v1/",
            "/mcp",
            "/mcp/sse"
    );

    // /v1/models is public (listed for reference, not protected)
    private static final String MODELS_PATH = "/v1/models";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI();

        // Check whitelist first
        for (String wl : WHITELIST) {
            if (path.startsWith(wl)) {
                chain.doFilter(request, response);
                return;
            }
        }

        // /v1/models is public
        if (path.equals(MODELS_PATH) || path.startsWith(MODELS_PATH + "/")) {
            chain.doFilter(request, response);
            return;
        }

        // Check if path needs auth
        boolean needsAuth = false;
        for (String prefix : PROTECTED_PREFIXES) {
            if (path.startsWith(prefix)) {
                needsAuth = true;
                break;
            }
        }

        if (!needsAuth) {
            chain.doFilter(request, response);
            return;
        }

        // Extract API key
        String apiKey = extractApiKey(httpRequest);
        if (apiKey == null || apiKey.isEmpty()) {
            log.warn("Missing API key for path: {}", path);
            httpResponse.setStatus(401);
            httpResponse.setContentType("application/json");
            httpResponse.getWriter().write(
                    "{\"error\":{\"message\":\"Missing API key\",\"type\":\"authentication_error\"}}");
            return;
        }

        // TODO: Validate API key via IChannelRepository.getApiKeyByKey()
        // For now, pass through and attach to request for downstream use
        httpRequest.setAttribute("apiKey", apiKey);
        chain.doFilter(request, response);
    }

    /**
     * Extract API key from request headers.
     * Priority: Authorization: Bearer <key> → x-api-key: <key>
     */
    private String extractApiKey(HttpServletRequest request) {
        // Try Authorization: Bearer <key>
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String key = auth.substring(7).trim();
            if (!key.isEmpty()) {
                return key;
            }
        }

        // Fall back to x-api-key
        String xApiKey = request.getHeader("x-api-key");
        if (xApiKey != null && !xApiKey.trim().isEmpty()) {
            return xApiKey.trim();
        }

        return null;
    }
}
