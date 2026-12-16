package com.skillbridge.entity;

import com.skillbridge.entity.enums.Difficulty;
import com.skillbridge.entity.enums.ProjectCategory;
import com.skillbridge.entity.enums.ProjectStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects", indexes = {
        @Index(name = "idx_project_student", columnList = "student_profile_id"),
        @Index(name = "idx_project_category", columnList = "category")
})
@Getter
@Setter
@NoArgsConstructor
public class Project extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id")
    private StudentProfile studentProfile;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProjectCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty = Difficulty.MEDIUM;

    @Column(name = "problem_statement", columnDefinition = "TEXT", nullable = false)
    private String problemStatement;

    @Column(name = "business_use_case", columnDefinition = "TEXT")
    private String businessUseCase;

    @Column(columnDefinition = "TEXT")
    private String technologies;

    @Column(name = "functional_requirements", columnDefinition = "TEXT")
    private String functionalRequirements;

    @Column(name = "non_functional_requirements", columnDefinition = "TEXT")
    private String nonFunctionalRequirements;

    @Column(name = "database_schema", columnDefinition = "TEXT")
    private String databaseSchema;

    @Column(name = "api_endpoints", columnDefinition = "TEXT")
    private String apiEndpoints;

    @Column(name = "testing_requirements", columnDefinition = "TEXT")
    private String testingRequirements;

    @Column(name = "deployment_requirements", columnDefinition = "TEXT")
    private String deploymentRequirements;

    @Column(name = "evaluation_criteria", columnDefinition = "TEXT")
    private String evaluationCriteria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.GENERATED;

    @Column(name = "is_template", nullable = false)
    private boolean template = false;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @Column(name = "started_at")
    private java.time.Instant startedAt;

    @Column(name = "ai_generated", nullable = false)
    private boolean aiGenerated = false;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<ProjectMilestone> milestones = new ArrayList<>();
}
