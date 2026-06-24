package com.zhrj.exam.config;

import com.alibaba.druid.pool.DruidDataSource;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * 向容器注入 DruidDataSource Bean，Spring Boot 检测到已有 DataSource 后不再自动创建 HikariCP
 * — @ConfigurationProperties("spring.datasource") 将 application-druid.yml 中的 url/username/password 自动绑定
 */
@Configuration
public class DruidDataSourceConfig {

    @ConfigurationProperties("spring.datasource")
    @Bean
    public DataSource dataSource() {
        return new DruidDataSource();
    }

}
