package app.javatrainer.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CourseCatalogTest {
    @Test
    void coursesKeepSeparateOutlines() {
        CourseCatalog catalog = new CourseCatalog();
        assertEquals(3, catalog.courses().size());

        var oop = catalog.course("oop");
        int oopLessons = oop.modules().stream().mapToInt(module -> module.lessons().size()).sum();
        assertEquals(6, oop.modules().size());
        assertEquals(14, oopLessons);
        assertEquals(42, catalog.exerciseCount("oop"));
        assertEquals(11, catalog.codeExerciseCount("oop"));

        var streams = catalog.course("streams");
        int streamLessons = streams.modules().stream().mapToInt(module -> module.lessons().size()).sum();
        assertEquals(5, streams.modules().size());
        assertEquals(22, streamLessons);
        assertEquals(82, catalog.exerciseCount("streams"));
        assertEquals(20, catalog.codeExerciseCount("streams"));

        assertEquals("stream-source", catalog.nextLesson("stream-intro"));
        assertNull(catalog.nextLesson("oop-ctor"));
        assertNull(catalog.previousLesson("stream-intro"));

        var patterns = catalog.course("patterns");
        int patternLessons = CourseContent.modulesOf(patterns).stream().mapToInt(module -> module.lessons().size()).sum();
        assertEquals(3, patterns.groups().size());
        assertEquals("creational", patterns.groups().get(0).id());
        assertEquals("structural", patterns.groups().get(1).id());
        assertEquals("behavioral", patterns.groups().get(2).id());
        assertEquals("factory", patterns.groups().get(0).patterns().get(0).id());
        assertEquals(4, patterns.groups().get(0).patterns().get(0).modules().size());
        assertEquals(0, patterns.groups().get(1).patterns().size());
        assertEquals("strategy", patterns.groups().get(2).patterns().get(0).id());
        assertEquals(4, patterns.groups().get(2).patterns().get(0).modules().size());
        assertEquals(8, CourseContent.modulesOf(patterns).size());
        assertEquals(19, patternLessons);
        assertEquals(76, catalog.exerciseCount("patterns"));
        assertEquals(12, catalog.codeExerciseCount("patterns"));
        assertEquals("strategy-open", catalog.nextLesson("strategy-shipping"));
        assertEquals("strategy-shipping", catalog.nextLesson("factory-when"));
        assertNull(catalog.nextLesson("strategy-limits"));
        assertNull(catalog.previousLesson("factory-scattered"));

        var englishPatterns = catalog.course("patterns", "en");
        assertEquals("From scratch to OOP", catalog.course("oop", "en").title());
        assertEquals("Data streams", catalog.course("streams", "en").title());
        assertEquals("GoF Patterns", englishPatterns.title());
        assertEquals("Creational", englishPatterns.groups().get(0).title());
        assertEquals("Structural", englishPatterns.groups().get(1).title());
        assertEquals("Behavioral", englishPatterns.groups().get(2).title());
        assertEquals("Factory", englishPatterns.groups().get(0).patterns().get(0).title());
        assertEquals("Strategy", englishPatterns.groups().get(2).patterns().get(0).title());
        assertEquals("Beginner", catalog.course("oop", "en").level());
        assertEquals("After OOP", catalog.course("streams", "en").level());
        assertEquals("After OOP", catalog.course("patterns", "en").level());
        assertEquals(catalog.course("oop").modules().size(), catalog.course("oop", "en").modules().size());
        assertEquals(patterns.groups().size(), englishPatterns.groups().size());
    }
}
