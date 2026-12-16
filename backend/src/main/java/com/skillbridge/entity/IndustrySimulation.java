package com.skillbridge.entity;

import com.skillbridge.entity.enums.Difficulty;
import com.skillbridge.entity.enums.SimulationStatus;
import com.skillbridge.entity.enums.SimulationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "industry_simulations")
@Getter
@Setter
@NoArgsConstructor
public class IndustrySimulation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id")
    private StudentProfile studentProfile;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "scenario_type", nullable = false, length = 30)
    private SimulationType scenarioType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty = Difficulty.MEDIUM;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    /** JSON array of ordered scenario steps with instructions and expected commands/answers. */
    @Column(name = "steps_json", columnDefinition = "TEXT")
    private String stepsJson;

    @Column(name = "expected_outcome", columnDefinition = "TEXT")
    private String expectedOutcome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SimulationStatus status = SimulationStatus.AVAILABLE;

    @Column(name = "submitted_answer", columnDefinition = "TEXT")
    private String submittedAnswer;

    private Double score;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}
