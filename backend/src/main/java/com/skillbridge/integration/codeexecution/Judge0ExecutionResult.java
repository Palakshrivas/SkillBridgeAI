package com.skillbridge.integration.codeexecution;

/** Normalised Judge0 result. statusId follows Judge0 semantics (3 = Accepted, 4 = Wrong Answer, 5 = TLE, 6 = Compilation Error, 7-12 = Runtime Error). */
public record Judge0ExecutionResult(
        int statusId,
        String statusDescription,
        String stdout,
        String stderr,
        String compileOutput,
        Double timeSeconds,
        Long memoryKb) {

    public boolean compiled() {
        return statusId != 6;
    }

    public boolean accepted() {
        return statusId == 3;
    }

    public Long timeMs() {
        return timeSeconds == null ? null : Math.round(timeSeconds * 1000d);
    }
}
