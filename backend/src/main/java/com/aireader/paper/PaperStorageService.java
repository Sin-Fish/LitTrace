package com.aireader.paper;

import com.aireader.core.config.StorageProperties;
import com.aireader.core.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 论文原文件存储服务。
 */
@Service
public class PaperStorageService {

    private static final DateTimeFormatter FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final StorageProperties storageProperties;

    public PaperStorageService(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
    }

    /**
     * 保存上传的 PDF 文件。
     *
     * @param file 上传文件
     * @return 已保存文件的元信息
     */
    public StoredPaperFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        String originalFileName = file.getOriginalFilename();
        if (!StringUtils.hasText(originalFileName)) {
            throw new BusinessException("上传文件必须包含文件名");
        }
        if (!originalFileName.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("当前 MVP 仅支持 PDF 文件上传");
        }

        Path uploadDir = storageProperties.paperUploadDir().normalize().toAbsolutePath();
        String sanitizedName = originalFileName.replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}\\._-]", "_");
        String storedFileName = FILE_TIME_FORMATTER.format(LocalDateTime.now()) + "_"
                + UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;
        Path targetPath = uploadDir.resolve(storedFileName);

        try {
            Files.createDirectories(uploadDir);
            file.transferTo(targetPath);
            return new StoredPaperFile(originalFileName, targetPath);
        } catch (IOException exception) {
            throw new BusinessException("保存论文文件失败：" + exception.getMessage());
        }
    }

    /**
     * 删除已保存的原始文件。
     *
     * @param filePath 文件路径
     */
    public void deleteStoredFile(String filePath) {
        if (!StringUtils.hasText(filePath)) {
            return;
        }

        Path uploadDir = storageProperties.paperUploadDir().normalize().toAbsolutePath();
        Path targetPath = Path.of(filePath).normalize().toAbsolutePath();
        if (!targetPath.startsWith(uploadDir)) {
            throw new BusinessException("拒绝删除存储目录之外的文件");
        }

        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException exception) {
            throw new BusinessException("删除原文文件失败：" + exception.getMessage());
        }
    }

    /**
     * 已保存文件的元信息。
     *
     * @param originalFileName 原始文件名
     * @param filePath 保存路径
     */
    public record StoredPaperFile(String originalFileName, Path filePath) {
    }
}
