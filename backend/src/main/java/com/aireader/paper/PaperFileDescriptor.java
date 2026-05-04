package com.aireader.paper;

import java.nio.file.Path;

/**
 * Describes a stored paper file for inline preview or download.
 *
 * @param originalFileName original uploaded file name
 * @param filePath absolute file path on disk
 */
public record PaperFileDescriptor(String originalFileName, Path filePath) {
}
