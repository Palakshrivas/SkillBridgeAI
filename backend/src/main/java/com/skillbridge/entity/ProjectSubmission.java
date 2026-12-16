package com.skillbridge.entity;

import com.skillbridge.entity.enums.SubmissionReviewStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "project_submissions")
@Getter
@Setter
@NoArgsConstructor
public class ProjectSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "github_url", length = 500)
    private String githubUrl;

    @Column(name = "documentation_url", length = 500)
    private String documentationUrl;

    @Column(name = "deployment_url", length = 500)
    private String deploymentUrl;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionReviewStatus status = SubmissionReviewStatus.SUBMITTED;

    @Column(name = "ai_feedback", columnDefinition = "TEXT")
    private String aiFeedback;

    @Column(name = "ai_score")
    private Double aiScore;

    @Column(name = "requirement_coverage", columnDefinition = "TEXT")
    private String requirementCoverage;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "reviewed_at")
    private Instant reviewedAt;
}
