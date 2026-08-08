package waliapi.xiaofuge.cn.domain.wiki.service.rag;

import lombok.extern.slf4j.Slf4j;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiLlmService;
import waliapi.xiaofuge.cn.domain.wiki.adapter.port.IWikiRepository;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiPageEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiProjectEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiRagAnswerEntity;
import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiSearchResultEntity;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiRagService;
import waliapi.xiaofuge.cn.domain.wiki.service.IWikiSearchService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Wiki RAG 问答服务实现
 * <p>
 * 检索相关页面 → 构建 context → LLM 生成回答
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
public class WikiRagService implements IWikiRagService {

    private final IWikiRepository wikiRepository;
    private final IWikiSearchService searchService;
    private final IWikiLlmService llmService;

    public WikiRagService(IWikiRepository wikiRepository,
                          IWikiSearchService searchService,
                          IWikiLlmService llmService) {
        this.wikiRepository = wikiRepository;
        this.searchService = searchService;
        this.llmService = llmService;
    }

    @Override
    public WikiRagAnswerEntity ask(String projectId, String question, int topK,
                                   String model, List<Map<String, String>> history) {
        WikiProjectEntity project = wikiRepository.findProjectById(projectId);
        if (project == null) {
            return WikiRagAnswerEntity.builder()
                    .answer("项目不存在")
                    .sources(List.of())
                    .usage(Map.of())
                    .build();
        }

        // 1. 检索相关页面
        List<WikiSearchResultEntity> results = searchService.search(projectId, question, topK);

        if (results.isEmpty()) {
            return WikiRagAnswerEntity.builder()
                    .answer("未找到相关 wiki 页面来回答这个问题。")
                    .sources(List.of())
                    .usage(Map.of())
                    .build();
        }

        // 2. 获取页面完整内容
        List<WikiPageEntity> pages = wikiRepository.findPagesByProjectId(projectId);
        Map<String, WikiPageEntity> pageByPath = pages.stream()
                .collect(Collectors.toMap(WikiPageEntity::getPath, p -> p, (a, b) -> a));

        // 3. 构建 context
        StringBuilder context = new StringBuilder();
        List<WikiRagAnswerEntity.WikiAnswerSource> sources = new ArrayList<>();

        for (int i = 0; i < results.size(); i++) {
            WikiSearchResultEntity r = results.get(i);
            WikiPageEntity page = pageByPath.get(r.getPath());

            context.append("=== Page: ").append(r.getTitle()).append(" ===\n");
            context.append("Path: ").append(r.getPath()).append("\n");
            if (page != null && page.getContent() != null) {
                // 截断过长内容
                String content = page.getContent();
                if (content.length() > 4000) {
                    content = content.substring(0, 4000) + "...(truncated)";
                }
                context.append(content).append("\n\n");
            } else {
                context.append(r.getSnippet()).append("\n\n");
            }

            sources.add(WikiRagAnswerEntity.WikiAnswerSource.builder()
                    .path(r.getPath())
                    .title(r.getTitle())
                    .score(r.getScore())
                    .snippet(r.getSnippet())
                    .build());
        }

        // 4. 构建 prompt
        String systemPrompt = "You are a wiki assistant. Answer the user's question based on the provided wiki pages.\n" +
                "Cite sources by mentioning the page path.\n" +
                "If the wiki pages don't contain enough information, say so.\n\n" +
                "Wiki pages context:\n" + context;

        // 添加历史
        StringBuilder userPrompt = new StringBuilder();
        if (history != null && !history.isEmpty()) {
            for (Map<String, String> msg : history) {
                String role = msg.get("role");
                String content = msg.get("content");
                if (role != null && content != null) {
                    userPrompt.append(role).append(": ").append(content).append("\n");
                }
            }
        }
        userPrompt.append("user: ").append(question);

        // 5. 调用 LLM
        String chatModel = model != null ? model : (project.getChatModel() != null ? project.getChatModel() : "gpt-4.1");
        String channelId = project.getChatChannelId();

        Map<String, Object> llmResult = llmService.chatWithUsage(chatModel, channelId, systemPrompt, userPrompt.toString());

        String answer = (String) llmResult.getOrDefault("answer", "");
        @SuppressWarnings("unchecked")
        Map<String, Object> usage = (Map<String, Object>) llmResult.getOrDefault("usage", Map.of());

        // 6. 保存对话记录
        wikiRepository.saveSession(projectId, "user", question, null, chatModel);
        wikiRepository.saveSession(projectId, "assistant", answer,
                sources.stream().map(s -> s.getPath()).collect(Collectors.joining(",")),
                chatModel);

        return WikiRagAnswerEntity.builder()
                .answer(answer)
                .sources(sources)
                .usage(usage)
                .build();
    }
}
