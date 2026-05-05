package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

import java.nio.file.Path;

/**
 * Describes a stored paper file for inline preview or download.
 *
 * @param originalFileName original uploaded file name
 * @param filePath absolute file path on disk
 */
public record PaperFileDescriptor(String originalFileName, Path filePath) {
}

