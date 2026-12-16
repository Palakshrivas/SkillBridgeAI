package com.skillbridge.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "student_skills", uniqueConstraints = {
        @UniqueConstraint(name = "uk_student_skill", columnNames = {"student_profile_id", "skill_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class StudentSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(name = "theory_score", nullable = false)
    private double theoryScore = 0d;

    @Column(name = "practical_score", nullable = false)
    private double practicalScore = 0d;

    @Column(name = "theory_evidence_count", nullable = false)
    private int theoryEvidenceCount = 0;

    @Column(name = "practical_evidence_count", nullable = false)
    private int practicalEvidenceCount = 0;

    @Column(name = "last_updated_at")
    private Instant lastUpdatedAt;

    /** Theory minus practice, floored at zero. The core metric of the Skill Gap Analyzer. */
    @Transient
    public double getGap() {
        return Math.max(0d, Math.round((theoryScore - practicalScore) * 10d) / 10d);
    }
}
