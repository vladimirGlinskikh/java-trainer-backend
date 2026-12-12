package app.javatrainer.content;

import java.util.List;

public final class CourseContent {
    private CourseContent() {
    }

    public record CourseFile(List<ModuleFile> modules) {
    }

    public record ModuleFile(String id, String title, String summary, List<LessonFile> lessons) {
    }

    public record LessonFile(String id, String title, String theory, List<ExerciseFile> exercises) {
    }

    public record ChoiceFile(String id, String text) {
    }

    public record ExerciseFile(
            String id,
            String type,
            String prompt,
            String explanation,
            String code,
            List<String> answers,
            List<ChoiceFile> choices,
            String correctId,
            String template,
            List<List<String>> blanks,
            String fileName,
            String starter,
            String hiddenTest
    ) {
    }
}
