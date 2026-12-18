package app.javatrainer.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.JsonNode;

import java.util.List;

public final class ApiModels {
    private ApiModels() {
    }

    public record SubmitRequest(String exerciseId, JsonNode answer) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SubmitResponse(
            boolean correct,
            String message,
            String explanation,
            int attempts,
            boolean solved
    ) {
    }

    public record ProgressResponse(List<ProgressItem> entries) {
    }

    public record ProgressItem(String exerciseId, boolean solved, int attempts) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CourseCard(
            String id,
            String title,
            String summary,
            String level,
            String accent,
            String follows,
            String startLabel,
            int moduleCount,
            int lessonCount,
            int exerciseCount,
            List<String> exerciseIds
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CourseResponse(
            String id,
            String title,
            String summary,
            String level,
            String accent,
            String follows,
            String startLabel,
            List<GroupResponse> groups,
            List<ModuleResponse> modules
    ) {
    }

    public record GroupResponse(String id, String title, String summary, List<PatternResponse> patterns) {
    }

    public record PatternResponse(String id, String title, String summary, List<ModuleResponse> modules) {
    }

    public record ModuleResponse(String id, String title, String summary, List<LessonLink> lessons) {
    }

    public record LessonLink(String id, String title, List<String> exerciseIds) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LessonResponse(
            String id,
            String courseId,
            String courseTitle,
            String moduleId,
            String moduleTitle,
            String groupId,
            String groupTitle,
            String patternId,
            String patternTitle,
            String title,
            String theory,
            List<ExerciseResponse> exercises,
            String previousLessonId,
            String nextLessonId
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ExerciseResponse(
            String id,
            String type,
            String prompt,
            String code,
            String template,
            List<ChoiceResponse> choices,
            String fileName,
            String starter,
            boolean solved,
            String explanation
    ) {
    }

    public record ChoiceResponse(String id, String text) {
    }

    public record ErrorResponse(String message) {
    }
}
