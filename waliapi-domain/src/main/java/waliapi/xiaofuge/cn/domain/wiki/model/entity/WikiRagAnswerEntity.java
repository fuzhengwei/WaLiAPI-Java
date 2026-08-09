package waliapi.xiaofuge.cn.domain.wiki.model.entity;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class WikiRagAnswerEntity {
    private String answer;
    private List<WikiAnswerSource> sources;
    private Map<String, Object> usage;

    @Data
    @Builder
    public static class WikiAnswerSource {
        private String path;
        private String title;
        private Double score;
        private String snippet;
    }
}
