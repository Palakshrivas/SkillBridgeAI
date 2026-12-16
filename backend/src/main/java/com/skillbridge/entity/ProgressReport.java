package com.skillbridge.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "progress_reports", indexes = {
        @Index(name = "idx_progress_student", columnList = "student_profile_id")
})
@Getter
@Setter
@NoArgsConstructor
public class ProgressReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "period_label", nullable = false, length = 160)
    private String periodLabel;

    @Column(name = "readiness_score", nullable = false)
    private double readinessScore;

    @Column(name = "coding_score", nullable = false)
    private double codingScore;

    @Column(name = "problem_solving_score", nullable = false)
    private double problemSolvingScore;

    @Column(name = "project_score", nullable = false)
    private double projectScore;

    @Column(name = "debugging_score", nullable = false)
    private double debuggingScore;

    @Column(name = "database_api_score", nullable = false)
    private double databaseApiScore;

    @Column(name = "workflow_score", nullable = false)
    private double workflowScore;

    @Column(name = "communication_score", nullable = false)
    private double communicationScore;

    @Column(columnDefinition = "TEXT")
    private String strengths;

    @Column(columnDefinition = "TEXT")
    private String weaknesses;

    @Column(name = "recommended_actions", columnDefinition = "TEXT")
    private String recommendedActions;

    /** JSON snapshot of skill scores at report time. */
    @Column(name = "snapshot_json", columnDefinition = "TEXT")
    private String snapshotJson;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt = Instant.now();
}
