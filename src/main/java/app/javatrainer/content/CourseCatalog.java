package app.javatrainer.content;

import app.javatrainer.content.CourseContent.CatalogFile;
import app.javatrainer.content.CourseContent.CourseFile;
import app.javatrainer.content.CourseContent.ExerciseFile;
import app.javatrainer.content.CourseContent.LessonFile;
import app.javatrainer.content.CourseContent.GroupFile;
import app.javatrainer.content.CourseContent.ModuleFile;
import app.javatrainer.content.CourseContent.PatternFile;
import app.javatrainer.i18n.Locales;
import app.javatrainer.i18n.Texts;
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
    private final Map<String, List<CourseFile>> coursesByLanguage;
    private final Map<String, Map<String, CourseFile>> byId;
    private final Map<String, Map<String, LessonRef>> lessons;
    private final Map<String, Map<String, ExerciseFile>> exercises;
    private final Map<String, List<String>> lessonOrder;

    public CourseCatalog() {
        List<CourseFile> russian = readCourses("/content/courses/");
        List<CourseFile> english = readCourses("/content/i18n/en/");
        CourseValidator validator = new CourseValidator();
        validator.checkLibrary(russian);
        validator.checkLibrary(english);
        CourseTranslations.checkPair(russian, english);
        this.coursesByLanguage = Map.of(Locales.RU, List.copyOf(russian), Locales.EN, List.copyOf(english));
        this.byId = new LinkedHashMap<>();
        this.lessons = new LinkedHashMap<>();
        this.exercises = new LinkedHashMap<>();
        this.lessonOrder = new LinkedHashMap<>();
        for (Map.Entry<String, List<CourseFile>> entry : coursesByLanguage.entrySet()) {
            Map<String, CourseFile> courses = new LinkedHashMap<>();
            Map<String, LessonRef> lessonIndex = new LinkedHashMap<>();
            Map<String, ExerciseFile> exerciseIndex = new LinkedHashMap<>();
            for (CourseFile course : entry.getValue()) {
                courses.put(course.id(), course);
                List<String> order = new ArrayList<>();
                if (course.groups() != null) {
                    for (GroupFile group : course.groups()) {
                        if (group.patterns() == null) {
                            continue;
                        }
                        for (PatternFile pattern : group.patterns()) {
                            for (ModuleFile module : pattern.modules()) {
                                indexModule(course, group, pattern, module, order, lessonIndex, exerciseIndex);
                            }
                        }
                    }
                } else {
                    for (ModuleFile module : course.modules()) {
                        indexModule(course, null, null, module, order, lessonIndex, exerciseIndex);
                    }
                }
                if (Locales.RU.equals(entry.getKey())) {
                    lessonOrder.put(course.id(), List.copyOf(order));
                }
            }
            byId.put(entry.getKey(), courses);
            lessons.put(entry.getKey(), lessonIndex);
            exercises.put(entry.getKey(), exerciseIndex);
        }
    }

    public List<CourseFile> courses() {
        return courses(Locales.RU);
    }

    public List<CourseFile> courses(String language) {
        return coursesByLanguage.get(Locales.normalize(language));
    }

    public CourseFile course(String id) {
        return course(id, Locales.RU);
    }

    public CourseFile course(String id, String language) {
        CourseFile course = byId.get(Locales.normalize(language)).get(id);
        if (course == null) {
            throw new NoSuchElementException(Texts.get(language, "course.missing"));
        }
        return course;
    }

    public CourseFile firstCourse() {
        return firstCourse(Locales.RU);
    }

    public CourseFile firstCourse(String language) {
        return courses(language).get(0);
    }

    public LessonRef lesson(String id) {
        return lesson(id, Locales.RU);
    }

    public LessonRef lesson(String id, String language) {
        LessonRef lesson = lessons.get(Locales.normalize(language)).get(id);
        if (lesson == null) {
            throw new NoSuchElementException(Texts.get(language, "lesson.missing"));
        }
        return lesson;
    }

    public ExerciseFile exercise(String id) {
        return exercise(id, Locales.RU);
    }

    public ExerciseFile exercise(String id, String language) {
        ExerciseFile exercise = exercises.get(Locales.normalize(language)).get(id);
        if (exercise == null) {
            throw new NoSuchElementException(Texts.get(language, "exercise.missing"));
        }
        return exercise;
    }

    public List<String> exerciseIds(String courseId) {
        List<String> ids = new ArrayList<>();
        for (ModuleFile module : CourseContent.modulesOf(course(courseId))) {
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
                .map(exerciseId -> exercise(exerciseId))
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

    private static List<CourseFile> readCourses(String folder) {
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
            loaded.add(read(mapper, folder + name, CourseFile.class, folder + name));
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

    private static void indexModule(
            CourseFile course,
            GroupFile group,
            PatternFile pattern,
            ModuleFile module,
            List<String> order,
            Map<String, LessonRef> lessonIndex,
            Map<String, ExerciseFile> exerciseIndex
    ) {
        for (LessonFile lesson : module.lessons()) {
            order.add(lesson.id());
            lessonIndex.put(lesson.id(), new LessonRef(course, group, pattern, module, lesson));
            for (ExerciseFile exercise : lesson.exercises()) {
                exerciseIndex.put(exercise.id(), exercise);
            }
        }
    }

    public record LessonRef(
            CourseFile course,
            GroupFile group,
            PatternFile pattern,
            ModuleFile module,
            LessonFile lesson
    ) {
    }
}
