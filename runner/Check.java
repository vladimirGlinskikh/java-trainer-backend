package jt;

import java.util.Objects;

/**
 * Скрытые тесты вызывают эти методы. Ученик класс не пишет и не видит.
 */
public final class Check {
    private static boolean finished;

    private Check() {
    }

    public static void eq(Object actual, Object expected, String label) {
        if (Objects.equals(actual, expected)) {
            return;
        }
        String name = label == null || label.isBlank() ? "проверка" : label;
        throw new AssertionError(name + ": ожидалось " + show(expected) + ", получено " + show(actual));
    }

    public static void ok() {
        finished = true;
    }

    static boolean isOk() {
        return finished;
    }

    private static String show(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String text) {
            return "\"" + text + "\"";
        }
        return String.valueOf(value);
    }
}
