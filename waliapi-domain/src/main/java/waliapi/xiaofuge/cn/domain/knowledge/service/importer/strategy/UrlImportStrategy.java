package waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * URL 抓取导入策略
 * <p>
 * 通过 HTTP GET 抓取单个 URL 内容，分块后导入知识库。
 */
@Slf4j
@Component
public class UrlImportStrategy implements ImportStrategy {

    private final HttpClient httpClient;

    public UrlImportStrategy() {
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public String getSourceType() {
        return "url";
    }

    @Override
    public int importSource(String kbId, String sourceId, ImportContext context, ImportParams params) {
        String url = params.getUrl();
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "WaLiAPI/1.0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("URL 抓取失败: {} -> HTTP {}", url, response.statusCode());
                return 0;
            }

            String content = response.body();
            String filename = extractFilenameFromUrl(url);

            int chunkCount = context.importContent(kbId, filename, "url", url, content);
            context.saveSource(kbId, null, "url");

            log.info("URL 导入完成: {} -> {} 个分块", url, chunkCount);
            return chunkCount;
        } catch (Exception e) {
            log.error("URL 抓取失败: {}", url, e);
            return 0;
        }
    }

    private String extractFilenameFromUrl(String url) {
        try {
            String path = URI.create(url).getPath();
            int slash = path.lastIndexOf('/');
            String name = slash >= 0 ? path.substring(slash + 1) : path;
            return name.isEmpty() ? "imported_url" : name;
        } catch (Exception e) {
            return "imported_url";
        }
    }
}
