package app.javatrainer.content;

import app.javatrainer.content.CourseContent.ChoiceFile;
import app.javatrainer.content.CourseContent.CourseFile;
import app.javatrainer.content.CourseContent.ExerciseFile;
import app.javatrainer.content.CourseContent.LessonFile;
import app.javatrainer.content.CourseContent.ModuleFile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class CourseValidator {
    private static final Set<String> TYPES = Set.of("CHOICE", "PREDICT", "FILL", "CODE");
    private static final Set<String> ACCENTS = Set.of("blue", "teal", "amber", "violet");

    void checkLibrary(List<CourseFile> courses) {
        if (courses == null || courses.isEmpty()) {
            throw new IllegalStateException("В каталоге нет курсов");
        }
        Set<String> courseIds = new HashSet<>();
        Set<String> lessonIds = new HashSet<>();
        Set<String> exerciseIds = new HashSet<>();
        for (CourseFile course : courses) {
            check(course);
            if (!courseIds.add(course.id())) {
                throw new IllegalStateException("Повторяется курс " + course.id());
            }
            for (ModuleFile module : course.modules()) {
                for (LessonFile lesson : module.lessons()) {
                    if (!lessonIds.add(lesson.id())) {
                        throw new IllegalStateException("Повторяется урок " + lesson.id());
                    }
                    for (ExerciseFile exercise : lesson.exercises()) {
                        if (!exerciseIds.add(exercise.id())) {
                            throw new IllegalStateException("Повторяется задание " + exercise.id());
                        }
                    }
                }
            }
        }
    }

    void check(CourseFile course) {
        if (course == null) {
            throw new IllegalStateException("Пустой файл курса");
        }
        requireId(course.id(), "курса");
        requireText(course.title(), "title курса " + course.id());
        requireText(course.summary(), "summary курса " + course.id());
        requireText(course.level(), "level курса " + course.id());
        if (course.accent() == null || !ACCENTS.contains(course.accent())) {
            throw new IllegalStateException("Неизвестный accent у курса " + course.id());
        }
        if (course.follows() != null && course.follows().isBlank()) {
            throw new IllegalStateException("Пустое поле follows курса " + course.id());
        }
        if (course.startLabel() != null && course.startLabel().isBlank()) {
            throw new IllegalStateException("Пустое поле startLabel курса " + course.id());
        }
        if (course.modules() == null || course.modules().isEmpty()) {
            throw new IllegalStateException("В курсе нет модулей");
        }
        Set<String> moduleIds = new HashSet<>();
        Set<String> lessonIds = new HashSet<>();
        Set<String> exerciseIds = new HashSet<>();
        for (ModuleFile module : course.modules()) {
            requireId(module.id(), "модуля");
            if (!moduleIds.add(module.id())) {
                throw new IllegalStateException("Повторяется модуль " + module.id());
            }
            requireText(module.title(), "title модуля " + module.id());
            requireText(module.summary(), "summary модуля " + module.id());
            if (module.lessons() == null || module.lessons().isEmpty()) {
                throw new IllegalStateException("В модуле " + module.id() + " нет уроков");
            }
            for (LessonFile lesson : module.lessons()) {
                requireId(lesson.id(), "урока");
                if (!lessonIds.add(lesson.id())) {
                    throw new IllegalStateException("Повторяется урок " + lesson.id());
                }
                requireText(lesson.title(), "title урока " + lesson.id());
                requireText(lesson.theory(), "theory урока " + lesson.id());
                if (lesson.exercises() == null || lesson.exercises().isEmpty()) {
                    throw new IllegalStateException("В уроке " + lesson.id() + " нет заданий");
                }
                for (ExerciseFile exercise : lesson.exercises()) {
                    checkExercise(exercise, exerciseIds);
                }
            }
        }
    }

    private void checkExercise(ExerciseFile exercise, Set<String> ids) {
        requireId(exercise.id(), "задания");
        if (!ids.add(exercise.id())) {
            throw new IllegalStateException("Повторяется задание " + exercise.id());
        }
        if (exercise.type() == null || !TYPES.contains(exercise.type())) {
            throw new IllegalStateException("Неизвестный тип у " + exercise.id());
        }
        requireText(exercise.prompt(), "prompt у " + exercise.id());
        requireText(exercise.explanation(), "explanation у " + exercise.id());
        switch (exercise.type()) {
            case "CHOICE" -> checkChoice(exercise);
            case "PREDICT" -> checkPredict(exercise);
            case "FILL" -> checkFill(exercise);
            case "CODE" -> checkCode(exercise);
            default -> throw new IllegalStateException(exercise.id());
        }
    }

    private void checkChoice(ExerciseFile exercise) {
        List<ChoiceFile> choices = exercise.choices();
        if (choices == null || choices.size() < 2) {
            throw new IllegalStateException("У " + exercise.id() + " меньше двух вариантов");
        }
        Set<String> choiceIds = new HashSet<>();
        for (ChoiceFile choice : choices) {
            requireId(choice.id(), "варианта в " + exercise.id());
            requireText(choice.text(), "текста варианта в " + exercise.id());
            if (!choiceIds.add(choice.id())) {
                throw new IllegalStateException("Повторяется вариант в " + exercise.id());
            }
        }
        if (exercise.correctId() == null || !choiceIds.contains(exercise.correctId())) {
            throw new IllegalStateException("correctId не найден в " + exercise.id());
        }
    }

    private void checkPredict(ExerciseFile exercise) {
        requireText(exercise.code(), "code у " + exercise.id());
        if (exercise.answers() == null || exercise.answers().isEmpty()) {
            throw new IllegalStateException("Нет answers у " + exercise.id());
        }
    }

    private void checkFill(ExerciseFile exercise) {
        requireText(exercise.template(), "template у " + exercise.id());
        int gaps = countGaps(exercise.template());
        if (exercise.blanks() == null || exercise.blanks().size() != gaps) {
            throw new IllegalStateException("Число пропусков не сходится в " + exercise.id());
        }
        for (List<String> accepted : exercise.blanks()) {
            if (accepted == null || accepted.isEmpty()) {
                throw new IllegalStateException("Пустой список ответов в " + exercise.id());
            }
        }
    }

    private void checkCode(ExerciseFile exercise) {
        if (exercise.fileName() == null || !exercise.fileName().matches("[A-Za-z_][A-Za-z0-9_]*\\.java")) {
            throw new IllegalStateException("Плохое fileName у " + exercise.id());
        }
        requireText(exercise.starter(), "starter у " + exercise.id());
        requireText(exercise.hiddenTest(), "hiddenTest у " + exercise.id());
        String className = exercise.fileName().substring(0, exercise.fileName().length() - ".java".length());
        if (!exercise.starter().contains("class " + className)) {
            throw new IllegalStateException("В заготовке " + exercise.id() + " нет класса " + className);
        }
        if (!exercise.hiddenTest().contains("jt.Check.ok()")) {
            throw new IllegalStateException("hiddenTest " + exercise.id() + " не вызывает jt.Check.ok()");
        }
    }

    static int countGaps(String template) {
        int count = 0;
        int from = 0;
        while (true) {
            int found = template.indexOf("___", from);
            if (found < 0) {
                return count;
            }
            count++;
            from = found + 3;
        }
    }

    private static void requireId(String id, String what) {
        if (id == null || !id.matches("[a-z0-9]+(-[a-z0-9]+)*")) {
            throw new IllegalStateException("Плохой id " + what + ": " + id);
        }
    }

    private static void requireText(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Пустое поле " + what);
        }
    }
}
