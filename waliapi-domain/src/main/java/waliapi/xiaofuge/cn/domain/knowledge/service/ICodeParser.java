package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.service.parser.CodeParser.SymbolInfo;
import waliapi.xiaofuge.cn.domain.knowledge.service.parser.CodeParser.SymbolChunk;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface ICodeParser {
    List<SymbolInfo> parseSymbols(String code, String language);
    List<SymbolChunk> splitBySymbols(String code, String language, int maxChunkSize);
}
