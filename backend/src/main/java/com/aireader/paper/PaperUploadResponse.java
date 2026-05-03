package com.aireader.paper;

import java.util.List;

/**
 * 批量上传响应。
 *
 * @param uploadedCount 上传文件数量
 * @param paperIds 新建论文主键列表
 * @param taskIds 新建任务主键列表
 */
public record PaperUploadResponse(int uploadedCount, List<Long> paperIds, List<Long> taskIds) {
}
