package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.service.parser.DocumentParser;

/**
 * 文档解析服务接口
 */
public interface IDocumentParser {
    DocumentParser.ParsedContent parseFile(String filename, byte[] content);
    DocumentParser.ParsedContent parseFile(String filename, String content);
}
