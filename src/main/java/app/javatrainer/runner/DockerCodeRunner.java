package app.javatrainer.runner;

import app.javatrainer.i18n.Locales;
import app.javatrainer.i18n.Texts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Component
public class DockerCodeRunner {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int OUTPUT_LIMIT = 64_000;

    private final String image;
    private final Path workRoot;
    private final Semaphore slots = new Semaphore(2);

    public DockerCodeRunner(
            @Value("${trainer.runner-image:java-trainer-runner:1}") String image,
            @Value("${trainer.work-root:${java.io.tmpdir}}") String workRoot
    ) {
        this.image = image;
        this.workRoot = Path.of(workRoot);
    }

    public RunOutcome run(String fileName, String source, String hiddenTest) {
        return run(fileName, source, hiddenTest, Locales.RU);
    }

    public RunOutcome run(String fileName, String source, String hiddenTest, String language) {
        if (fileName == null || !fileName.matches("[A-Za-z_][A-Za-z0-9_]*\\.java")) {
            throw new IllegalArgumentException(Texts.get(language, "runner.fileName"));
        }
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException(Texts.get(language, "runner.empty"));
        }
        if (source.length() > 16_000) {
            throw new IllegalArgumentException(Texts.get(language, "runner.tooLong"));
        }
        if (source.indexOf('\0') >= 0) {
            throw new IllegalArgumentException(Texts.get(language, "runner.badChars"));
        }

        boolean acquired = false;
        Path work = null;
        Path hidden = null;
        String container = "jt" + UUID.randomUUID().toString().replace("-", "");
        try {
            acquired = slots.tryAcquire(30, TimeUnit.SECONDS);
            if (!acquired) {
                throw new RunnerUnavailableException(Texts.get(language, "runner.busy"));
            }
            work = Files.createTempDirectory(workRoot, "jt-work-");
            hidden = Files.createTempDirectory(workRoot, "jt-hidden-");
            Files.writeString(work.resolve(fileName), source, StandardCharsets.UTF_8);
            Files.writeString(hidden.resolve("HiddenTest.java"), hiddenTest, StandardCharsets.UTF_8);
            share(work);
            share(hidden);

            List<String> command = List.of(
                    "docker", "run", "--rm",
                    "--name", container,
                    "--network", "none",
                    "--memory", "512m",
                    "--memory-swap", "512m",
                    "--cpus", "1",
                    "--pids-limit", "64",
                    "--read-only",
                    "--cap-drop", "ALL",
                    "--security-opt", "no-new-privileges",
                    "--tmpfs", "/tmp:rw,exec,nosuid,size=268435456,mode=1777",
                    "-v", work.toAbsolutePath() + ":/work:ro",
                    "-v", hidden.toAbsolutePath() + ":/hidden:ro",
                    image);
            ProcessBuilder builder = new ProcessBuilder(command);
            Process process = builder.start();
            ByteArrayOutputStream stdout = new ByteArrayOutputStream();
            ByteArrayOutputStream stderr = new ByteArrayOutputStream();
            Thread outThread = Thread.startVirtualThread(() -> copy(process.getInputStream(), stdout));
            Thread errThread = Thread.startVirtualThread(() -> copy(process.getErrorStream(), stderr));
            boolean finished = process.waitFor(25, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                kill(container);
                return new RunOutcome(false, Texts.get(language, "runner.timeout"));
            }
            outThread.join(2_000);
            errThread.join(2_000);
            String out = stdout.toString(StandardCharsets.UTF_8).trim();
            String err = stderr.toString(StandardCharsets.UTF_8).trim();
            if (out.isEmpty()) {
                throw unavailableOr(err, process.exitValue(), language);
            }
            return parse(out, language);
        } catch (RunnerUnavailableException exception) {
            throw exception;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            kill(container);
            throw new RunnerUnavailableException(Texts.get(language, "runner.interrupted"));
        } catch (IOException exception) {
            throw new RunnerUnavailableException(Texts.get(language, "runner.startFailed", exception.getMessage()));
        } finally {
            if (acquired) {
                slots.release();
            }
            deleteTree(work);
            deleteTree(hidden);
        }
    }

    private RunOutcome parse(String out, String language) {
        String json = extractJson(out);
        try {
            JsonNode node = JSON.readTree(json);
            String status = node.path("status").asString("");
            String message = node.path("message").asString("");
            if ("ok".equals(status)) {
                return new RunOutcome(true, message.isBlank() ? Texts.get(language, "correct") : message);
            }
            if (message.isBlank()) {
                message = Texts.get(language, "runner.failed");
            }
            return new RunOutcome(false, message);
        } catch (RuntimeException exception) {
            return new RunOutcome(false, Texts.get(language, "runner.unexpected"));
        }
    }

    private static String extractJson(String out) {
        int start = out.indexOf('{');
        int end = out.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return out.substring(start, end + 1);
        }
        return out;
    }

    private RunnerUnavailableException unavailableOr(String err, int exitCode, String language) {
        String lower = err.toLowerCase();
        if (lower.contains("unable to find image") || lower.contains("no such image") || exitCode == 125) {
            return new RunnerUnavailableException(Texts.get(language, "runner.noImage", image));
        }
        if (lower.contains("permission denied") || lower.contains("cannot connect") || lower.contains("dial unix")) {
            return new RunnerUnavailableException(Texts.get(language, "runner.noDocker"));
        }
        String detail = err.isBlank() ? Texts.get(language, "runner.noOutput") : trim(err);
        return new RunnerUnavailableException(detail);
    }

    private static void copy(InputStream input, ByteArrayOutputStream output) {
        byte[] buffer = new byte[2048];
        try (input) {
            int read;
            while ((read = input.read(buffer)) >= 0) {
                int room = OUTPUT_LIMIT - output.size();
                if (room <= 0) {
                    while (input.read(buffer) >= 0) {
                        // drain
                    }
                    break;
                }
                output.write(buffer, 0, Math.min(read, room));
            }
        } catch (IOException ignored) {
            // The caller reports a missing result.
        }
    }

    private static void share(Path root) throws IOException {
        Set<PosixFilePermission> directory = EnumSet.of(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.OWNER_EXECUTE,
                PosixFilePermission.GROUP_READ,
                PosixFilePermission.GROUP_EXECUTE,
                PosixFilePermission.OTHERS_READ,
                PosixFilePermission.OTHERS_EXECUTE);
        Set<PosixFilePermission> file = EnumSet.of(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.GROUP_READ,
                PosixFilePermission.OTHERS_READ);
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.setPosixFilePermissions(dir, directory);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path path, BasicFileAttributes attrs) throws IOException {
                Files.setPosixFilePermissions(path, file);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void deleteTree(Path root) {
        if (root == null || Files.notExists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Best-effort cleanup of a temp directory.
                }
            });
        } catch (IOException ignored) {
            // Best-effort cleanup of a temp directory.
        }
    }

    private static void kill(String container) {
        try {
            new ProcessBuilder("docker", "kill", container).start().waitFor(5, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            // The container may already be gone.
        }
    }

    private static String trim(String message) {
        String stripped = message.strip();
        if (stripped.length() <= 1500) {
            return stripped;
        }
        return stripped.substring(0, 1500) + "\n...";
    }

    public record RunOutcome(boolean correct, String message) {
    }
}
