package waliapi.xiaofuge.cn.domain.knowledge.service;

import waliapi.xiaofuge.cn.domain.knowledge.model.entity.KbChunkEntity;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkConfigVO;
import waliapi.xiaofuge.cn.domain.knowledge.model.valobj.ChunkMetadataVO;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
public interface ITextSplitter {
    List<KbChunkEntity> split(String content, String fileType, ChunkConfigVO config, ChunkMetadataVO metadata);
    List<KbChunkEntity> splitText(String content, ChunkConfigVO config, ChunkMetadataVO metadata);
    List<KbChunkEntity> splitMarkdown(String content, ChunkConfigVO config, ChunkMetadataVO metadata);
    int estimateTokens(String text);
}
