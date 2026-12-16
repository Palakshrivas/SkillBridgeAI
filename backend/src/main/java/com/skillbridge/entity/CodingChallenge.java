package com.skillbridge.entity;

import com.skillbridge.entity.enums.Difficulty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "coding_challenges", indexes = {
        @Index(name = "idx_challenge_category", columnList = "category"),
        @Index(name = "idx_challenge_difficulty", columnList = "difficulty")
})
@Getter
@Setter
@NoArgsConstructor
public class CodingChallenge extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 160)
    private String slug;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "input_format", length = 1000)
    private String inputFormat;

    @Column(name = "output_format", length = 1000)
    private String outputFormat;

    @Column(name = "starter_code", columnDefinition = "TEXT")
    private String starterCode;

    @Column(name = "solution_hint", columnDefinition = "TEXT")
    private String solutionHint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty = Difficulty.EASY;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(name = "primary_language", nullable = false, length = 30)
    private String primaryLanguage = "java";

    @Column(nullable = false)
    private int points = 10;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @OneToMany(mappedBy = "challenge", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("orderIndex ASC")
    private List<CodingTestCase> testCases = new ArrayList<>();
}
