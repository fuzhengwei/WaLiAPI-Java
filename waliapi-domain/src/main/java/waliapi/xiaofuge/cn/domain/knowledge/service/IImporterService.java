package waliapi.xiaofuge.cn.domain.knowledge.service;

import java.util.List;

/**
 * 多源导入服务接口
 * <p>
 * 统一入口：根据 sourceType 分发到对应的 ImportStrategy 实现。
 */
public interface IImporterService {

    /**
     * 导入来源
     *
     * @param kbId        知识库 ID
     * @param sourceId    来源 ID
     * @param sourceType  来源类型: git / url / local_dir
     * @param repoUrl     Git 仓库 URL（sourceType=git 时使用）
     * @param branch      Git 分支名
     * @param token       Git 访问令牌
     * @param url         URL 地址（sourceType=url 时使用）
     * @param dirPath     本地目录路径（sourceType=local_dir 时使用）
     * @param excludedDirs 排除的目录名
     * @param includedFiles 包含的文件扩展名
     * @param maxFileSize  单个文件最大字节数
     * @return 导入的分块总数
     */
    int importSource(String kbId, String sourceId, String sourceType,
                     String repoUrl, String branch, String token,
                     String url, String dirPath,
                     List<String> excludedDirs, List<String> includedFiles,
                     Integer maxFileSize);
}
