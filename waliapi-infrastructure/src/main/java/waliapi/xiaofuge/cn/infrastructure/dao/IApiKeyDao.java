package waliapi.xiaofuge.cn.infrastructure.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import waliapi.xiaofuge.cn.infrastructure.dao.po.ApiKeyPO;

import java.util.List;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Mapper
public interface IApiKeyDao {
    List<ApiKeyPO> getAllApiKeys();

    ApiKeyPO getApiKeyById(@Param("id") String id);

    ApiKeyPO getApiKeyByKey(@Param("key") String key);

    int insertApiKey(ApiKeyPO apiKey);

    int updateApiKey(ApiKeyPO apiKey);

    int deleteApiKey(@Param("id") String id);

    int incrementQuotaUsed(@Param("id") String id, @Param("delta") long delta);
}
