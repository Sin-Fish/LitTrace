package com.aireader.paper;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 解析任务仓储。
 */
public interface ParseTaskRepository extends JpaRepository<ParseTask, Long> {

    /**
     * 按创建时间倒序读取任务页。
     *
     * @param pageable 分页参数
     * @return 任务分页
     */
    Page<ParseTask> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 读取某篇论文最近一次任务。
     *
     * @param paperId 论文主键
     * @return 最近任务
     */
    Optional<ParseTask> findTopByPaperIdOrderByCreatedAtDesc(Long paperId);
}
