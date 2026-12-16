package app.javatrainer.i18n;

import java.util.Locale;

public final class Locales {
    public static final String RU = "ru";
    public static final String EN = "en";

    private Locales() {
    }

    public static String normalize(String language) {
        return EN.equals(language) ? EN : RU;
    }

    public static String fromHeader(String header) {
        if (header == null || header.isBlank()) {
            return RU;
        }
        for (String part : header.split(",")) {
            String tag = part.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
            int dash = tag.indexOf('-');
            String lang = dash < 0 ? tag : tag.substring(0, dash);
            if (EN.equals(lang) || RU.equals(lang)) {
                return lang;
            }
        }
        return RU;
    }
}
