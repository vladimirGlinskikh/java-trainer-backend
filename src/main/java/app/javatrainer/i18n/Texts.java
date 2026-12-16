package app.javatrainer.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public final class Texts {
    private static final Map<String, Map<String, String>> BUNDLES = Map.of(
            Locales.RU, load(Locales.RU),
            Locales.EN, load(Locales.EN));

    private Texts() {
    }

    public static String get(String language, String key, Object... args) {
        String code = Locales.normalize(language);
        String pattern = BUNDLES.get(code).get(key);
        if (pattern == null) {
            pattern = BUNDLES.get(Locales.RU).get(key);
        }
        if (pattern == null) {
            throw new IllegalStateException(key);
        }
        if (args == null || args.length == 0) {
            return pattern;
        }
        Locale locale = Locales.EN.equals(code) ? Locale.ENGLISH : Locale.forLanguageTag(Locales.RU);
        return new MessageFormat(pattern, locale).format(args);
    }

    private static Map<String, String> load(String language) {
        String path = "/i18n/messages_" + language + ".properties";
        try (InputStream input = Texts.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Не найден " + path);
            }
            Properties properties = new Properties();
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            Map<String, String> map = new HashMap<>();
            for (String name : properties.stringPropertyNames()) {
                map.put(name, properties.getProperty(name));
            }
            return Map.copyOf(map);
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать " + path, exception);
        }
    }
}
