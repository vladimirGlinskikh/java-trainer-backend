package app.javatrainer.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CourseCatalogTest {
    @Test
    void courseHasTheFullOutline() {
        CourseCatalog catalog = new CourseCatalog();
        int lessons = catalog.modules().stream().mapToInt(module -> module.lessons().size()).sum();
        assertEquals(6, catalog.modules().size());
        assertEquals(14, lessons);
        assertEquals(42, catalog.exerciseCount());
        assertEquals(11, catalog.codeExerciseCount());
    }
}
