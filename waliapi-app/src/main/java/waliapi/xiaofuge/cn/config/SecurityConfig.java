package waliapi.xiaofuge.cn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import waliapi.xiaofuge.cn.domain.security.model.valobj.SecuritySettings;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Configuration
public class SecurityConfig {

    @Bean
    public SecuritySettings securitySettings() {
        return SecuritySettings.builder()
                .enabled(true)
                .mode("audit")
                .scanUnicode(true)
                .scanTools(true)
                .scanNetwork(true)
                .scanResponse(false)
                .redactSecrets(true)
                .blockOnCritical(false)
                .build();
    }
}
