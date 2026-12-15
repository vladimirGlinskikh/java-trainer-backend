package app.javatrainer;

import app.javatrainer.content.CourseCatalog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class StartupCheck implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupCheck.class);

    private final CourseCatalog catalog;
    private final String image;

    public StartupCheck(CourseCatalog catalog, @Value("${trainer.runner-image:java-trainer-runner:1}") String image) {
        this.catalog = catalog;
        this.image = image;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (var course : catalog.courses()) {
            log.info("Курс «{}»: {} заданий, из них с запуском кода — {}",
                    course.title(), catalog.exerciseCount(course.id()), catalog.codeExerciseCount(course.id()));
        }
        log.info("Образ песочницы {}: {}", image, imagePresent() ? "найден" : "не найден");
    }

    private boolean imagePresent() {
        try {
            Process process = new ProcessBuilder("docker", "image", "inspect", image)
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(8, TimeUnit.SECONDS);
            return finished && process.exitValue() == 0;
        } catch (Exception exception) {
            return false;
        }
    }
}
