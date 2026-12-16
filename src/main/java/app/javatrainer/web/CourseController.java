package app.javatrainer.web;

import app.javatrainer.i18n.Locales;
import app.javatrainer.web.ApiModels.CourseCard;
import app.javatrainer.web.ApiModels.CourseResponse;
import app.javatrainer.web.ApiModels.LessonResponse;
import app.javatrainer.web.ApiModels.ProgressResponse;
import app.javatrainer.web.ApiModels.SubmitRequest;
import app.javatrainer.web.ApiModels.SubmitResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CourseController {
    private final SubmissionService service;

    public CourseController(SubmissionService service) {
        this.service = service;
    }

    @GetMapping("/courses")
    public List<CourseCard> courses(@RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return service.courses(Locales.fromHeader(acceptLanguage));
    }

    @GetMapping("/courses/{id}")
    public CourseResponse courseById(
            @PathVariable String id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return service.course(id, Locales.fromHeader(acceptLanguage));
    }

    @DeleteMapping("/courses/{id}/progress")
    public void resetCourse(
            @PathVariable String id,
            @RequestHeader("X-Learner-Id") String learnerId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        String language = Locales.fromHeader(acceptLanguage);
        service.resetCourse(LearnerIds.require(learnerId, language), id);
    }

    @GetMapping("/course")
    public CourseResponse course(@RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return service.course(Locales.fromHeader(acceptLanguage));
    }

    @GetMapping("/lessons/{id}")
    public LessonResponse lesson(
            @PathVariable String id,
            @RequestHeader(value = "X-Learner-Id", required = false) String learnerId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        String language = Locales.fromHeader(acceptLanguage);
        return service.lesson(id, LearnerIds.optional(learnerId, language), language);
    }

    @GetMapping("/progress")
    public ProgressResponse progress(
            @RequestHeader("X-Learner-Id") String learnerId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        String language = Locales.fromHeader(acceptLanguage);
        return service.progress(LearnerIds.require(learnerId, language));
    }

    @DeleteMapping("/progress")
    public void reset(
            @RequestHeader("X-Learner-Id") String learnerId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        String language = Locales.fromHeader(acceptLanguage);
        service.reset(LearnerIds.require(learnerId, language));
    }

    @PostMapping("/submissions")
    public SubmitResponse submit(
            @RequestHeader("X-Learner-Id") String learnerId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage,
            @RequestBody SubmitRequest request
    ) {
        String language = Locales.fromHeader(acceptLanguage);
        return service.submit(LearnerIds.require(learnerId, language), request, language);
    }
}
