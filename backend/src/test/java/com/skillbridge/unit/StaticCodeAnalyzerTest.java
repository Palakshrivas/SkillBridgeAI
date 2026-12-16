package com.skillbridge.unit;

import com.skillbridge.util.StaticCodeAnalyzer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticCodeAnalyzerTest {

    @Test
    void flagsStringEqualityMagicNumbersAndPrintStackTrace() {
        String code = """
                public class OrderService {
                    public double calculateTotal(java.util.List<Double> items, String coupon) {
                        double total = 0;
                        for (Double price : items) {
                            total += price;
                        }
                        if (coupon == "SAVE10") {
                            total = total - total * 0.10;
                        }
                        try {
                            total = Math.round(total * 100) / 100.0;
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                        return total - 500;
                    }
                }
                """;

        StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze("java", code);

        assertTrue(analysis.bracketBalanced(), "braces in valid Java should be balanced");
        assertTrue(analysis.lineCount() > 10);
        assertTrue(analysis.count("CORRECTNESS") >= 1, "string == comparison must be flagged as a correctness issue");
        assertTrue(analysis.count("ERROR_HANDLING") >= 1, "printStackTrace() must be flagged");
        assertTrue(analysis.count("READABILITY") >= 1, "magic numbers must be flagged");
        assertTrue(analysis.findings().stream().anyMatch(f -> f.message().toLowerCase().contains("==")),
                "finding message should explain the string comparison issue");
    }

    @Test
    void flagsUnbalancedBracesAndEmptyCatch() {
        String code = "class Broken { void run() { try { int x = 1; } catch (Exception e) { } ";
        StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze("java", code);
        assertFalse(analysis.bracketBalanced(), "missing closing brace must be detected");
        assertTrue(analysis.count("ERROR_HANDLING") >= 1, "empty catch block must be flagged");
    }

    @Test
    void cleanCodeProducesNoHighSeverityFindingsAndHandlesEmptyInput() {
        String clean = """
                public class Adder {
                    public int add(int a, int b) {
                        return a + b;
                    }
                }
                """;
        StaticCodeAnalyzer.Analysis cleanAnalysis = StaticCodeAnalyzer.analyze("java", clean);
        assertTrue(cleanAnalysis.bracketBalanced());
        assertTrue(cleanAnalysis.findings().stream().noneMatch(f -> "HIGH".equals(f.severity())),
                "a trivially clean class must not produce HIGH severity findings");

        StaticCodeAnalyzer.Analysis empty = StaticCodeAnalyzer.analyze("java", "   ");
        assertEquals(1, empty.findings().size());
        assertEquals("HIGH", empty.findings().get(0).severity());
    }
}
