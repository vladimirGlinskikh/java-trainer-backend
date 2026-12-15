package app.javatrainer.content;

import app.javatrainer.content.CourseContent.CatalogFile;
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
    private final List<CourseFile> courses;
    private final Map<String, CourseFile> byId;
    private final Map<String, LessonRef> lessons;
    private final Map<String, ExerciseFile> exercises;
    private final Map<String, List<String>> lessonOrder;

    public CourseCatalog() {
        List<CourseFile> loaded = readCourses();
        new CourseValidator().checkLibrary(loaded);
        this.courses = List.copyOf(loaded);
        this.byId = new LinkedHashMap<>();
        this.lessons = new LinkedHashMap<>();
        this.exercises = new LinkedHashMap<>();
        this.lessonOrder = new LinkedHashMap<>();
        for (CourseFile course : courses) {
            byId.put(course.id(), course);
            List<String> order = new ArrayList<>();
            for (ModuleFile module : course.modules()) {
                for (LessonFile lesson : module.lessons()) {
                    order.add(lesson.id());
                    lessons.put(lesson.id(), new LessonRef(course, module, lesson));
                    for (ExerciseFile exercise : lesson.exercises()) {
                        exercises.put(exercise.id(), exercise);
                    }
                }
            }
            lessonOrder.put(course.id(), List.copyOf(order));
        }
    }

    public List<CourseFile> courses() {
        return courses;
    }

    public CourseFile course(String id) {
        CourseFile course = byId.get(id);
        if (course == null) {
            throw new NoSuchElementException("Курс не найден.");
        }
        return course;
    }

    public CourseFile firstCourse() {
        return courses.get(0);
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

    public List<String> exerciseIds(String courseId) {
        List<String> ids = new ArrayList<>();
        for (ModuleFile module : course(courseId).modules()) {
            for (LessonFile lesson : module.lessons()) {
                for (ExerciseFile exercise : lesson.exercises()) {
                    ids.add(exercise.id());
                }
            }
        }
        return List.copyOf(ids);
    }

    public String previousLesson(String id) {
        return neighbor(id, -1);
    }

    public String nextLesson(String id) {
        return neighbor(id, 1);
    }

    public int exerciseCount(String courseId) {
        return exerciseIds(courseId).size();
    }

    public long codeExerciseCount(String courseId) {
        return exerciseIds(courseId).stream()
                .map(exercises::get)
                .filter(exercise -> "CODE".equals(exercise.type()))
                .count();
    }

    private String neighbor(String id, int shift) {
        LessonRef lesson = lesson(id);
        List<String> order = lessonOrder.get(lesson.course().id());
        int index = order.indexOf(id);
        int next = index + shift;
        if (index < 0 || next < 0 || next >= order.size()) {
            return null;
        }
        return order.get(next);
    }

    private static List<CourseFile> readCourses() {
        YAMLMapper mapper = new YAMLMapper();
        CatalogFile catalog = read(mapper, "/content/catalog.yaml", CatalogFile.class, "каталог курсов");
        if (catalog.courses() == null || catalog.courses().isEmpty()) {
            throw new IllegalStateException("В каталоге нет курсов");
        }
        List<CourseFile> loaded = new ArrayList<>();
        for (String name : catalog.courses()) {
            if (name == null || !name.matches("[a-z0-9-]+\\.yaml")) {
                throw new IllegalStateException("Плохое имя файла курса: " + name);
            }
            loaded.add(read(mapper, "/content/courses/" + name, CourseFile.class, name));
        }
        return loaded;
    }

    private static <T> T read(YAMLMapper mapper, String path, Class<T> type, String label) {
        try (InputStream input = CourseCatalog.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Не найден " + path);
            }
            return mapper.readValue(input, type);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Не удалось прочитать " + label + ": " + exception.getMessage(), exception);
        }
    }

    public record LessonRef(CourseFile course, ModuleFile module, LessonFile lesson) {
    }
}
