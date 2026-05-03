package com.aireader.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * HTTP 客户端配置。
 */
@Configuration
public class RestClientConfiguration {

    /**
     * 创建访问 AI 服务的 HTTP 客户端。
     *
     * @param properties AI 服务配置
     * @return RestClient 实例
     */
    @Bean
    public RestClient aiServiceRestClient(AiServiceProperties properties) {
        SimpleClientHttpRequestFactory request_factory = new SimpleClientHttpRequestFactory();
        int timeout_millis = Math.toIntExact(properties.timeout().toMillis());
        request_factory.setConnectTimeout(timeout_millis);
        request_factory.setReadTimeout(timeout_millis);
        return RestClient.builder()
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(request_factory)
                .build();
    }
}
