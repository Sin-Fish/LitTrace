package com.littrace.paper.repository;

import com.littrace.paper.domain.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 璁烘枃鍏崇郴浠撳偍銆? */
public interface PaperRelationRepository extends JpaRepository<PaperRelation, Long> {

    /**
     * 鏌ヨ涓庢寚瀹氳鏂囩浉鍏崇殑鎵€鏈夊叧绯汇€?     *
     * @param sourcePaperId 婧愯鏂囦富閿?     * @param targetPaperId 鐩爣璁烘枃涓婚敭
     * @return 鍏崇郴鍒楄〃
     */
    List<PaperRelation> findBySourcePaperIdOrTargetPaperId(Long sourcePaperId, Long targetPaperId);

    List<PaperRelation> findAllBySourcePaperIdOrTargetPaperIdOrderByConfidenceDesc(Long sourcePaperId, Long targetPaperId);

    /**
     * 缁熻璁烘枃鐨勫嚭杈规暟閲忋€?     *
     * @param sourcePaperId 婧愯鏂囦富閿?     * @return 鍑鸿竟鏁伴噺
     */
    long countBySourcePaperId(Long sourcePaperId);

    /**
     * 缁熻璁烘枃鐨勫叆杈规暟閲忋€?     *
     * @param targetPaperId 鐩爣璁烘枃涓婚敭
     * @return 鍏ヨ竟鏁伴噺
     */
    long countByTargetPaperId(Long targetPaperId);
}

