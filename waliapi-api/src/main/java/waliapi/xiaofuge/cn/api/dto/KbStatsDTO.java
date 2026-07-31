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
public class KbStatsDTO {
    private String kbId;
    private int docCount;
    private int chunkCount;
    private long totalTokens;
    private int conversationCount;
    private String indexStatus;
    private String lastDocName;
    private String lastDocAt;
}
