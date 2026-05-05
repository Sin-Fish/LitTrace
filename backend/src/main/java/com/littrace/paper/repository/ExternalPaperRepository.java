package com.littrace.paper.repository;

import com.littrace.paper.domain.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExternalPaperRepository extends JpaRepository<ExternalPaper, Long> {

    List<ExternalPaper> findAllByStatusOrderByCreatedAtDesc(ExternalPaperStatus status);
}

