package waliapi.xiaofuge.cn.domain.knowledge.service.rag;
import waliapi.xiaofuge.cn.domain.knowledge.service.IRagContextBuilder;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import waliapi.xiaofuge.cn.domain.knowledge.model.entity.SearchResultEntity;
import waliapi.xiaofuge.cn.domain.knowledge.service.rag.RagService.ConversationMessage;

import java.util.List;
import java.util.Map;

/**
 * RAG 上下文构建器
 * <p>
 * 职责：
 * <ol>
 *   <li>从检索结果构建上下文文本（含符号元数据）</li>
 *   <li>构建 RAG 提示词（系统提示 + 历史 + 上下文 + 问题）</li>
 *   <li>按模型 token 限制裁剪上下文</li>
 *   <li>模型上下文窗口大小查询</li>
 * </ol>
 * 从 RagService 提取，使 RagService 专注于 RAG 流程编排。
 */
@Slf4j
@Component
public class RagContextBuilder implements IRagContextBuilder {

    /**
     * 构建上下文（含符号元数据）
     *
     * @param results 搜索结果列表
     * @return 上下文字符串
     */
    public String buildContext(List<SearchResultEntity> results) {
        if (results == null || results.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < results.size(); i++) {
            SearchResultEntity r = results.get(i);
            sb.append("=== 来源 ").append(i + 1).append(" ===\n");

            if (r.getMetadata() != null) {
                Object symbolName = r.getMetadata().get("symbolName");
                Object symbolKind = r.getMetadata().get("symbolKind");
                Object signature = r.getMetadata().get("signature");
                Object filePath = r.getMetadata().get("filePath");
                Object heading = r.getMetadata().get("heading");

                if (filePath != null) {
                    sb.append("文件: ").append(filePath).append("\n");
                }
                if (heading != null) {
                    sb.append("标题: ").append(heading).append("\n");
                }
                if (symbolName != null) {
                    sb.append("符号: ").append(symbolKind != null ? symbolKind : "").append(" ").append(symbolName);
                    if (signature != null) {
                        sb.append(" — ").append(signature);
                    }
                    sb.append("\n");
                }
            }

            sb.append("内容:\n").append(r.getContent()).append("\n\n");
        }

        return sb.toString();
    }

    /**
     * 构建 RAG 提示词
     *
     * @param context 上下文
     * @param query   用户问题
     * @param history 对话历史
     * @return 完整提示词
     */
    public String buildRagPrompt(String context, String query, List<ConversationMessage> history) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是一个知识库助手。请根据以下检索到的上下文回答用户的问题。\n\n");
        sb.append("注意事项:\n");
        sb.append("1. 只根据提供的上下文回答，不要编造信息\n");
        sb.append("2. 如果上下文不足以回答问题，请说明\n");
        sb.append("3. 引用来源时标注来源编号\n\n");

        if (history != null && !history.isEmpty()) {
            sb.append("=== 对话历史 ===\n");
            for (ConversationMessage msg : history) {
                sb.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
            }
            sb.append("\n");
        }

        sb.append("=== 检索上下文 ===\n");
        sb.append(context);
        sb.append("\n");

        sb.append("=== 用户问题 ===\n");
        sb.append(query);

        return sb.toString();
    }

    /**
     * 裁剪上下文以适应 token 限制
     * 保留开头 1/3 和结尾 2/3
     *
     * @param prompt        原始提示词
     * @param contextLimit  模型上下文窗口大小
     * @return 裁剪后的提示词
     */
    public String trimContext(String prompt, int contextLimit) {
        if (prompt == null) {
            return "";
        }

        int maxPromptTokens = contextLimit - 1000;
        if (maxPromptTokens <= 0) {
            maxPromptTokens = 2000;
        }

        int estimatedTokens = prompt.length() / 4;
        if (estimatedTokens <= maxPromptTokens) {
            return prompt;
        }

        int maxChars = maxPromptTokens * 4;
        if (prompt.length() <= maxChars) {
            return prompt;
        }

        log.info("裁剪上下文: 原始长度={}, 裁剪至={}", prompt.length(), maxChars);

        int headLen = maxChars / 3;
        int tailLen = maxChars - headLen;
        return prompt.substring(0, headLen) +
                "\n\n[... 上下文已裁剪 ...]\n\n" +
                prompt.substring(prompt.length() - tailLen);
    }

    /**
     * 获取模型上下文窗口大小
     *
     * @param model 模型名称
     * @return 上下文窗口大小（token数）
     */
    public int getModelContextLimit(String model) {
        if (model == null || model.isBlank()) {
            return 4096;
        }

        String lower = model.toLowerCase();
        if (lower.contains("gpt-4")) {
            if (lower.contains("128k")) return 128000;
            if (lower.contains("32k")) return 32768;
            return 8192;
        }
        if (lower.contains("gpt-3.5")) return 16385;
        if (lower.contains("claude-3")) {
            return 200000;
        }
        if (lower.contains("gemini")) {
            return 32768;
        }
        if (lower.contains("deepseek")) return 64000;
        if (lower.contains("qwen")) return 32768;
        if (lower.contains("glm")) return 128000;
        if (lower.contains("moonshot")) return 128000;
        if (lower.contains("agnes")) return 128000;

        return 4096;
    }
}
