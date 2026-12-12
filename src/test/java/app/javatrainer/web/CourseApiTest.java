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
        mvc.perform(get("/api/course"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("С нуля до ООП"))
                .andExpect(jsonPath("$.modules.length()").value(6))
                .andExpect(jsonPath("$.modules[0].lessons[0].exerciseIds.length()").value(3));

        String lesson = mvc.perform(get("/api/lessons/oop-ctor"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[2].type").value("CODE"))
                .andExpect(jsonPath("$.exercises[2].starter").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(lesson.contains("hiddenTest"));
        assertFalse(lesson.contains("jt.Check"));
        assertFalse(lesson.contains("correctId"));
        assertFalse(lesson.contains("width * height"));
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
                .andExpect(jsonPath("$.solved").value(true));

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

        mvc.perform(delete("/api/progress").header("X-Learner-Id", learner))
                .andExpect(status().isOk());
        mvc.perform(get("/api/progress").header("X-Learner-Id", learner))
                .andExpect(jsonPath("$.entries.length()").value(0));
    }
}
