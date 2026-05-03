package com.aireader.paper;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/**
 * 论文切片仓储。
 */
public interface PaperChunkRepository extends JpaRepository<PaperChunk, Long> {

    /**
     * 按论文范围读取切片。
     *
     * @param paperIds 论文主键集合
     * @return 切片集合
     */
    List<PaperChunk> findAllByPaperIdInOrderByPaperIdAscSortIndexAsc(Collection<Long> paperIds);
}
