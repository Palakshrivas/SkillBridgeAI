package com.skillbridge.service.impl;

import com.skillbridge.entity.enums.AssessmentSection;
import com.skillbridge.entity.enums.AssessmentType;
import com.skillbridge.entity.enums.Difficulty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Diagnostic / final assessment blueprint.
 * THEORY questions are graded by exact option; PRACTICAL tasks are graded by
 * deterministic rubric coverage (groups separated by ';', synonyms by '|').
 */
@Component
public class AssessmentBank {

    public record QuestionSpec(
            AssessmentSection section,
            String prompt,
            List<String> options,
            Integer correctOption,
            String rubric,
            String skillName,
            int points,
            Difficulty difficulty) {
    }

    private final List<QuestionSpec> blueprint = List.of(
            // ---------------- THEORY (8 x 10 = 80) ----------------
            new QuestionSpec(AssessmentSection.THEORY,
                    "What is printed by `System.out.println(10 / 3 + 0.5);` in Java?",
                    List.of("3.5", "3.8333...", "3.0", "Compilation error"), 0, null,
                    "Java Fundamentals", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.THEORY,
                    "Which statement about inheritance in Java is TRUE?",
                    List.of("A subclass inherits private fields and methods directly",
                            "A subclass can override a method only if it is not final",
                            "Java allows multiple inheritance of classes",
                            "Constructors are inherited by subclasses"), 1, null,
                    "OOP & Inheritance", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.THEORY,
                    "What is the worst-case time complexity of binary search on a sorted array of n elements?",
                    List.of("O(1)", "O(log n)", "O(n)", "O(n log n)"), 1, null,
                    "Arrays & Strings", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.THEORY,
                    "Which JOIN returns every row from the left table plus matching rows from the right table, with NULLs where there is no match?",
                    List.of("INNER JOIN", "LEFT JOIN", "RIGHT JOIN", "CROSS JOIN"), 1, null,
                    "SQL Joins & Queries", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.THEORY,
                    "You must find two numbers in an UNSORTED array that add up to a target. Which approach gives O(n) average time?",
                    List.of("Sort the array, then binary search for each element",
                            "Use two nested loops over all pairs",
                            "Scan once, storing each seen value in a HashMap",
                            "Try every pair but stop early when found"), 2, null,
                    "Problem Solving", 10, Difficulty.MEDIUM),
            new QuestionSpec(AssessmentSection.THEORY,
                    "A Java program throws NullPointerException at `order.getCustomer().getName()`. What is the most likely cause?",
                    List.of("order is a primitive type", "getCustomer() returned null", "getName() is a static method", "The JVM ran out of memory"), 1, null,
                    "Debugging", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.THEORY,
                    "Which HTTP status code should be returned when a client submits invalid input while creating a resource?",
                    List.of("200 OK", "201 Created", "400 Bad Request", "500 Internal Server Error"), 2, null,
                    "REST API Design", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.THEORY,
                    "In Spring Boot, what is the main purpose of @Transactional on a service method?",
                    List.of("It validates the request body",
                            "It binds HTTP query parameters to method arguments",
                            "It runs the method's database work atomically inside one transaction",
                            "It caches the method's return value"), 2, null,
                    "Spring Boot", 10, Difficulty.MEDIUM),

            // ---------------- PRACTICAL (8 x 10 = 80) ----------------
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "Write a Java code snippet that defines an abstract class Shape with an abstract method area(), and a subclass Circle that stores a radius and implements area(). Show polymorphism by calling area() through a Shape reference.",
                    null, null,
                    "abstract class;abstract double area|abstract area;extends shape;radius;@override|double area();= new circle|new circle",
                    "OOP & Inheritance", 10, Difficulty.MEDIUM),
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "Write a Java method `int[] twoSum(int[] nums, int target)` that returns the indices of the two numbers adding up to target (exactly one solution exists). Use a HashMap so it runs in O(n).",
                    null, null,
                    "hashmap|map<;containskey|get(|getOrDefault;put(;return new int|new int[];for (|for(",
                    "Arrays & Strings", 10, Difficulty.MEDIUM),
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "Table students(id, name) and table enrollments(id, student_id, course, grade). Write an SQL query that returns every student's name with their number of enrollments, INCLUDING students with zero enrollments, ordered by enrollment count descending.",
                    null, null,
                    "left join;group by;count(;on ;order by;desc",
                    "SQL Joins & Queries", 10, Difficulty.MEDIUM),
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "This Java method should return the sum of the first n positive integers (1..n) but returns wrong results:\n\nint sum = 0;\nfor (int i = 1; i < n; i++) {\n    sum += i;\n}\nreturn sum;\n\nIdentify the bug, explain why it is wrong, and give the corrected loop.",
                    null, null,
                    "off-by-one|off by one|exclude|miss|not include|never include|stops before|skips|lost|leaves out;n - 1|n-1|not included|isn't included|is not included|doesn't include|does not include;<= n|<=n|< n + 1|<n+1|n + 1",
                    "Debugging", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "Design the REST endpoint for 'a student applies to a job posting'. Specify the HTTP method, URL, request body, success status code, and at least two error cases with their status codes.",
                    null, null,
                    "post;/jobs|/applications|/job-postings|/apply;201;409|conflict|duplicate|already applied;400|404|401|403|bad request|not found|unauthorized|forbidden;request body|json|studentid|student_id|coverletter|resume",
                    "REST API Design", 10, Difficulty.MEDIUM),
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "List the Spring annotations you would use to build a REST endpoint `POST /api/books` that validates the request body and saves a Book through a service and a JPA repository. Explain what each annotation does in one line.",
                    null, null,
                    "@restcontroller|@controller;@postmapping|@requestmapping;@requestbody|@valid;@service;@repository|jparepository;@entity",
                    "Spring Boot", 10, Difficulty.MEDIUM),
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "Write a functional React component `Counter` that displays a count starting at 0 and has a button that increments it when clicked. Use the useState hook.",
                    null, null,
                    "usestate;import;onclick;setcount|setcount(|export;return (|return(",
                    "React Fundamentals", 10, Difficulty.EASY),
            new QuestionSpec(AssessmentSection.PRACTICAL,
                    "Describe the Git commands you would run to create a branch `feature/login`, commit your work, push it and open a pull request. Also explain how you would bring the latest `main` into your branch.",
                    null, null,
                    "git checkout -b|git switch -c;git add;git commit -m|git commit;git push -u origin|git push origin|git push;pull request| pr |pr;pull origin main|merge main|rebase main|merge origin/main|rebase origin/main|git merge|git rebase",
                    "Git & GitHub Workflow", 10, Difficulty.EASY)
    );

    public List<QuestionSpec> questions(AssessmentType type) {
        // The FINAL assessment uses the same blueprint so improvement is directly comparable.
        return blueprint;
    }
}
