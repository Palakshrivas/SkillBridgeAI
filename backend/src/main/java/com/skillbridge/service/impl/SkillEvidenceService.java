package com.skillbridge.service.impl;

import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.Skill;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.StudentSkill;
import com.skillbridge.entity.enums.SkillCategory;
import com.skillbridge.repository.SkillRepository;
import com.skillbridge.repository.StudentProfileRepository;
import com.skillbridge.repository.StudentSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Single source of truth for the student's evidence-backed skill profile.
 * Every theory/practical score is an incremental average of REAL recorded evidence
 * (assessment answers, graded practical tasks, evaluated submissions, project evaluations).
 * Nothing here is random or hard-coded per student.
 */
@Service
public class SkillEvidenceService {

    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;
    private final StudentProfileRepository studentProfileRepository;

    public SkillEvidenceService(StudentSkillRepository studentSkillRepository, SkillRepository skillRepository,
                                StudentProfileRepository studentProfileRepository) {
        this.studentSkillRepository = studentSkillRepository;
        this.skillRepository = skillRepository;
        this.studentProfileRepository = studentProfileRepository;
    }

    /** Makes sure the profile has a (zero-evidence) row for every skill in the catalogue. */
    @Transactional
    public List<StudentSkill> ensureSkillRows(StudentProfile profile) {
        List<StudentSkill> existing = new ArrayList<>(studentSkillRepository.findByStudentProfileId(profile.getId()));
        for (Skill skill : skillRepository.findAll()) {
            boolean present = existing.stream().anyMatch(s -> s.getSkill().getId().equals(skill.getId()));
            if (!present) {
                StudentSkill row = new StudentSkill();
                row.setStudentProfile(profile);
                row.setSkill(skill);
                existing.add(studentSkillRepository.save(row));
            }
        }
        existing.sort(Comparator.comparing(s -> s.getSkill().getId()));
        return existing;
    }

    @Transactional
    public StudentSkill recordTheory(StudentProfile profile, Skill skill, double scorePercent) {
        return record(profile, skill, clamp(scorePercent), true);
    }

    @Transactional
    public StudentSkill recordPractical(StudentProfile profile, Skill skill, double scorePercent) {
        return record(profile, skill, clamp(scorePercent), false);
    }

    @Transactional
    public void recordTheoryByName(StudentProfile profile, String skillName, double scorePercent) {
        findSkill(skillName).ifPresent(skill -> recordTheory(profile, skill, scorePercent));
    }

    @Transactional
    public void recordPracticalByName(StudentProfile profile, String skillName, double scorePercent) {
        findSkill(skillName).ifPresent(skill -> recordPractical(profile, skill, scorePercent));
    }

    public Optional<Skill> findSkill(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return skillRepository.findByNameIgnoreCase(name.trim());
    }

    private StudentSkill record(StudentProfile profile, Skill skill, double score, boolean theory) {
        if (profile == null || skill == null) {
            return null;
        }
        StudentSkill row = studentSkillRepository
                .findByStudentProfileIdAndSkillId(profile.getId(), skill.getId())
                .orElseGet(() -> {
                    StudentSkill created = new StudentSkill();
                    created.setStudentProfile(profile);
                    created.setSkill(skill);
                    return created;
                });
        if (theory) {
            int n = row.getTheoryEvidenceCount();
            row.setTheoryScore(round((row.getTheoryScore() * n + score) / (n + 1)));
            row.setTheoryEvidenceCount(n + 1);
        } else {
            int n = row.getPracticalEvidenceCount();
            row.setPracticalScore(round((row.getPracticalScore() * n + score) / (n + 1)));
            row.setPracticalEvidenceCount(n + 1);
        }
        row.setLastUpdatedAt(Instant.now());
        StudentSkill saved = studentSkillRepository.save(row);
        profile.setLastActiveAt(Instant.now());
        studentProfileRepository.save(profile);
        return saved;
    }

    public List<StudentSkill> rows(StudentProfile profile) {
        return studentSkillRepository.findByStudentProfileId(profile.getId());
    }

    public SkillDtos.SkillScoreDto toDto(StudentSkill row) {
        boolean assessed = row.getTheoryEvidenceCount() > 0 || row.getPracticalEvidenceCount() > 0;
        return new SkillDtos.SkillScoreDto(
                row.getSkill().getId(),
                row.getSkill().getName(),
                row.getSkill().getCategory().name(),
                row.getSkill().getDescription(),
                round(row.getTheoryScore()),
                round(row.getPracticalScore()),
                round(row.getGap()),
                row.getTheoryEvidenceCount(),
                row.getPracticalEvidenceCount(),
                status(row));
    }

    /** Classification used across the UI and recommendations. */
    public String status(StudentSkill row) {
        int theoryN = row.getTheoryEvidenceCount();
        int practicalN = row.getPracticalEvidenceCount();
        if (theoryN == 0 && practicalN == 0) {
            return "NOT_ASSESSED";
        }
        double theory = row.getTheoryScore();
        double practical = row.getPracticalScore();
        double gap = row.getGap();
        if (theoryN > 0 && theory >= 55 && gap >= 20) {
            return "GAP";
        }
        if (practicalN > 0 && practical >= 70 && gap < 15) {
            return "STRONG";
        }
        if (practicalN > 0 && practical < 40) {
            return "WEAK";
        }
        if (theoryN == 0 && practicalN == 0) {
            return "NOT_ASSESSED";
        }
        return "DEVELOPING";
    }

    public static double round(double value) {
        return Math.round(value * 10d) / 10d;
    }

    public static double clamp(double value) {
        return Math.max(0d, Math.min(100d, value));
    }

    /** Default catalogue seeded on startup. Each skill is industry-relevant and mapped to a category. */
    public static List<Skill> defaultCatalogue() {
        return List.of(
                new Skill("Java Fundamentals", SkillCategory.JAVA, "Core Java syntax, types, control flow, methods, exception handling and the standard library."),
                new Skill("OOP & Inheritance", SkillCategory.OOP, "Classes, objects, encapsulation, inheritance, polymorphism, interfaces and composition."),
                new Skill("Arrays & Strings", SkillCategory.DSA, "Traversal, in-place operations, prefix sums, binary search and string manipulation."),
                new Skill("Hashing & Collections", SkillCategory.DSA, "Choosing and using HashMap, HashSet, List implementations and frequency counting."),
                new Skill("Two Pointers & Sliding Window", SkillCategory.DSA, "Linear-time techniques on sorted arrays, strings and subarray problems."),
                new Skill("Recursion & Dynamic Programming", SkillCategory.DSA, "Recursive thinking, memoization, tabulation and overlapping subproblems."),
                new Skill("SQL Joins & Queries", SkillCategory.SQL, "INNER/LEFT joins, GROUP BY, HAVING, subqueries and parameterized queries."),
                new Skill("Database Design", SkillCategory.DATABASE, "Normalization, keys, relationships, indexes and schema modelling for real applications."),
                new Skill("Debugging", SkillCategory.DEBUGGING, "Reading stack traces, forming hypotheses, reproducing bugs and fixing root causes."),
                new Skill("Spring Boot", SkillCategory.SPRING, "Dependency injection, REST controllers, JPA repositories, validation and configuration."),
                new Skill("REST API Design", SkillCategory.REST_API, "Resource modelling, HTTP verbs, status codes, DTOs, pagination and authentication."),
                new Skill("React Fundamentals", SkillCategory.REACT, "Components, props, state, hooks, effects, forms and API integration."),
                new Skill("Git & GitHub Workflow", SkillCategory.WORKFLOW, "Branching, commits, pull requests, resolving conflicts and code review etiquette."),
                new Skill("Testing & Code Quality", SkillCategory.TESTING, "Unit testing, edge cases, assertions, test structure and readable code."),
                new Skill("Problem Solving", SkillCategory.PROBLEM_SOLVING, "Breaking problems down, choosing data structures and analysing trade-offs before coding."),
                new Skill("Clean Code & Review", SkillCategory.SOFTWARE_FUNDAMENTALS, "Naming, small functions, error handling, security basics and constructive reviews."),
                new Skill("Agile & Collaboration", SkillCategory.COMMUNICATION, "Sprints, stand-ups, user stories, estimation and communicating technical decisions.")
        );
    }
}
