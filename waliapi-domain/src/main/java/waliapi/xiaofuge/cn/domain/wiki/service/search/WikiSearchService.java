package waliapi.xiaofuge.cn.domain.wiki.service.search;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiPageEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiSearchResultEntity;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiSearchService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Wiki 搜索服务实现
 * <p>
 * 基于 LIKE 模糊匹配 + 简单评分（标题权重 > 路径匹配 > 内容匹配）
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class WikiSearchService implements IWikiSearchService {

    private final IWikiRepository wikiRepository;

    public WikiSearchService(IWikiRepository wikiRepository) {
        this.wikiRepository = wikiRepository;
    }

    @Override
    public List<WikiSearchResultEntity> search(String projectId, String query, int limit) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }

        String pattern = "%" + query.trim() + "%";
        List<WikiPageEntity> dbResults = wikiRepository.searchPagesByTitleOrPath(projectId, pattern, limit * 3);

        List<WikiSearchResultEntity> scored = new ArrayList<>();
        String lowerQuery = query.toLowerCase();

        for (WikiPageEntity page : dbResults) {
            double score = 0;
            String title = page.getTitle() != null ? page.getTitle().toLowerCase() : "";
            String path = page.getPath() != null ? page.getPath().toLowerCase() : "";
            String content = page.getContent() != null ? page.getContent().toLowerCase() : "";

            if (title.contains(lowerQuery)) {
                score += 3.0;
            }
            if (path.contains(lowerQuery)) {
                score += 2.0;
            }
            if (content.contains(lowerQuery)) {
                score += 1.0;
                // 频次加分
                int count = countOccurrences(content, lowerQuery);
                score += Math.min(count * 0.1, 1.0);
            }

            if (score > 0) {
                String snippet = extractSnippet(page.getContent(), lowerQuery, 200);
                scored.add(WikiSearchResultEntity.builder()
                        .pageId(page.getId())
                        .path(page.getPath())
                        .title(page.getTitle())
                        .score(score)
                        .snippet(snippet)
                        .pageType(page.getPageType())
                        .build());
            }
        }

        scored.sort(Comparator.comparingDouble(WikiSearchResultEntity::getScore).reversed());

        return scored.size() > limit ? scored.subList(0, limit) : scored;
    }

    private int countOccurrences(String text, String sub) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    private String extractSnippet(String content, String query, int maxLen) {
        if (content == null || content.isEmpty()) return "";
        int idx = content.toLowerCase().indexOf(query);
        if (idx < 0) {
            return content.length() > maxLen ? content.substring(0, maxLen) + "..." : content;
        }
        int start = Math.max(0, idx - maxLen / 3);
        int end = Math.min(content.length(), start + maxLen);
        String snippet = content.substring(start, end);
        if (start > 0) snippet = "..." + snippet;
        if (end < content.length()) snippet = snippet + "...";
        return snippet;
    }
}
