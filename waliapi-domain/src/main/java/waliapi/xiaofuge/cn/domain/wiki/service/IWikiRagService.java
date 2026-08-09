package waliapi.xiaofuge.cn.domain.wiki.service;

import waliapi.xiaofuge.cn.domain.wiki.model.entity.WikiRagAnswerEntity;

import java.util.List;
import java.util.Map;

/**
 * Wiki RAG 问答服务接口
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IWikiRagService {

    /**
     * 基于项目页面内容回答问题
     *
     * @param projectId 项目ID
     * @param question  用户问题
     * @param topK      检索页面数
     * @param model     生成模型
     * @param history   对话历史
     * @return RAG 答案实体
     */
    WikiRagAnswerEntity ask(String projectId, String question, int topK,
                            String model, List<Map<String, String>> history);
}
