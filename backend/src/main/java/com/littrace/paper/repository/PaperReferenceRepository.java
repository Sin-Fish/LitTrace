package com.littrace.paper.repository;

import com.littrace.paper.domain.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 璁烘枃鍙傝€冩枃鐚粨鍌ㄣ€? */
public interface PaperReferenceRepository extends JpaRepository<PaperReference, Long> {

    /**
     * 鎸夎鏂囪鍙栧弬鑰冩枃鐚€?     *
     * @param paperId 璁烘枃涓婚敭
     * @return 鍙傝€冩枃鐚垪琛?     */
    List<PaperReference> findByPaperIdOrderByIdAsc(Long paperId);
}

