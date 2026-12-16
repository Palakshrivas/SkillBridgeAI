package com.skillbridge.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "code_reviews", indexes = {
        @Index(name = "idx_code_review_student", columnList = "student_profile_id")
})
@Getter
@Setter
@NoArgsConstructor
public class CodeReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 30)
    private String language = "java";

    @Column(name = "source_code", columnDefinition = "LONGTEXT", nullable = false)
    private String sourceCode;

    @Column(name = "correctness_score", nullable = false)
    private double correctnessScore;

    @Column(name = "readability_score", nullable = false)
    private double readabilityScore;

    @Column(name = "naming_score", nullable = false)
    private double namingScore;

    @Column(name = "error_handling_score", nullable = false)
    private double errorHandlingScore;

    @Column(name = "structure_score", nullable = false)
    private double structureScore;

    @Column(name = "performance_score", nullable = false)
    private double performanceScore;

    @Column(name = "security_score", nullable = false)
    private double securityScore;

    @Column(name = "overall_score", nullable = false)
    private double overallScore;

    @Column(columnDefinition = "TEXT")
    private String summary;

    /** JSON array of findings: {severity, category, line, message, suggestion}. */
    @Column(columnDefinition = "TEXT")
    private String findings;

    @Column(name = "automated_test_status", length = 120)
    private String automatedTestStatus;

    @Column(name = "automated_test_details", columnDefinition = "TEXT")
    private String automatedTestDetails;

    @Column(name = "ai_generated", nullable = false)
    private boolean aiGenerated = false;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
