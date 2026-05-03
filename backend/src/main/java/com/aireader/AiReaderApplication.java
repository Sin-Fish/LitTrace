package com.aireader;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * AIReader 后端启动入口。
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class AiReaderApplication {

    /**
     * 启动 Spring Boot 应用。
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(AiReaderApplication.class, args);
    }
}
