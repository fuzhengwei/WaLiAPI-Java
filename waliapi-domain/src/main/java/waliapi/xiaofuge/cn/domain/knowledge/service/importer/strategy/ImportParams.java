package waliapi.xiaofuge.cn.domain.knowledge.service.importer.strategy;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
public class ImportParams {

    /** Git 仓库 URL */
    private String repoUrl;

    /** Git 分支名 */
    private String branch;

    /** Git 访问令牌 */
    private String token;

    /** URL 地址 */
    private String url;

    /** 本地目录路径 */
    private String dirPath;

    /** 排除的目录名 */
    private List<String> excludedDirs;

    /** 包含的文件扩展名 */
    private List<String> includedFiles;

    /** 单个文件最大字节数 */
    private Integer maxFileSize;
}
