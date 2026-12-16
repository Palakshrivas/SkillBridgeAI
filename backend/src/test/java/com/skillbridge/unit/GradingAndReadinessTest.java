package com.skillbridge.unit;

import com.skillbridge.service.impl.AssessmentService;
import com.skillbridge.service.impl.ReadinessService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradingAndReadinessTest {

    @Test
    void rubricCoverageRewardsSynonymsAndPartialAnswers() {
        String rubric = "hashmap|dictionary|hash table;single pass|one pass|o(n);store index|index map;edge case|duplicate";

        assertEquals(0d, AssessmentService.rubricCoverage("", rubric), 0.0001);
        assertEquals(0d, AssessmentService.rubricCoverage("I have no idea", rubric), 0.0001);
        assertEquals(0.25, AssessmentService.rubricCoverage("Use a HashMap and loop", rubric), 0.0001);
        assertEquals(0.75, AssessmentService.rubricCoverage("Use a hashmap in one pass, checking edge cases", rubric), 0.0001);
        assertEquals(0.5, AssessmentService.rubricCoverage("A hashmap works even without a single pass", rubric), 0.0001);
        assertEquals(1.0, AssessmentService.rubricCoverage(
                "Use a Dictionary with an index map for a SINGLE PASS and handle DUPLICATE values.", rubric), 0.0001);
    }

    @Test
    void readinessLevelsReflectGates() {
        assertEquals("Not assessed", ReadinessService.level(0, false));
        assertEquals("Not assessed", ReadinessService.level(95, false));
        assertEquals("Beginner", ReadinessService.level(10, true));
        assertEquals("Emerging", ReadinessService.level(30, true));
        assertEquals("Developing", ReadinessService.level(55, true));
        assertEquals("Job Ready", ReadinessService.level(70, true));
        assertEquals("Industry Ready", ReadinessService.level(85, true));
    }

    @Test
    void defaultWeightsSumToOne() {
        Map<String, Double> weights = ReadinessService.defaultWeights();
        assertEquals(7, weights.size());
        double sum = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(1.0, sum, 0.0001);
        assertTrue(weights.keySet().containsAll(java.util.List.of(
                "coding", "problemSolving", "projectDevelopment", "debugging", "databaseApi", "workflow", "communication")));
    }
}
