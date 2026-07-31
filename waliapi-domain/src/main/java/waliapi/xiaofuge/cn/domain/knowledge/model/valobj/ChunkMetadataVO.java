package waliapi.xiaofuge.cn.domain.knowledge.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分块元数据值对象
 * 记录分块的来源位置和语义信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChunkMetadataVO {

    /** 文件路径 */
    private String filePath;

    /** 起始行号 */
    private Integer lineStart;

    /** 结束行号 */
    private Integer lineEnd;

    /** 所属标题（Markdown标题） */
    private String heading;

    /** 编程语言 */
    private String language;

    /** 符号名称（代码类型知识库） */
    private String symbolName;

    /** 符号类型: function/class/method/variable */
    private String symbolKind;

    /** 函数签名 */
    private String signature;
}
