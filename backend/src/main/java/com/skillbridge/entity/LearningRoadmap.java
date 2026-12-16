package com.skillbridge.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "learning_roadmaps", indexes = {
        @Index(name = "idx_roadmap_student", columnList = "student_profile_id")
})
@Getter
@Setter
@NoArgsConstructor
public class LearningRoadmap extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "target_weeks", nullable = false)
    private int targetWeeks = 6;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt = Instant.now();

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @OneToMany(mappedBy = "roadmap", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("weekNumber ASC, id ASC")
    private List<LearningActivity> activities = new ArrayList<>();
}
