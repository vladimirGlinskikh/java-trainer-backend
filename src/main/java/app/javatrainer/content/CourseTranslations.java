package app.javatrainer.content;

import app.javatrainer.content.CourseContent.ChoiceFile;
import app.javatrainer.content.CourseContent.CourseFile;
import app.javatrainer.content.CourseContent.ExerciseFile;
import app.javatrainer.content.CourseContent.LessonFile;
import app.javatrainer.content.CourseContent.GroupFile;
import app.javatrainer.content.CourseContent.ModuleFile;
import app.javatrainer.content.CourseContent.PatternFile;

import java.util.List;
import java.util.Objects;

final class CourseTranslations {
    private CourseTranslations() {
    }

    static void checkPair(List<CourseFile> russian, List<CourseFile> english) {
        if (russian.size() != english.size()) {
            throw new IllegalStateException("Число курсов в переводах не сходится");
        }
        for (int i = 0; i < russian.size(); i++) {
            checkCourse(russian.get(i), english.get(i));
        }
    }

    private static void checkCourse(CourseFile russian, CourseFile english) {
        same(russian.id(), english.id(), "курс");
        same(russian.accent(), english.accent(), russian.id() + " accent");
        List<GroupFile> russianGroups = russian.groups();
        List<GroupFile> englishGroups = english.groups();
        if (russianGroups == null && englishGroups == null) {
            checkModules(russian.id(), russian.modules(), english.modules());
            return;
        }
        if (russianGroups == null || englishGroups == null || russianGroups.size() != englishGroups.size()) {
            throw new IllegalStateException("Число групп не сходится в " + russian.id());
        }
        for (int i = 0; i < russianGroups.size(); i++) {
            GroupFile left = russianGroups.get(i);
            GroupFile right = englishGroups.get(i);
            same(left.id(), right.id(), "группа");
            checkPatterns(left.id(), left.patterns(), right.patterns());
        }
    }

    private static void checkPatterns(String owner, List<PatternFile> russian, List<PatternFile> english) {
        List<PatternFile> left = russian == null ? List.of() : russian;
        List<PatternFile> right = english == null ? List.of() : english;
        if (left.size() != right.size()) {
            throw new IllegalStateException("Число паттернов не сходится в " + owner);
        }
        for (int i = 0; i < left.size(); i++) {
            same(left.get(i).id(), right.get(i).id(), "паттерн");
            checkModules(left.get(i).id(), left.get(i).modules(), right.get(i).modules());
        }
    }

    private static void checkModules(String owner, List<ModuleFile> russian, List<ModuleFile> english) {
        if (russian == null || english == null || russian.size() != english.size()) {
            throw new IllegalStateException("Число модулей не сходится в " + owner);
        }
        for (int i = 0; i < russian.size(); i++) {
            checkModule(russian.get(i), english.get(i));
        }
    }

    private static void checkModule(ModuleFile russian, ModuleFile english) {
        same(russian.id(), english.id(), "модуль");
        if (russian.lessons().size() != english.lessons().size()) {
            throw new IllegalStateException("Число уроков не сходится в " + russian.id());
        }
        for (int i = 0; i < russian.lessons().size(); i++) {
            checkLesson(russian.lessons().get(i), english.lessons().get(i));
        }
    }

    private static void checkLesson(LessonFile russian, LessonFile english) {
        same(russian.id(), english.id(), "урок");
        if (russian.exercises().size() != english.exercises().size()) {
            throw new IllegalStateException("Число заданий не сходится в " + russian.id());
        }
        for (int i = 0; i < russian.exercises().size(); i++) {
            checkExercise(russian.exercises().get(i), english.exercises().get(i));
        }
    }

    private static void checkExercise(ExerciseFile russian, ExerciseFile english) {
        String id = russian.id();
        same(russian.id(), english.id(), "задание");
        same(russian.type(), english.type(), id + " type");
        same(russian.code(), english.code(), id + " code");
        same(russian.answers(), english.answers(), id + " answers");
        same(russian.template(), english.template(), id + " template");
        same(russian.blanks(), english.blanks(), id + " blanks");
        same(russian.correctId(), english.correctId(), id + " correctId");
        same(russian.fileName(), english.fileName(), id + " fileName");
        same(russian.starter(), english.starter(), id + " starter");
        same(russian.hiddenTest(), english.hiddenTest(), id + " hiddenTest");
        List<ChoiceFile> left = russian.choices();
        List<ChoiceFile> right = english.choices();
        if (left == null && right == null) {
            return;
        }
        if (left == null || right == null || left.size() != right.size()) {
            throw new IllegalStateException("Варианты не сходятся в " + id);
        }
        for (int i = 0; i < left.size(); i++) {
            same(left.get(i).id(), right.get(i).id(), id + " choice");
        }
    }

    private static void same(Object left, Object right, String what) {
        if (!Objects.equals(left, right)) {
            throw new IllegalStateException("Перевод расходится с русским текстом: " + what);
        }
    }
}
