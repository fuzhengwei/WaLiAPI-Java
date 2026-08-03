package waliapi.xiaofuge.cn.api.dto;

import lombok.Data;
import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
public class ImportSourceDTO {

    /** 来源类型: git / url / local_dir */
    private String sourceType;

    /** Git 仓库 URL（sourceType=git 时使用） */
    private String repoUrl;

    /** Git 分支名（默认 main） */
    private String branch;

    /** Git 访问令牌（可选，私有仓库使用） */
    private String token;

    /** URL 地址（sourceType=url 时使用） */
    private String url;

    /** 本地目录路径（sourceType=local_dir 时使用） */
    private String dirPath;

    /** 排除的目录名 */
    private List<String> excludedDirs;

    /** 包含的文件扩展名（如 java, py, md） */
    private List<String> includedFiles;

    /** 单个文件最大字节数（默认 512KB） */
    private Integer maxFileSize;
}
