package app.javatrainer.content;

import java.util.ArrayList;
import java.util.List;

public final class CourseContent {
    private CourseContent() {
    }

    public static List<ModuleFile> modulesOf(CourseFile course) {
        if (course.groups() != null) {
            List<ModuleFile> modules = new ArrayList<>();
            for (GroupFile group : course.groups()) {
                if (group.patterns() == null) {
                    continue;
                }
                for (PatternFile pattern : group.patterns()) {
                    if (pattern.modules() != null) {
                        modules.addAll(pattern.modules());
                    }
                }
            }
            return List.copyOf(modules);
        }
        if (course.modules() == null) {
            return List.of();
        }
        return course.modules();
    }

    public record CourseFile(
            String id,
            String title,
            String summary,
            String level,
            String accent,
            String follows,
            String startLabel,
            List<GroupFile> groups,
            List<ModuleFile> modules
    ) {
    }

    public record GroupFile(String id, String title, String summary, List<PatternFile> patterns) {
    }

    public record PatternFile(String id, String title, String summary, List<ModuleFile> modules) {
    }

    public record CatalogFile(List<String> courses) {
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
