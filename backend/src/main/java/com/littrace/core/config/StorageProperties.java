package com.littrace.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

/**
 * 本地文件存储配置。
 *
 * @param paperUploadDir 论文原文件保存目录
 */
@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(Path paperUploadDir) {
}
