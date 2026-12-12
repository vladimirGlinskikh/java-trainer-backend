package app.javatrainer.web;

import java.util.UUID;

public final class LearnerIds {
    private LearnerIds() {
    }

    public static String require(String header) {
        if (header == null || header.isBlank()) {
            throw new IllegalArgumentException("Не передан идентификатор ученика.");
        }
        try {
            return UUID.fromString(header.trim()).toString();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Идентификатор ученика должен быть UUID.");
        }
    }

    public static String optional(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        return require(header);
    }
}
