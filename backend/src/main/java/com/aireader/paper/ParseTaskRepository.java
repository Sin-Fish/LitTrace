package com.aireader.paper;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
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

    /**
     * 取队列中的下一个待执行任务。
     *
     * @param status 状态
     * @return 队首任务
     */
    Optional<ParseTask> findTopByStatusOrderByQueueOrderAscCreatedAtAsc(TaskStatus status);

    /**
     * 统计指定状态的任务数量。
     *
     * @param status 状态
     * @return 数量
     */
    long countByStatus(TaskStatus status);

    /**
     * 统计某篇论文拥有的任务数量。
     *
     * @param paperId 论文主键
     * @return 任务数量
     */
    long countByPaperId(Long paperId);

    /**
     * 计算队列任务中的最小顺序值。
     *
     * @param statuses 状态集合
     * @return 最小值；若不存在则返回 0
     */
    @Query("select coalesce(min(task.queueOrder), 0) from ParseTask task where task.status in :statuses")
    long findMinQueueOrderByStatuses(@Param("statuses") Collection<TaskStatus> statuses);

    /**
     * 计算队列任务中的最大顺序值。
     *
     * @param statuses 状态集合
     * @return 最大值；若不存在则返回 0
     */
    @Query("select coalesce(max(task.queueOrder), 0) from ParseTask task where task.status in :statuses")
    long findMaxQueueOrderByStatuses(@Param("statuses") Collection<TaskStatus> statuses);
}
