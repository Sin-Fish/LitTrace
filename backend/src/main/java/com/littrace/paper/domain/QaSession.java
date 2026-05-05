package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 闂瓟浼氳瘽瀹炰綋銆? */
@Entity
@Table(name = "qa_session")
public class QaSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paper_id")
    private Paper paper;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(columnDefinition = "TEXT")
    private String answer;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private QaScope scope;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<QaEvidence> evidences = new ArrayList<>();

    protected QaSession() {
    }

    private QaSession(Long userId, Paper paper, String question, QaScope scope) {
        this.userId = userId;
        this.paper = paper;
        this.question = question;
        this.scope = scope;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public static QaSession create(Long userId, Paper paper, String question, QaScope scope) {
        return new QaSession(userId, paper, question, scope);
    }

    public void complete(String answer) {
        this.answer = answer;
        touch();
    }

    public void addEvidence(QaEvidence evidence) {
        evidence.attachTo(this);
        this.evidences.add(evidence);
        touch();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Paper getPaper() {
        return paper;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public QaScope getScope() {
        return scope;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<QaEvidence> getEvidences() {
        return evidences;
    }

    private void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}

