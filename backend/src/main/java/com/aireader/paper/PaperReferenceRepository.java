package com.aireader.paper;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 论文参考文献仓储。
 */
public interface PaperReferenceRepository extends JpaRepository<PaperReference, Long> {

    /**
     * 按论文读取参考文献。
     *
     * @param paperId 论文主键
     * @return 参考文献列表
     */
    List<PaperReference> findByPaperIdOrderByIdAsc(Long paperId);
}
