package com.skillbridge.util;

import com.skillbridge.entity.enums.ActivityType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Curated learning activities per skill. Used by the roadmap generator and the admin content overview. */
public final class LearningContentLibrary {

    public record Exercise(String title, String description, ActivityType type, double hours, String resourceUrl) {
    }

    private static final Map<String, List<Exercise>> LIBRARY = new LinkedHashMap<>();

    static {
        LIBRARY.put("Java Fundamentals", List.of(
                new Exercise("Java syntax drill: loops, arrays and methods", "Solve 10 small console exercises (sum of digits, prime check, pattern printing) without looking at solutions.", ActivityType.PRACTICE, 2.0, "https://docs.oracle.com/javase/tutorial/java/nutsandbolts/index.html"),
                new Exercise("Exception handling lab", "Rewrite a crashing program to validate input and throw/handle custom exceptions with clear messages.", ActivityType.PRACTICE, 1.5, "https://docs.oracle.com/javase/tutorial/essential/exceptions/index.html"),
                new Exercise("Collections tour", "Practice ArrayList, HashMap and HashSet by building a word-frequency counter from a text file.", ActivityType.COURSE, 2.0, "https://docs.oracle.com/javase/tutorial/collections/index.html")));

        LIBRARY.put("OOP & Inheritance", List.of(
                new Exercise("Model an employee hierarchy", "Create an abstract Employee class with FullTime and Contract subclasses, override calculateSalary() and demonstrate polymorphism.", ActivityType.PRACTICE, 2.0, "https://docs.oracle.com/javase/tutorial/java/IandI/index.html"),
                new Exercise("From inheritance to composition", "Refactor a deep inheritance tree into composition and explain the trade-offs in 5 lines.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Interface-driven payment service", "Define a PaymentMethod interface with two implementations and inject them into an OrderService.", ActivityType.PRACTICE, 2.0, null)));

        LIBRARY.put("Arrays & Strings", List.of(
                new Exercise("Two Sum and its variants", "Solve Two Sum, Best Time to Buy and Sell Stock and Maximum Subarray with brute force first, then optimise.", ActivityType.PRACTICE, 2.0, "https://leetcode.com/problemset/"),
                new Exercise("Binary search template", "Implement lower-bound binary search and use it to solve Search Insert Position and First Bad Version.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("String manipulation set", "Solve Reverse String, Valid Palindrome and Longest Common Prefix in the Coding Lab.", ActivityType.PRACTICE, 1.5, null)));

        LIBRARY.put("Hashing & Collections", List.of(
                new Exercise("Frequency counting patterns", "Solve Contains Duplicate, Valid Anagram and Group Anagrams using HashMap/HashSet.", ActivityType.PRACTICE, 2.0, null),
                new Exercise("Design a HashMap", "Explain how Java's HashMap resolves collisions and what happens when the load factor is exceeded.", ActivityType.READING, 1.0, "https://docs.oracle.com/javase/8/docs/api/java/util/HashMap.html"),
                new Exercise("Two Sum with a Map", "Re-implement Two Sum in O(n) and write down why the map removes the inner loop.", ActivityType.PRACTICE, 1.0, null)));

        LIBRARY.put("Two Pointers & Sliding Window", List.of(
                new Exercise("Opposite-end pointers", "Solve Valid Palindrome, Two Sum II (sorted input) and Container With Most Water.", ActivityType.PRACTICE, 2.0, null),
                new Exercise("Sliding window basics", "Solve Longest Substring Without Repeating Characters and Maximum Average Subarray I.", ActivityType.PRACTICE, 2.0, null),
                new Exercise("Visualise the window", "Draw the window boundaries for [2,3,4,1,5] with k=2 on paper before coding.", ActivityType.READING, 0.5, null)));

        LIBRARY.put("Recursion & Dynamic Programming", List.of(
                new Exercise("Recursion warm-up", "Implement factorial, Fibonacci and binary search recursively; write the base case and recursive step for each.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Memoization to tabulation", "Solve Climbing Stairs and House Robber with memoization, then convert to bottom-up DP.", ActivityType.PRACTICE, 2.5, null),
                new Exercise("DP problem checklist", "Write a one-page checklist: state, transition, base case, order of evaluation, space optimisation.", ActivityType.READING, 1.0, null)));

        LIBRARY.put("SQL Joins & Queries", List.of(
                new Exercise("Five joins on the same schema", "Using a students/courses/enrollments schema write INNER, LEFT, RIGHT, SELF and CROSS joins with expected row counts.", ActivityType.PRACTICE, 2.0, "https://dev.mysql.com/doc/refman/8.0/en/join.html"),
                new Exercise("GROUP BY + HAVING drill", "Find departments with more than 5 employees and the average salary per department.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Joins in Spring Data JPA", "Write JPQL queries with JOIN FETCH to load a course with its enrollments in one query.", ActivityType.COURSE, 2.0, "https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html")));

        LIBRARY.put("Database Design", List.of(
                new Exercise("ER diagram to 3NF", "Model a hospital appointment system, normalise to 3NF and list the foreign keys and indexes.", ActivityType.PRACTICE, 2.0, null),
                new Exercise("Indexing experiment", "Run EXPLAIN on a slow query, add an index and compare the plan.", ActivityType.PRACTICE, 1.5, "https://dev.mysql.com/doc/refman/8.0/en/explain.html"),
                new Exercise("Schema review checklist", "Document primary keys, unique constraints, timestamps and cascade rules for your project schema.", ActivityType.READING, 1.0, null)));

        LIBRARY.put("Debugging", List.of(
                new Exercise("Read the stack trace", "Take three failing Java programs, identify the exact line and root cause before editing anything.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Rubber-duck debugging log", "Fix a NullPointerException and an off-by-one bug and record: symptom, hypothesis, test, fix.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Use the AI Mentor: Find My Bug", "Paste a failing method into the AI Coding Mentor and answer its diagnostic questions.", ActivityType.PRACTICE, 1.0, null)));

        LIBRARY.put("Spring Boot", List.of(
                new Exercise("Build a CRUD REST service", "Create a Spring Boot service with @RestController, @Service, @Repository and validation for a Book entity.", ActivityType.COURSE, 3.0, "https://spring.io/guides/gs/rest-service"),
                new Exercise("Dependency injection practice", "Explain constructor vs field injection and refactor a service to constructor injection.", ActivityType.READING, 1.0, "https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html"),
                new Exercise("JPA relationships lab", "Map OneToMany and ManyToOne between Department and Employee; test cascading behaviour.", ActivityType.PRACTICE, 2.5, null)));

        LIBRARY.put("REST API Design", List.of(
                new Exercise("Resource modelling worksheet", "Design endpoints, verbs, status codes and payloads for a job application system.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Validate and handle errors", "Add Bean Validation and a @RestControllerAdvice returning consistent error JSON.", ActivityType.PRACTICE, 2.0, "https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html"),
                new Exercise("Secure with JWT", "Add a JWT filter and role-based authorization to a small API and test 401 vs 403 responses.", ActivityType.COURSE, 2.5, null)));

        LIBRARY.put("React Fundamentals", List.of(
                new Exercise("Hooks laboratory", "Build a component with useState, useEffect and a custom useFetch hook that calls a Spring Boot endpoint.", ActivityType.PRACTICE, 2.5, "https://react.dev/learn"),
                new Exercise("Forms and validation", "Create a controlled form with client-side validation and error messages.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("List rendering keys", "Rerender a filterable list and explain why stable keys matter.", ActivityType.READING, 0.5, null)));

        LIBRARY.put("Git & GitHub Workflow", List.of(
                new Exercise("Feature branch + pull request", "Create a feature branch, make two commits, open a PR and resolve a merge conflict.", ActivityType.PRACTICE, 1.5, "https://docs.github.com/en/get-started/using-github/github-flow"),
                new Exercise("Write a reviewer-friendly PR", "Write a PR description with what/why/how-tested and a screenshot.", ActivityType.PRACTICE, 0.5, null),
                new Exercise("Complete the Git scenario in the Industry Simulator", "Simulate a hotfix branch workflow and answer every step.", ActivityType.SIMULATION, 1.0, null)));

        LIBRARY.put("Testing & Code Quality", List.of(
                new Exercise("JUnit 5 first tests", "Write unit tests for a Calculator class covering happy paths, edge cases and exceptions.", ActivityType.PRACTICE, 2.0, "https://junit.org/junit5/docs/current/user-guide/"),
                new Exercise("Meaningful assertions", "Rewrite tests that assert only 'not null' into tests that assert behaviour.", ActivityType.READING, 0.75, null),
                new Exercise("Complete the Unit Testing scenario in the Industry Simulator", "Write and critique the tests described in the scenario.", ActivityType.SIMULATION, 1.0, null)));

        LIBRARY.put("Problem Solving", List.of(
                new Exercise("UMPIRE method practice", "Use Understand–Match–Plan–Implement–Review–Evaluate on three easy problems.", ActivityType.READING, 1.0, null),
                new Exercise("Constraints → complexity", "For 10 problems, decide the acceptable Big-O from the input constraints before coding.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Ask for hints, not answers", "Use the AI Mentor 'Give Me Hints' mode on your next stuck problem.", ActivityType.PRACTICE, 1.0, null)));

        LIBRARY.put("Clean Code & Review", List.of(
                new Exercise("Refactor a long method", "Split a 60-line method into cohesive small methods with intention-revealing names.", ActivityType.PRACTICE, 1.5, null),
                new Exercise("Self code review", "Run your last submission through the Code Review module and fix the top three findings.", ActivityType.PRACTICE, 1.0, null),
                new Exercise("OWASP top 10 skim", "Read about injection and broken access control and write two examples each.", ActivityType.READING, 1.0, "https://owasp.org/www-project-top-ten/")));

        LIBRARY.put("Agile & Collaboration", List.of(
                new Exercise("Write user stories with acceptance criteria", "Turn three feature ideas into INVEST user stories with Given/When/Then criteria.", ActivityType.PRACTICE, 1.0, null),
                new Exercise("Complete the Agile sprint scenario", "Estimate stories, plan a sprint and explain trade-offs in the Industry Simulator.", ActivityType.SIMULATION, 1.0, null),
                new Exercise("Give a constructive code review", "Review a peer's pull request using the three-question structure; attach the review to your portfolio.", ActivityType.PRACTICE, 1.0, "https://google.github.io/eng-practices/review/reviewer/" )));
    }

    private LearningContentLibrary() {
    }

    public static List<Exercise> exercisesFor(String skillName) {
        return LIBRARY.getOrDefault(skillName, List.of(
                new Exercise("Practice " + skillName, "Apply " + skillName + " in a small hands-on exercise and record what you learned.", ActivityType.PRACTICE, 1.5, null)));
    }

    public static Map<String, List<Exercise>> all() {
        return LIBRARY;
    }
}
