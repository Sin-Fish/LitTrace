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
     * @return 已保存文件的信息
     */
    public StoredPaperFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        String original_file_name = file.getOriginalFilename();
        if (!StringUtils.hasText(original_file_name)) {
            throw new BusinessException("上传文件必须包含文件名");
        }
        if (!original_file_name.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("当前 MVP 仅支持 PDF 文件上传");
        }

        Path upload_dir = storageProperties.paperUploadDir().normalize().toAbsolutePath();
        String sanitized_name = original_file_name.replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}\\._-]", "_");
        String stored_file_name = FILE_TIME_FORMATTER.format(LocalDateTime.now()) + "_"
                + UUID.randomUUID().toString().substring(0, 8) + "_" + sanitized_name;
        Path target_path = upload_dir.resolve(stored_file_name);

        try {
            Files.createDirectories(upload_dir);
            file.transferTo(target_path);
            return new StoredPaperFile(original_file_name, target_path);
        } catch (IOException exception) {
            throw new BusinessException("保存论文文件失败：" + exception.getMessage());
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
