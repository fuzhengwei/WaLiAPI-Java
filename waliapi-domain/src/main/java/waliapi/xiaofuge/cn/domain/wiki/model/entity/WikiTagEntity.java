package waliapi.xiaofuge.cn.domain.wiki.model.entity;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WikiTagEntity {
    private String word;
    private Integer count;
}
