package waliapi.xiaofuge.cn.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadDocDTO {

    /** 文件名 */
    private String filename;

    /** 文件内容（Base64编码） */
    private String content;

    /** 文件类型: txt/md/pdf/code */
    private String fileType;

    /** 来源类型: file/url/text */
    @Builder.Default
    private String sourceType = "file";
}
