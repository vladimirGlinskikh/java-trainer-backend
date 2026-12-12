package app.javatrainer.check;

import app.javatrainer.content.CourseContent.ExerciseFile;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnswerCheckerTest {
    private final AnswerChecker checker = new AnswerChecker();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void predictIgnoresTrailingSpacesAndBlankLines() {
        ExerciseFile exercise = exercise("PREDICT", List.of("3\n2\n1"), null, null);
        var result = checker.checkPredict(exercise, json.readTree("{\"text\":\"  3  \\n2\\n1\\n\\n\"}"));
        assertTrue(result.correct());
    }

    @Test
    void predictRejectsADifferentLine() {
        ExerciseFile exercise = exercise("PREDICT", List.of("жарко"), null, null);
        var result = checker.checkPredict(exercise, json.readTree("{\"text\":\"нормально\"}"));
        assertFalse(result.correct());
    }

    @Test
    void fillIgnoresSpacesOutsideQuotes() {
        ExerciseFile exercise = exercise("FILL", null, "count = ___;", List.of(List.of("count + 1")));
        var result = checker.checkFill(exercise, json.readTree("{\"blanks\":[\"count+1\"]}"));
        assertTrue(result.correct());
    }

    @Test
    void fillKeepsSpacesInsideStrings() {
        ExerciseFile exercise = exercise("FILL", null, "String name = ___;", List.of(List.of("\"Java\"")));
        var wrong = checker.checkFill(exercise, json.readTree("{\"blanks\":[\"\\\"Ja va\\\"\"]}"));
        var right = checker.checkFill(exercise, json.readTree("{\"blanks\":[\"\\\"Java\\\"\"]}"));
        assertFalse(wrong.correct());
        assertTrue(right.correct());
    }

    private static ExerciseFile exercise(
            String type,
            List<String> answers,
            String template,
            List<List<String>> blanks
    ) {
        return new ExerciseFile(
                "sample",
                type,
                "prompt",
                "explanation",
                "code",
                answers,
                null,
                null,
                template,
                blanks,
                null,
                null,
                null);
    }
}
