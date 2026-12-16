package com.skillbridge.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "student_profiles")
@Getter
@Setter
@NoArgsConstructor
public class StudentProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 120)
    private String degree;

    @Column(length = 160)
    private String college;

    @Column(length = 80)
    private String branch;

    private Integer semester;

    private Double cgpa;

    @Column(name = "programming_languages", length = 500)
    private String programmingLanguages;

    @Column(name = "technical_skills", length = 1000)
    private String technicalSkills;

    @Column(name = "career_goal", length = 255)
    private String careerGoal;

    @Column(name = "previous_projects", columnDefinition = "TEXT")
    private String previousProjects;

    @Column(name = "learning_streak", nullable = false)
    private int learningStreak = 0;

    @Column(name = "last_active_at")
    private Instant lastActiveAt;

    @Column(name = "onboarding_completed", nullable = false)
    private boolean onboardingCompleted = false;

    @OneToMany(mappedBy = "studentProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentSkill> skills = new ArrayList<>();

    public String getDisplayName() {
        return user != null ? user.getFullName() : "Student";
    }
}
