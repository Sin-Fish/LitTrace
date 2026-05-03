package com.aireader.paper;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 论文关系仓储。
 */
public interface PaperRelationRepository extends JpaRepository<PaperRelation, Long> {

    /**
     * 查询与指定论文相关的所有关系。
     *
     * @param sourcePaperId 源论文主键
     * @param targetPaperId 目标论文主键
     * @return 关系列表
     */
    List<PaperRelation> findBySourcePaperIdOrTargetPaperId(Long sourcePaperId, Long targetPaperId);

    /**
     * 统计论文的出边数量。
     *
     * @param sourcePaperId 源论文主键
     * @return 出边数量
     */
    long countBySourcePaperId(Long sourcePaperId);

    /**
     * 统计论文的入边数量。
     *
     * @param targetPaperId 目标论文主键
     * @return 入边数量
     */
    long countByTargetPaperId(Long targetPaperId);
}
