package com.skillbridge.entity.enums;

public enum SubmissionStatus {
    QUEUED,
    PROCESSING,
    ACCEPTED,
    WRONG_ANSWER,
    COMPILATION_ERROR,
    RUNTIME_ERROR,
    TIME_LIMIT_EXCEEDED,
    /** Judge0 is not configured; code was NOT executed. Static analysis only. */
    DEMO_NOT_EXECUTED
}
