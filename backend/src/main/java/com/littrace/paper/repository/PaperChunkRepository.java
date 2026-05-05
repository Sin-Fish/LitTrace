package com.littrace.paper.repository;

import com.littrace.paper.domain.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/**
 * 璁烘枃鍒囩墖浠撳偍銆? */
public interface PaperChunkRepository extends JpaRepository<PaperChunk, Long> {

    /**
     * 鎸夎鏂囪寖鍥磋鍙栧垏鐗囥€?     *
     * @param paperIds 璁烘枃涓婚敭闆嗗悎
     * @return 鍒囩墖闆嗗悎
     */
    List<PaperChunk> findAllByPaperIdInOrderByPaperIdAscSortIndexAsc(Collection<Long> paperIds);
}

