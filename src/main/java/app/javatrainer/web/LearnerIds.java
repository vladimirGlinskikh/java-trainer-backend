package app.javatrainer.web;

import app.javatrainer.i18n.Locales;
import app.javatrainer.i18n.Texts;

import java.util.UUID;

public final class LearnerIds {
    private LearnerIds() {
    }

    public static String require(String header) {
        return require(header, Locales.RU);
    }

    public static String require(String header, String language) {
        if (header == null || header.isBlank()) {
            throw new IllegalArgumentException(Texts.get(language, "learner.missing"));
        }
        try {
            return UUID.fromString(header.trim()).toString();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(Texts.get(language, "learner.uuid"));
        }
    }

    public static String optional(String header) {
        return optional(header, Locales.RU);
    }

    public static String optional(String header, String language) {
        if (header == null || header.isBlank()) {
            return null;
        }
        return require(header, language);
    }
}
