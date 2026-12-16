package com.skillbridge.entity;

import com.skillbridge.entity.enums.AssessmentSection;
import com.skillbridge.entity.enums.Difficulty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "assessment_questions")
@Getter
@Setter
@NoArgsConstructor
public class AssessmentQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentSection section;

    @Column(nullable = false, length = 1000)
    private String prompt;

    /** JSON array of options for theory questions; null for practical tasks. */
    @Column(columnDefinition = "TEXT")
    private String options;

    /** Zero-based index of the correct option for theory questions. */
    @Column(name = "correct_option")
    private Integer correctOption;

    /** Model answer / rubric for practical tasks. */
    @Column(name = "expected_answer", columnDefinition = "TEXT")
    private String expectedAnswer;

    @Column(nullable = false)
    private int points = 10;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty = Difficulty.EASY;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "challenge_id")
    private CodingChallenge challenge;

    @Column(name = "student_answer", columnDefinition = "TEXT")
    private String studentAnswer;

    @Column(name = "awarded_points")
    private Integer awardedPoints;

    @Column(nullable = false)
    private boolean answered = false;
}
