package app.javatrainer.web;

import app.javatrainer.check.AnswerChecker;
import app.javatrainer.check.AnswerChecker.CheckResult;
import app.javatrainer.content.CourseCatalog;
import app.javatrainer.content.CourseContent.ExerciseFile;
import app.javatrainer.i18n.Texts;
import app.javatrainer.progress.ProgressEntry;
import app.javatrainer.progress.ProgressService;
import app.javatrainer.runner.DockerCodeRunner;
import app.javatrainer.content.CourseContent.CourseFile;
import app.javatrainer.web.ApiModels.ChoiceResponse;
import app.javatrainer.web.ApiModels.CourseCard;
import app.javatrainer.web.ApiModels.CourseResponse;
import app.javatrainer.web.ApiModels.ExerciseResponse;
import app.javatrainer.web.ApiModels.LessonLink;
import app.javatrainer.web.ApiModels.LessonResponse;
import app.javatrainer.web.ApiModels.ModuleResponse;
import app.javatrainer.web.ApiModels.ProgressItem;
import app.javatrainer.web.ApiModels.ProgressResponse;
import app.javatrainer.web.ApiModels.SubmitRequest;
import app.javatrainer.web.ApiModels.SubmitResponse;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SubmissionService {
    private final CourseCatalog catalog;
    private final AnswerChecker checker;
    private final DockerCodeRunner runner;
    private final ProgressService progress;

    public SubmissionService(
            CourseCatalog catalog,
            AnswerChecker checker,
            DockerCodeRunner runner,
            ProgressService progress
    ) {
        this.catalog = catalog;
        this.checker = checker;
        this.runner = runner;
        this.progress = progress;
    }

    public List<CourseCard> courses(String language) {
        return catalog.courses(language).stream().map(this::toCard).toList();
    }

    public CourseResponse course(String courseId, String language) {
        return toCourse(catalog.course(courseId, language));
    }

    public CourseResponse course(String language) {
        return toCourse(catalog.firstCourse(language));
    }

    public LessonResponse lesson(String lessonId, String learnerId, String language) {
        var ref = catalog.lesson(lessonId, language);
        Set<String> solved = solvedIds(learnerId);
        List<ExerciseResponse> exercises = ref.lesson().exercises().stream()
                .map(exercise -> toView(exercise, solved.contains(exercise.id())))
                .toList();
        return new LessonResponse(
                ref.lesson().id(),
                ref.course().id(),
                ref.course().title(),
                ref.module().id(),
                ref.module().title(),
                ref.lesson().title(),
                ref.lesson().theory(),
                exercises,
                catalog.previousLesson(lessonId),
                catalog.nextLesson(lessonId));
    }

    public ProgressResponse progress(String learnerId) {
        List<ProgressItem> entries = progress.list(learnerId).stream()
                .map(entry -> new ProgressItem(entry.getExerciseId(), entry.isSolved(), entry.getAttempts()))
                .toList();
        return new ProgressResponse(entries);
    }

    public void reset(String learnerId) {
        progress.reset(learnerId);
    }

    public void resetCourse(String learnerId, String courseId) {
        progress.reset(learnerId, catalog.exerciseIds(courseId));
    }

    public SubmitResponse submit(String learnerId, SubmitRequest request, String language) {
        if (request == null || request.exerciseId() == null || request.exerciseId().isBlank()) {
            throw new IllegalArgumentException(Texts.get(language, "submit.exerciseId"));
        }
        if (request.answer() == null || request.answer().isNull()) {
            throw new IllegalArgumentException(Texts.get(language, "submit.answer"));
        }
        ExerciseFile exercise = catalog.exercise(request.exerciseId(), language);
        CheckResult result = switch (exercise.type()) {
            case "CHOICE" -> checker.checkChoice(exercise, request.answer(), language);
            case "PREDICT" -> checker.checkPredict(exercise, request.answer(), language);
            case "FILL" -> checker.checkFill(exercise, request.answer(), language);
            case "CODE" -> runCode(exercise, request.answer(), language);
            default -> throw new IllegalArgumentException(Texts.get(language, "submit.type"));
        };
        ProgressEntry entry = progress.record(learnerId, exercise.id(), result.correct());
        return new SubmitResponse(
                result.correct(),
                result.message(),
                exercise.explanation(),
                entry.getAttempts(),
                entry.isSolved());
    }

    private CheckResult runCode(ExerciseFile exercise, JsonNode answer, String language) {
        JsonNode code = answer.path("code");
        if (!code.isString()) {
            throw new IllegalArgumentException(Texts.get(language, "submit.code"));
        }
        var outcome = runner.run(exercise.fileName(), code.asString(), exercise.hiddenTest(), language);
        return new CheckResult(outcome.correct(), outcome.message());
    }

    private CourseCard toCard(CourseFile course) {
        int lessons = course.modules().stream().mapToInt(module -> module.lessons().size()).sum();
        return new CourseCard(
                course.id(),
                course.title(),
                course.summary(),
                course.level(),
                course.accent(),
                course.follows(),
                course.startLabel(),
                course.modules().size(),
                lessons,
                catalog.exerciseCount(course.id()),
                catalog.exerciseIds(course.id()));
    }

    private CourseResponse toCourse(CourseFile course) {
        List<ModuleResponse> modules = course.modules().stream()
                .map(module -> new ModuleResponse(
                        module.id(),
                        module.title(),
                        module.summary(),
                        module.lessons().stream()
                                .map(lesson -> new LessonLink(
                                        lesson.id(),
                                        lesson.title(),
                                        lesson.exercises().stream().map(ExerciseFile::id).toList()))
                                .toList()))
                .toList();
        return new CourseResponse(
                course.id(),
                course.title(),
                course.summary(),
                course.level(),
                course.accent(),
                course.follows(),
                course.startLabel(),
                modules);
    }

    private ExerciseResponse toView(ExerciseFile exercise, boolean solved) {
        List<ChoiceResponse> choices = exercise.choices() == null ? null : exercise.choices().stream()
                .map(choice -> new ChoiceResponse(choice.id(), choice.text()))
                .toList();
        return new ExerciseResponse(
                exercise.id(),
                exercise.type(),
                exercise.prompt(),
                exercise.code(),
                exercise.template() == null ? null : exercise.template().strip(),
                choices,
                exercise.fileName(),
                exercise.starter(),
                solved,
                solved ? exercise.explanation() : null);
    }

    private Set<String> solvedIds(String learnerId) {
        if (learnerId == null) {
            return Set.of();
        }
        Set<String> solved = new HashSet<>();
        for (ProgressEntry entry : progress.list(learnerId)) {
            if (entry.isSolved()) {
                solved.add(entry.getExerciseId());
            }
        }
        return solved;
    }
}
