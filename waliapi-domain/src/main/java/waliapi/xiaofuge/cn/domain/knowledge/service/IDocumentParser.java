package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.service.parser.DocumentParser;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface IDocumentParser {
    DocumentParser.ParsedContent parseFile(String filename, byte[] content);
    DocumentParser.ParsedContent parseFile(String filename, String content);
}
