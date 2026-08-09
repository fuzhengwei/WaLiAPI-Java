package waliapi.xiaofuge.cn.api.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiSearchResultDTO {
    private String pageId;
    private String path;
    private String title;
    private Double score;
    private String snippet;
    private String pageType;
    /** 搜索模式: keyword | vector | hybrid */
    private String searchMode;
}
