package app.javatrainer.web;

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
    public List<CourseCard> courses() {
        return service.courses();
    }

    @GetMapping("/courses/{id}")
    public CourseResponse courseById(@PathVariable String id) {
        return service.course(id);
    }

    @DeleteMapping("/courses/{id}/progress")
    public void resetCourse(@PathVariable String id, @RequestHeader("X-Learner-Id") String learnerId) {
        service.resetCourse(LearnerIds.require(learnerId), id);
    }

    @GetMapping("/course")
    public CourseResponse course() {
        return service.course();
    }

    @GetMapping("/lessons/{id}")
    public LessonResponse lesson(
            @PathVariable String id,
            @RequestHeader(value = "X-Learner-Id", required = false) String learnerId
    ) {
        return service.lesson(id, LearnerIds.optional(learnerId));
    }

    @GetMapping("/progress")
    public ProgressResponse progress(@RequestHeader("X-Learner-Id") String learnerId) {
        return service.progress(LearnerIds.require(learnerId));
    }

    @DeleteMapping("/progress")
    public void reset(@RequestHeader("X-Learner-Id") String learnerId) {
        service.reset(LearnerIds.require(learnerId));
    }

    @PostMapping("/submissions")
    public SubmitResponse submit(
            @RequestHeader("X-Learner-Id") String learnerId,
            @RequestBody SubmitRequest request
    ) {
        return service.submit(LearnerIds.require(learnerId), request);
    }
}
