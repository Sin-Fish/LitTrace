package com.littrace.paper.repository;

import com.littrace.paper.domain.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

/**
 * 瑙ｆ瀽浠诲姟浠撳偍銆? */
public interface ParseTaskRepository extends JpaRepository<ParseTask, Long> {

    /**
     * 鎸夊垱寤烘椂闂村€掑簭璇诲彇浠诲姟椤点€?     *
     * @param pageable 鍒嗛〉鍙傛暟
     * @return 浠诲姟鍒嗛〉
     */
    Page<ParseTask> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 璇诲彇鏌愮瘒璁烘枃鏈€杩戜竴娆′换鍔°€?     *
     * @param paperId 璁烘枃涓婚敭
     * @return 鏈€杩戜换鍔?     */
    Optional<ParseTask> findTopByPaperIdOrderByCreatedAtDesc(Long paperId);

    /**
     * 鍙栭槦鍒椾腑鐨勪笅涓€涓緟鎵ц浠诲姟銆?     *
     * @param status 鐘舵€?     * @return 闃熼浠诲姟
     */
    Optional<ParseTask> findTopByStatusOrderByQueueOrderAscCreatedAtAsc(TaskStatus status);

    /**
     * 缁熻鎸囧畾鐘舵€佺殑浠诲姟鏁伴噺銆?     *
     * @param status 鐘舵€?     * @return 鏁伴噺
     */
    long countByStatus(TaskStatus status);

    /**
     * 缁熻鏌愮瘒璁烘枃鎷ユ湁鐨勪换鍔℃暟閲忋€?     *
     * @param paperId 璁烘枃涓婚敭
     * @return 浠诲姟鏁伴噺
     */
    long countByPaperId(Long paperId);

    /**
     * 璁＄畻闃熷垪浠诲姟涓殑鏈€灏忛『搴忓€笺€?     *
     * @param statuses 鐘舵€侀泦鍚?     * @return 鏈€灏忓€硷紱鑻ヤ笉瀛樺湪鍒欒繑鍥?0
     */
    @Query("select coalesce(min(task.queueOrder), 0) from ParseTask task where task.status in :statuses")
    long findMinQueueOrderByStatuses(@Param("statuses") Collection<TaskStatus> statuses);

    /**
     * 璁＄畻闃熷垪浠诲姟涓殑鏈€澶ч『搴忓€笺€?     *
     * @param statuses 鐘舵€侀泦鍚?     * @return 鏈€澶у€硷紱鑻ヤ笉瀛樺湪鍒欒繑鍥?0
     */
    @Query("select coalesce(max(task.queueOrder), 0) from ParseTask task where task.status in :statuses")
    long findMaxQueueOrderByStatuses(@Param("statuses") Collection<TaskStatus> statuses);
}

