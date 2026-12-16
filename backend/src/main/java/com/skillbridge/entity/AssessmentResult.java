package com.skillbridge.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "assessment_results")
@Getter
@Setter
@NoArgsConstructor
public class AssessmentResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false, unique = true)
    private Assessment assessment;

    @Column(name = "theory_score", nullable = false)
    private double theoryScore;

    @Column(name = "practical_score", nullable = false)
    private double practicalScore;

    @Column(name = "gap_score", nullable = false)
    private double gapScore;

    @Column(name = "strongest_skills", length = 500)
    private String strongestSkills;

    @Column(name = "weakest_skills", length = 500)
    private String weakestSkills;

    @Column(name = "missing_industry_skills", length = 1000)
    private String missingIndustrySkills;

    @Column(name = "recommended_exercises", columnDefinition = "TEXT")
    private String recommendedExercises;

    @Column(name = "recommended_projects", columnDefinition = "TEXT")
    private String recommendedProjects;

    @Column(name = "roadmap_summary", columnDefinition = "TEXT")
    private String roadmapSummary;

    @Column(name = "narrative", columnDefinition = "TEXT")
    private String narrative;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt = Instant.now();

    @Column(name = "ai_generated", nullable = false)
    private boolean aiGenerated = false;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;
}
