package waliapi.xiaofuge.cn.domain.wiki.service.ingest;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiLlmService;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.*;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiIngestService;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wiki Ingest 服务实现
 * <p>
 * 流水线：读取源内容 → LLM 生成 wiki 页面 → 解析 frontmatter/wikilinks → 写入 DB → 更新图谱
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class WikiIngestService implements IWikiIngestService {

    private final IWikiRepository wikiRepository;
    private final IWikiLlmService llmService;

    private static final Pattern FRONTMATTER_PATTERN = Pattern.compile(
            "^---\\s*\\n(.*?)\\n---\\s*\\n", Pattern.DOTALL);
    private static final Pattern WIKILINK_PATTERN = Pattern.compile(
            "\\[\\[([^\\]]+?)\\]\\]");
    private static final Pattern TITLE_PATTERN = Pattern.compile(
            "^title:\\s*(.+)$", Pattern.MULTILINE);
    private static final Pattern TAGS_PATTERN = Pattern.compile(
            "^tags:\\s*\\[?(.+?)\\]?$", Pattern.MULTILINE);
    /** Rust 端使用 ---PAGE--- 作为页面分隔符 */
    private static final String PAGE_SEPARATOR = "---PAGE---";

    public WikiIngestService(IWikiRepository wikiRepository, IWikiLlmService llmService) {
        this.wikiRepository = wikiRepository;
        this.llmService = llmService;
    }

    @Override
    public String ingestSource(String projectId, String sourceId) {
        WikiSourceEntity source = wikiRepository.findSourceById(sourceId);
        if (source == null) {
            throw new RuntimeException("来源不存在: " + sourceId);
        }

        WikiProjectEntity project = wikiRepository.findProjectById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在: " + projectId);
        }

        String taskId = wikiRepository.createTask(projectId, sourceId, "ingest");
        String now = OffsetDateTime.now().toString();

        try {
            wikiRepository.updateTaskStatus(taskId, "running", 0, 0, 3, null, null);

            // Step 1: 构建 LLM prompt
            String systemPrompt = buildSystemPrompt(project);
            String userPrompt = buildUserPrompt(source, project);

            wikiRepository.updateTaskStatus(taskId, "running", 10, 1, 3, null, null);

            // Step 2: 调用 LLM 生成 wiki 内容
            String llmResponse = llmService.chat(
                    project.getIngestModel() != null ? project.getIngestModel() : "gpt-4.1",
                    project.getIngestChannelId(),
                    systemPrompt,
                    userPrompt);

            wikiRepository.updateTaskStatus(taskId, "running", 50, 2, 3, null, null);

            // Step 3: 解析 LLM 输出，提取页面
            List<ParsedPage> pages = parseLlmResponse(llmResponse, source);

            // Step 4: 写入每个页面
            for (ParsedPage page : pages) {
                String contentHash = Integer.toHexString(page.content.hashCode());
                wikiRepository.upsertPage(
                        projectId, page.path, page.title, page.pageType,
                        contentHash, (long) estimateTokens(page.content),
                        page.wikilinks, page.frontmatter, page.tags);
            }

            // Step 5: 更新 source 状态
            wikiRepository.updateSourceStatus(sourceId, "ready", pages.size(), null);

            // Step 6: 更新项目统计
            int totalPages = wikiRepository.countPagesByProjectId(projectId);
            int readySources = wikiRepository.countSourcesByProjectIdAndStatus(projectId, "ready");
            wikiRepository.updateProjectCounts(projectId, totalPages, readySources, now);

            // Step 7: 重建图谱
            wikiRepository.deleteGraphEdgesByProjectId(projectId);
            rebuildGraphEdges(projectId);

            String resultJson = String.format("{\"pages\":%d}", pages.size());
            wikiRepository.updateTaskStatus(taskId, "completed", 100, 3, 3, resultJson, null);

            log.info("Wiki ingest 完成: projectId={}, sourceId={}, pages={}", projectId, sourceId, pages.size());
            return taskId;

        } catch (Exception e) {
            log.error("Wiki ingest 失败: projectId={}, sourceId={}", projectId, sourceId, e);
            String errorMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            wikiRepository.updateTaskStatus(taskId, "failed", 0, 0, 3, null, errorMsg);
            wikiRepository.updateSourceStatus(sourceId, "error", 0, errorMsg);
            return taskId;
        }
    }

    @Override
    public WikiIngestTaskEntity getTask(String projectId, String taskId) {
        List<WikiIngestTaskEntity> tasks = wikiRepository.findTasksByProjectId(projectId);
        return tasks.stream()
                .filter(t -> taskId.equals(t.getId()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<WikiIngestTaskEntity> listTasks(String projectId) {
        return wikiRepository.findTasksByProjectId(projectId);
    }

    @Override
    public List<String> rescanSources(String projectId) {
        List<WikiSourceEntity> sources = wikiRepository.findSourcesByProjectId(projectId);
        List<String> taskIds = new ArrayList<>();
        for (WikiSourceEntity source : sources) {
            String taskId = ingestSource(projectId, source.getId());
            taskIds.add(taskId);
        }
        log.info("Wiki rescan 完成: projectId={}, sources={}, tasks={}", projectId, sources.size(), taskIds.size());
        return taskIds;
    }

    @Override
    public Map<String, Object> getQueueStatus(String projectId) {
        List<WikiIngestTaskEntity> tasks = wikiRepository.findTasksByProjectId(projectId);
        int pending = 0, running = 0, completed = 0, failed = 0;
        for (WikiIngestTaskEntity task : tasks) {
            String status = task.getStatus();
            if (status == null) continue;
            switch (status) {
                case "pending" -> pending++;
                case "running" -> running++;
                case "completed" -> completed++;
                case "failed" -> failed++;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pending", pending);
        result.put("running", running);
        result.put("completed", completed);
        result.put("failed", failed);
        result.put("total", tasks.size());
        return result;
    }

    // ==================== 内部方法 ====================

    private String buildSystemPrompt(WikiProjectEntity project) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a wiki generator. Given source content, produce well-structured wiki pages in Markdown.\n");
        sb.append("Each page MUST start with a YAML frontmatter block:\n");
        sb.append("```\n---\ntitle: Page Title\npath: folder/page-name\ntags: [tag1, tag2]\n---\n```\n");
        sb.append("Use [[Page Name]] syntax for internal links.\n");
        sb.append("Split content into multiple pages if the source covers different topics.\n");
        sb.append("Separate pages with a line containing only: === PAGE BREAK ===\n");
        if (project.getSchemaText() != null && !project.getSchemaText().isBlank()) {
            sb.append("\nProject schema:\n").append(project.getSchemaText()).append("\n");
        }
        return sb.toString();
    }

    private String buildUserPrompt(WikiSourceEntity source, WikiProjectEntity project) {
        StringBuilder sb = new StringBuilder();
        sb.append("Source filename: ").append(source.getFilename()).append("\n");
        sb.append("Source type: ").append(source.getSourceType()).append("\n\n");
        sb.append("Generate wiki pages from this source content.\n\n");
        // Note: actual source content will be fetched by the caller
        // Here we just provide the instruction template
        return sb.toString();
    }

    /**
     * 解析 LLM 响应，提取多个 wiki 页面
     */
    private List<ParsedPage> parseLlmResponse(String response, WikiSourceEntity source) {
        List<ParsedPage> pages = new ArrayList<>();

        // 按 ---PAGE--- 分割（与 Rust 端一致）
        String[] parts = response.split(Pattern.quote(PAGE_SEPARATOR));

        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;

            ParsedPage page = new ParsedPage();

            // 提取 frontmatter
            Matcher fmMatcher = FRONTMATTER_PATTERN.matcher(trimmed);
            if (fmMatcher.find()) {
                page.frontmatter = fmMatcher.group(1).trim();
                page.content = trimmed.substring(fmMatcher.end()).trim();

                // 从 frontmatter 提取 title
                Matcher titleMatcher = TITLE_PATTERN.matcher(page.frontmatter);
                if (titleMatcher.find()) {
                    page.title = titleMatcher.group(1).trim();
                }

                // 从 frontmatter 提取 tags
                Matcher tagsMatcher = TAGS_PATTERN.matcher(page.frontmatter);
                if (tagsMatcher.find()) {
                    page.tags = tagsMatcher.group(1).trim();
                }

                // 从 frontmatter 提取 path
                Matcher pathMatcher = Pattern.compile("^path:\\s*(.+)$", Pattern.MULTILINE).matcher(page.frontmatter);
                if (pathMatcher.find()) {
                    page.path = pathMatcher.group(1).trim();
                }
            } else {
                page.content = trimmed;
            }

            // 如果没有 title，从第一个标题行提取
            if (page.title == null || page.title.isEmpty()) {
                Matcher h1Matcher = Pattern.compile("^#\\s+(.+)$", Pattern.MULTILINE).matcher(trimmed);
                if (h1Matcher.find()) {
                    page.title = h1Matcher.group(1).trim();
                } else {
                    page.title = source.getFilename();
                }
            }

            // 如果没有 path，从 title 生成
            if (page.path == null || page.path.isEmpty()) {
                page.path = sanitizePath(page.title);
            }

            // 提取 wikilinks
            List<String> links = new ArrayList<>();
            Matcher linkMatcher = WIKILINK_PATTERN.matcher(page.content);
            while (linkMatcher.find()) {
                links.add(linkMatcher.group(1).trim());
            }
            page.wikilinks = links.isEmpty() ? null : String.join(",", links);

            // 推断 pageType
            page.pageType = inferPageType(page.path, page.content);

            pages.add(page);
        }

        if (pages.isEmpty()) {
            // 至少创建一个页面
            ParsedPage page = new ParsedPage();
            page.title = source.getFilename();
            page.path = sanitizePath(source.getFilename());
            page.content = response;
            page.pageType = "note";
            pages.add(page);
        }

        return pages;
    }

    /**
     * 从页面 wikilinks 重建图谱边
     */
    private void rebuildGraphEdges(String projectId) {
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        Map<String, String> titleToPath = new HashMap<>();

        // 建立 title → path 映射
        for (WikiPageEntity page : pages) {
            if (page.getTitle() != null && page.getPath() != null) {
                titleToPath.put(page.getTitle().toLowerCase(), page.getPath());
            }
        }

        String now = OffsetDateTime.now().toString();

        for (WikiPageEntity page : pages) {
            if (page.getWikilinks() == null || page.getWikilinks().isEmpty()) continue;

            String[] links = page.getWikilinks().split(",");
            for (String link : links) {
                String targetTitle = link.trim().toLowerCase();
                String targetPath = titleToPath.get(targetTitle);

                WikiGraphEdgeEntity edge = WikiGraphEdgeEntity.builder()
                        .id(UUID.randomUUID().toString())
                        .projectId(projectId)
                        .sourcePage(page.getPath())
                        .targetPage(targetPath != null ? targetPath : link.trim())
                        .edgeType("wikilink")
                        .weight(1.0)
                        .createdAt(now)
                        .build();
                wikiRepository.saveGraphEdge(edge);
            }
        }
    }

    private String sanitizePath(String title) {
        if (title == null) return "untitled";
        return title.toLowerCase()
                .replaceAll("[^a-z0-9\\u4e00-\\u9fff]+", "-")
                .replaceAll("^-+|-+$", "")
                + ".md";
    }

    private String inferPageType(String path, String content) {
        if (path == null) return "note";
        String lower = path.toLowerCase();
        if (lower.contains("index") || lower.contains("home") || lower.contains("readme")) return "index";
        if (lower.contains("api") || lower.contains("reference")) return "reference";
        if (lower.contains("guide") || lower.contains("tutorial")) return "guide";
        if (content != null && content.contains("```")) return "reference";
        return "note";
    }

    private int estimateTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        return (int) (text.length() / 4.0);
    }

    /**
     * 解析后的页面数据
     */
    private static class ParsedPage {
        String path;
        String title;
        String pageType;
        String content;
        String frontmatter;
        String wikilinks;
        String tags;
    }
}
