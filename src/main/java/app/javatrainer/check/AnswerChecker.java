package app.javatrainer.check;

import app.javatrainer.content.CourseContent.ExerciseFile;
import app.javatrainer.i18n.Locales;
import app.javatrainer.i18n.Texts;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.List;

@Component
public class AnswerChecker {
    public CheckResult checkChoice(ExerciseFile exercise, JsonNode answer) {
        return checkChoice(exercise, answer, Locales.RU);
    }

    public CheckResult checkChoice(ExerciseFile exercise, JsonNode answer, String language) {
        String choiceId = text(answer, "choiceId");
        if (choiceId.isBlank()) {
            throw new IllegalArgumentException(Texts.get(language, "choice.blank"));
        }
        boolean correct = choiceId.equals(exercise.correctId());
        return new CheckResult(correct, Texts.get(language, correct ? "correct" : "choice.wrong"));
    }

    public CheckResult checkPredict(ExerciseFile exercise, JsonNode answer) {
        return checkPredict(exercise, answer, Locales.RU);
    }

    public CheckResult checkPredict(ExerciseFile exercise, JsonNode answer, String language) {
        String given = text(answer, "text");
        if (given.isBlank()) {
            throw new IllegalArgumentException(Texts.get(language, "predict.blank"));
        }
        String normalized = normalizeOutput(given);
        boolean correct = exercise.answers().stream()
                .anyMatch(expected -> normalizeOutput(expected).equals(normalized));
        if (correct) {
            return new CheckResult(true, Texts.get(language, "correct"));
        }
        return new CheckResult(false, Texts.get(language, "predict.expected", exercise.answers().get(0).strip()));
    }

    public CheckResult checkFill(ExerciseFile exercise, JsonNode answer) {
        return checkFill(exercise, answer, Locales.RU);
    }

    public CheckResult checkFill(ExerciseFile exercise, JsonNode answer, String language) {
        JsonNode given = answer == null ? null : answer.path("blanks");
        if (given == null || !given.isArray()) {
            throw new IllegalArgumentException(Texts.get(language, "fill.blank"));
        }
        if (given.size() != exercise.blanks().size()) {
            throw new IllegalArgumentException(Texts.get(language, "fill.count"));
        }
        for (int i = 0; i < given.size(); i++) {
            String value = given.get(i).isString() ? given.get(i).asString() : "";
            if (!matchesBlank(value, exercise.blanks().get(i))) {
                return new CheckResult(false, Texts.get(
                        language,
                        "fill.mismatch",
                        i + 1,
                        exercise.blanks().get(i).get(0).strip()));
            }
        }
        return new CheckResult(true, Texts.get(language, "correct"));
    }

    static String normalizeOutput(String value) {
        String unified = value.replace("\r\n", "\n").replace('\r', '\n').strip();
        String[] lines = unified.split("\n", -1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                out.append('\n');
            }
            out.append(lines[i].stripTrailing());
        }
        return out.toString().strip();
    }

    private static boolean matchesBlank(String given, List<String> accepted) {
        String trimmed = given == null ? "" : given.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        String compact = trimmed.replaceAll("\\s+", "");
        for (String raw : accepted) {
            String candidate = raw.trim();
            if (trimmed.equals(candidate)) {
                return true;
            }
            boolean quoted = candidate.indexOf('"') >= 0 || candidate.indexOf('\'') >= 0;
            if (!quoted && compact.equals(candidate.replaceAll("\\s+", ""))) {
                return true;
            }
        }
        return false;
    }

    private static String text(JsonNode answer, String field) {
        if (answer == null) {
            return "";
        }
        JsonNode node = answer.path(field);
        if (node.isMissingNode() || node.isNull()) {
            return "";
        }
        try {
            return node.asString("").trim();
        } catch (RuntimeException exception) {
            return "";
        }
    }

    public record CheckResult(boolean correct, String message) {
    }
}
