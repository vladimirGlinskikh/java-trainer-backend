package app.javatrainer.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CourseApiTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void courseListsSixModulesAndHidesAnswers() throws Exception {
        mvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value("oop"))
                .andExpect(jsonPath("$[1].id").value("streams"))
                .andExpect(jsonPath("$[1].title").value("Потоки данных"))
                .andExpect(jsonPath("$[1].exerciseCount").value(82))
                .andExpect(jsonPath("$[2].id").value("patterns"))
                .andExpect(jsonPath("$[2].title").value("Паттерны"))
                .andExpect(jsonPath("$[2].exerciseCount").value(40));

        mvc.perform(get("/api/courses/no-such")).andExpect(status().isNotFound());

        mvc.perform(get("/api/course"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("oop"))
                .andExpect(jsonPath("$.title").value("С нуля до ООП"))
                .andExpect(jsonPath("$.modules.length()").value(6))
                .andExpect(jsonPath("$.modules[0].lessons[0].exerciseIds.length()").value(3));

        mvc.perform(get("/api/courses/streams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules.length()").value(5))
                .andExpect(jsonPath("$.modules[0].lessons[0].id").value("stream-intro"));

        String lesson = mvc.perform(get("/api/lessons/oop-ctor"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value("oop"))
                .andExpect(jsonPath("$.nextLessonId").doesNotExist())
                .andExpect(jsonPath("$.exercises[2].type").value("CODE"))
                .andExpect(jsonPath("$.exercises[2].starter").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(lesson.contains("hiddenTest"));
        assertFalse(lesson.contains("jt.Check"));
        assertFalse(lesson.contains("correctId"));
        assertFalse(lesson.contains("width * height"));

        mvc.perform(get("/api/lessons/stream-intro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value("streams"))
                .andExpect(jsonPath("$.courseTitle").value("Потоки данных"))
                .andExpect(jsonPath("$.previousLessonId").doesNotExist())
                .andExpect(jsonPath("$.nextLessonId").value("stream-source"));

        mvc.perform(get("/api/courses").header("Accept-Language", "en-US,en;q=0.9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("From scratch to OOP"))
                .andExpect(jsonPath("$[1].title").value("Data streams"))
                .andExpect(jsonPath("$[1].follows").value("From scratch to OOP"))
                .andExpect(jsonPath("$[2].title").value("Patterns"))
                .andExpect(jsonPath("$[2].follows").value("From scratch to OOP"));

        mvc.perform(get("/api/lessons/types-var").header("Accept-Language", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseTitle").value("From scratch to OOP"))
                .andExpect(jsonPath("$.title").value(org.hamcrest.Matchers.not("Первая переменная")))
                .andExpect(jsonPath("$.exercises[0].prompt").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Какая строка"))))
                .andExpect(jsonPath("$.exercises[1].code").value(org.hamcrest.Matchers.containsString("int b = a")));
    }

    @Test
    void choicePredictAndFillUpdateProgress() throws Exception {
        String learner = UUID.randomUUID().toString();

        mvc.perform(post("/api/submissions")
                        .header("X-Learner-Id", learner)
                        .contentType("application/json")
                        .content("""
                                {"exerciseId":"types-var-1","answer":{"choiceId":"a"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.explanation").isNotEmpty());

        mvc.perform(post("/api/submissions")
                        .header("X-Learner-Id", learner)
                        .contentType("application/json")
                        .content("""
                                {"exerciseId":"types-var-1","answer":{"choiceId":"b"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.message").value("Верно."))
                .andExpect(jsonPath("$.solved").value(true));

        mvc.perform(post("/api/submissions")
                        .header("X-Learner-Id", learner)
                        .header("Accept-Language", "en")
                        .contentType("application/json")
                        .content("""
                                {"exerciseId":"types-var-1","answer":{"choiceId":"a"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.message").value("That is not the right option."));

        mvc.perform(post("/api/submissions")
                        .header("X-Learner-Id", learner)
                        .contentType("application/json")
                        .content("""
                                {"exerciseId":"types-four-3","answer":{"text":"Ответ: 12"}}
                                """))
                .andExpect(jsonPath("$.correct").value(true));

        mvc.perform(post("/api/submissions")
                        .header("X-Learner-Id", learner)
                        .contentType("application/json")
                        .content("""
                                {"exerciseId":"types-assign-2","answer":{"blanks":["count+1"]}}
                                """))
                .andExpect(jsonPath("$.correct").value(true));

        mvc.perform(get("/api/progress").header("X-Learner-Id", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(3));

        String before = mvc.perform(get("/api/lessons/types-var"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(before.contains("Сначала пишут тип"));

        mvc.perform(get("/api/lessons/types-var").header("X-Learner-Id", learner))
                .andExpect(jsonPath("$.exercises[0].solved").value(true))
                .andExpect(jsonPath("$.exercises[0].explanation").value(org.hamcrest.Matchers.containsString("Сначала пишут тип")));

        mvc.perform(post("/api/submissions")
                        .header("X-Learner-Id", learner)
                        .contentType("application/json")
                        .content("""
                                {"exerciseId":"stream-intro-1","answer":{"choiceId":"b"}}
                                """))
                .andExpect(jsonPath("$.correct").value(true));

        mvc.perform(delete("/api/courses/streams/progress").header("X-Learner-Id", learner))
                .andExpect(status().isOk());
        mvc.perform(get("/api/progress").header("X-Learner-Id", learner))
                .andExpect(jsonPath("$.entries.length()").value(3));

        mvc.perform(delete("/api/progress").header("X-Learner-Id", learner))
                .andExpect(status().isOk());
        mvc.perform(get("/api/progress").header("X-Learner-Id", learner))
                .andExpect(jsonPath("$.entries.length()").value(0));
    }
}
