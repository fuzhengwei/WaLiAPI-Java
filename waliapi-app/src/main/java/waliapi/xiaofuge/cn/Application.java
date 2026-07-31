package waliapi.xiaofuge.cn;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@SpringBootApplication
@Configurable
@MapperScan("waliapi.xiaofuge.cn.infrastructure.dao")
public class Application {

    public static void main(String[] args){
        SpringApplication.run(Application.class);
    }

}
