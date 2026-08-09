package waliapi.xiaofuge.cn.api.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class WikiAskRequestDTO {
    private String question;
    private Integer topK;
    private String model;
    private List<Map<String, String>> history;
    /** 搜索模式: keyword | vector | hybrid */
    private String searchMode;
}
