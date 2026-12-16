package com.skillbridge.entity;

import com.skillbridge.entity.enums.AssessmentStatus;
import com.skillbridge.entity.enums.AssessmentType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "assessments", indexes = {
        @Index(name = "idx_assessment_student", columnList = "student_profile_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Assessment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentType type = AssessmentType.DIAGNOSTIC;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentStatus status = AssessmentStatus.IN_PROGRESS;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "theory_score")
    private Double theoryScore;

    @Column(name = "practical_score")
    private Double practicalScore;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @OneToMany(mappedBy = "assessment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<AssessmentQuestion> questions = new ArrayList<>();

    @OneToOne(mappedBy = "assessment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private AssessmentResult result;
}
