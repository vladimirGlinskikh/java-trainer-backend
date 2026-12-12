package app.javatrainer.content;

import app.javatrainer.content.CourseContent.CourseFile;
import app.javatrainer.content.CourseContent.ExerciseFile;
import app.javatrainer.content.CourseContent.LessonFile;
import app.javatrainer.content.CourseContent.ModuleFile;
import org.springframework.stereotype.Component;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Component
public class CourseCatalog {
    public static final String TITLE = "С нуля до ООП";

    private final List<ModuleFile> modules;
    private final Map<String, LessonRef> lessons;
    private final Map<String, ExerciseFile> exercises;
    private final List<String> lessonOrder;

    public CourseCatalog() {
        CourseFile course = readCourse();
        new CourseValidator().check(course);
        this.modules = List.copyOf(course.modules());
        this.lessons = new LinkedHashMap<>();
        this.exercises = new LinkedHashMap<>();
        this.lessonOrder = new ArrayList<>();
        for (ModuleFile module : modules) {
            for (LessonFile lesson : module.lessons()) {
                lessonOrder.add(lesson.id());
                lessons.put(lesson.id(), new LessonRef(module, lesson));
                for (ExerciseFile exercise : lesson.exercises()) {
                    exercises.put(exercise.id(), exercise);
                }
            }
        }
    }

    public List<ModuleFile> modules() {
        return modules;
    }

    public LessonRef lesson(String id) {
        LessonRef lesson = lessons.get(id);
        if (lesson == null) {
            throw new NoSuchElementException("Урок не найден.");
        }
        return lesson;
    }

    public ExerciseFile exercise(String id) {
        ExerciseFile exercise = exercises.get(id);
        if (exercise == null) {
            throw new NoSuchElementException("Задание не найдено.");
        }
        return exercise;
    }

    public String previousLesson(String id) {
        int index = lessonOrder.indexOf(id);
        if (index <= 0) {
            return null;
        }
        return lessonOrder.get(index - 1);
    }

    public String nextLesson(String id) {
        int index = lessonOrder.indexOf(id);
        if (index < 0 || index + 1 >= lessonOrder.size()) {
            return null;
        }
        return lessonOrder.get(index + 1);
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public long codeExerciseCount() {
        return exercises.values().stream().filter(exercise -> "CODE".equals(exercise.type())).count();
    }

    private static CourseFile readCourse() {
        YAMLMapper mapper = new YAMLMapper();
        try (InputStream input = CourseCatalog.class.getResourceAsStream("/content/course.yaml")) {
            if (input == null) {
                throw new IllegalStateException("Не найден content/course.yaml");
            }
            return mapper.readValue(input, CourseFile.class);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Не удалось прочитать курс: " + exception.getMessage(), exception);
        }
    }

    public record LessonRef(ModuleFile module, LessonFile lesson) {
    }
}
