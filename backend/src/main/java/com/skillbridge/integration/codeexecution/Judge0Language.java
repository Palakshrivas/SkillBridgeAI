package com.skillbridge.integration.codeexecution;

import java.util.Optional;

/** Language keys accepted by the Coding Lab mapped to Judge0 language IDs. */
public enum Judge0Language {
    JAVA("java", 62, "Java (OpenJDK 13)"),
    PYTHON("python", 71, "Python (3.8.1)"),
    CPP("cpp", 54, "C++ (GCC 9.2.0)"),
    JAVASCRIPT("javascript", 63, "JavaScript (Node.js 12.14.0)");

    private final String key;
    private final int judge0Id;
    private final String label;

    Judge0Language(String key, int judge0Id, String label) {
        this.key = key;
        this.judge0Id = judge0Id;
        this.label = label;
    }

    public String key() {
        return key;
    }

    public int judge0Id() {
        return judge0Id;
    }

    public String label() {
        return label;
    }

    public static Optional<Judge0Language> fromKey(String key) {
        if (key == null) {
            return Optional.empty();
        }
        String normalized = key.trim().toLowerCase();
        if (normalized.equals("c++") || normalized.equals("cplusplus")) {
            normalized = "cpp";
        }
        if (normalized.equals("js")) {
            normalized = "javascript";
        }
        if (normalized.equals("py")) {
            normalized = "python";
        }
        for (Judge0Language value : values()) {
            if (value.key.equals(normalized)) {
                return Optional.of(value);
            }
        }
        return Optional.empty();
    }
}
